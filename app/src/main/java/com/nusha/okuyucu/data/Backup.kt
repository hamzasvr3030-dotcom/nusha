package com.nusha.okuyucu.data

import android.content.Context
import android.net.Uri
import com.artifex.mupdf.fitz.Document
import com.artifex.mupdf.fitz.PDFAnnotation
import com.artifex.mupdf.fitz.PDFPage
import com.artifex.mupdf.fitz.Point
import com.artifex.mupdf.fitz.Quad
import com.artifex.mupdf.fitz.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class Backup(private val context: Context, private val store: Store) {

    suspend fun export(uri: Uri, includePdfs: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            store.saveNow()
            context.contentResolver.openOutputStream(uri)?.use { os ->
                ZipOutputStream(os.buffered()).use { zip ->
                    zip.putNextEntry(ZipEntry("library.json"))
                    zip.write(store.exportJson().toByteArray())
                    zip.closeEntry()
                    zip.putNextEntry(ZipEntry("ek.json")); zip.write(Ek.json().toString().toByteArray()); zip.closeEntry()
                    store.state.value.libraryDocs().forEach { d ->
                        store.coverFile(d.id).takeIf { it.exists() }?.let { f ->
                            zip.putNextEntry(ZipEntry("covers/${d.id}.png")); f.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
                        }
                        if (includePdfs) {
                            File(store.docsDir, "${d.id}.pdf").takeIf { it.exists() }?.let { f ->
                                zip.putNextEntry(ZipEntry("docs/${d.id}.pdf")); f.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
                            }
                        }
                    }
                }
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    /** Yedeği mevcut kitaplıkla birleştirir. Geri yüklenen belge sayısını döndürür, hata varsa -1. */
    suspend fun restore(uri: Uri): Int = withContext(Dispatchers.IO) {
        runCatching {
            var json: String? = null; var ek: String? = null
            context.contentResolver.openInputStream(uri)?.use { ins ->
                ZipInputStream(ins.buffered()).use { zip ->
                    while (true) {
                        val e = zip.nextEntry ?: break
                        val name = e.name
                        when {
                            name == "library.json" -> json = zip.readBytes().toString(Charsets.UTF_8)
                            name == "ek.json" -> ek = zip.readBytes().toString(Charsets.UTF_8)
                            name.startsWith("docs/") && name.endsWith(".pdf") && !name.contains("..") ->
                                File(store.docsDir, name.removePrefix("docs/")).outputStream().use { zip.copyTo(it) }
                            name.startsWith("covers/") && name.endsWith(".png") && !name.contains("..") ->
                                File(store.coversDir, name.removePrefix("covers/")).outputStream().use { zip.copyTo(it) }
                        }
                        zip.closeEntry()
                    }
                }
            }
            val b = Store.fromJson(JSONObject(json ?: return@runCatching -1))
            ek?.let { e -> runCatching { Ek.birlestir(JSONObject(e)) } }
            val c = store.state.value
            val merged = LibraryState(
                folders = (c.folders + b.folders).distinctBy { it.id },
                docs = c.docs + b.docs,
                states = c.states + b.states,
                data = c.data + b.data,
                tags = (c.tags + b.tags).distinctBy { it.id },
                days = (c.days.keys + b.days.keys).associateWith { k ->
                    val x = c.days[k] ?: DayStat(); val y = b.days[k] ?: DayStat()
                    DayStat(maxOf(x.seconds, y.seconds), maxOf(x.pages, y.pages))
                },
                docDays = c.docDays + b.docDays,
                cards = (c.cards + b.cards).distinctBy { it.id },
                words = (c.words + b.words).distinctBy { it.word },
                collections = (c.collections + b.collections).distinctBy { it.id },
                shelves = c.shelves + b.shelves,
            )
            store.replaceAll(merged)
            b.docs.values.count { it.inLibrary }
        }.getOrDefault(-1)
    }

    /** Notları, etiketleri ve vurguları okunabilir metin olarak dışa aktarır. */
    suspend fun exportNotes(docId: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val s = store.state.value
            val d = s.docs[docId] ?: return@runCatching false
            val data = s.dataOf(docId)
            val sb = StringBuilder()
            sb.append(d.title).append('\n')
            sb.append("=".repeat(d.title.length.coerceIn(3, 60))).append("\n")
            sb.append("Dışa aktarma: ").append(SimpleDateFormat("d MMMM yyyy HH:mm", Locale("tr")).format(Date())).append("\n\n")
            val pages = (data.pageTags.keys + data.notes.map { it.page } + data.highlights.map { it.page } + data.bookmarks).toSortedSet()
            if (pages.isEmpty()) sb.append("Bu belgede henüz not, etiket ya da vurgu yok.\n")
            for (p in pages) {
                val tags = data.pageTags[p].orEmpty().mapNotNull { s.tag(it)?.name }
                sb.append("— Sayfa ").append(p + 1)
                if (tags.isNotEmpty()) sb.append("  [").append(tags.joinToString(", ")).append("]")
                if (p in data.bookmarks) sb.append("  ★ Yer imi")
                sb.append('\n')
                data.notes.filter { it.page == p }.forEach { sb.append("  Not: ").append(it.text.replace("\n", "\n        ")).append('\n') }
                data.highlights.filter { it.page == p }.sortedBy { it.createdAt }.forEach {
                    sb.append("  Vurgu: “").append(it.text.trim().replace(Regex("\\s+"), " ")).append("”\n")
                }
                sb.append('\n')
            }
            context.contentResolver.openOutputStream(uri)?.use { it.write(sb.toString().toByteArray()) } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    /** Vurgular, çizimler ve notlar PDF açıklaması olarak eklenmiş yeni bir PDF yazar. */
    suspend fun exportAnnotatedPdf(docId: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val tmp = File(context.cacheDir, "export-${System.nanoTime()}.pdf")
        try {
            val src = store.fileFor(docId)
            val data = store.state.value.dataOf(docId)
            val doc = com.nusha.okuyucu.pdf.Fitz.open(src)
            val pdf = doc.asPDF() ?: run { doc.destroy(); return@withContext false }
            fun rgb(c: Long) = floatArrayOf(((c shr 16) and 0xFF) / 255f, ((c shr 8) and 0xFF) / 255f, (c and 0xFF) / 255f)
            val pagesUsed = (data.highlights.map { it.page } + data.ink.map { it.page } + data.notes.map { it.page }).toSet()
            for (p in pagesUsed) {
                if (p >= pdf.countPages()) continue
                val page = pdf.loadPage(p) as PDFPage
                data.highlights.filter { it.page == p }.forEach { h ->
                    val a = page.createAnnotation(PDFAnnotation.TYPE_HIGHLIGHT)
                    a.setColor(rgb(h.color))
                    a.setQuadPoints(h.quads.map { q -> Quad(q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[7]) }.toTypedArray())
                    a.update()
                }
                data.ink.filter { it.page == p }.forEach { k ->
                    val a = page.createAnnotation(PDFAnnotation.TYPE_INK)
                    a.setColor(rgb(k.color))
                    a.setBorder(k.width)
                    a.setOpacity(k.alpha)
                    val pts = Array(k.points.size / 2) { i -> Point(k.points[i * 2], k.points[i * 2 + 1]) }
                    a.setInkList(arrayOf(pts))
                    a.update()
                }
                val notes = data.notes.filter { it.page == p }
                if (notes.isNotEmpty()) {
                    val b = page.bounds
                    val a = page.createAnnotation(PDFAnnotation.TYPE_TEXT)
                    a.setRect(Rect(b.x1 - 36f, b.y0 + 12f, b.x1 - 12f, b.y0 + 36f))
                    a.setContents(notes.joinToString("\n\n") { it.text })
                    a.setColor(floatArrayOf(1f, 0.85f, 0.3f))
                    a.update()
                }
                page.update()
                page.destroy()
            }
            pdf.save(tmp.absolutePath, "garbage,compress")
            doc.destroy()
            context.contentResolver.openOutputStream(uri)?.use { os -> tmp.inputStream().use { it.copyTo(os) } } ?: return@withContext false
            true
        } catch (e: Exception) {
            false
        } finally {
            tmp.delete()
        }
    }
}
