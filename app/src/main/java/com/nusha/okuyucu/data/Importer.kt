package com.nusha.okuyucu.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import com.nusha.okuyucu.pdf.PdfDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

data class ImportResult(
    val added: List<String>,
    val duplicates: List<Pair<String, String>>, // başlık, konum
    val failed: List<String>,
)

class Importer(private val context: Context, private val store: Store) {

    fun displayName(uri: Uri): String {
        var name: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) name = c.getString(0)
            }
        }
        if (name == null) name = uri.lastPathSegment?.substringAfterLast('/')
        return (name ?: "Belge").replace(Regex("\\.(pdf|docx?|xlsx?|pptx?|odt|ods|odp|epub|fb2|mobi|txt|md|csv|rtf|html?|xps|hwpx)$", RegexOption.IGNORE_CASE), "").trim().ifEmpty { "Belge" }
    }

    /** Akışı dosyaya kopyalarken SHA-1 parmak izini hesaplar. */
    private fun copyHashing(input: InputStream, dest: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        dest.outputStream().buffered().use { out ->
            input.use { inp ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = inp.read(buf)
                    if (n < 0) break
                    md.update(buf, 0, n)
                    out.write(buf, 0, n)
                }
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun locationLabel(d: DocEntry): String {
        val s = store.state.value
        return if (d.category == Category.BOOK) "Kitaplar"
        else "Dersler" + (s.folders.firstOrNull { it.id == d.folderId }?.let { " › ${it.name}" } ?: "")
    }

    suspend fun import(uris: List<Uri>, category: Category, folderId: String?): ImportResult = withContext(Dispatchers.IO) {
        val added = mutableListOf<String>()
        val dups = mutableListOf<Pair<String, String>>()
        val failed = mutableListOf<String>()
        for (uri in uris) {
            val title = displayName(uri)
            val tmp = File(store.docsDir, "import-${System.nanoTime()}.tmp")
            try {
                val input = context.contentResolver.openInputStream(uri) ?: throw IllegalStateException()
                val id = copyHashing(input, tmp)
                val existing = store.state.value.docs[id]
                val target = File(store.docsDir, "$id.pdf")
                if (existing != null && existing.inLibrary && target.exists()) {
                    tmp.delete()
                    dups += existing.title to locationLabel(existing)
                    continue
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) { tmp.copyTo(target, true); tmp.delete() }
                File(store.externalDir, "$id.pdf").delete()
                val count = makeCover(id, target)
                if (count <= 0 && PdfDoc.pageCountOf(target) <= 0 && !looksLikePdf(target)) {
                    target.delete()
                    failed += title
                    continue
                }
                val now = System.currentTimeMillis()
                store.update { s ->
                    val prev = s.docs[id]
                    val entry = if (prev != null) prev.copy(
                        inLibrary = true, category = category, folderId = if (category == Category.COURSE) folderId else null,
                        pageCount = if (count > 0) count else prev.pageCount,
                    ) else DocEntry(
                        id = id, title = title, category = category,
                        folderId = if (category == Category.COURSE) folderId else null,
                        inLibrary = true, addedAt = now, pageCount = count, fileSize = target.length(),
                    )
                    s.copy(docs = s.docs + (id to entry))
                }
                added += title
            } catch (e: Exception) {
                tmp.delete()
                failed += title
            }
        }
        ImportResult(added, dups, failed)
    }

    /** Uygulamanın ürettiği bir dosyayı (ör. birleştirilmiş PDF) kitaplığa ekler. */
    fun importFile(src: File, title: String, category: Category, folderId: String?): String? = runCatching {
        val md = MessageDigest.getInstance("SHA-1")
        src.inputStream().buffered().use { inp ->
            val buf = ByteArray(64 * 1024)
            while (true) { val n = inp.read(buf); if (n < 0) break; md.update(buf, 0, n) }
        }
        val id = md.digest().joinToString("") { "%02x".format(it) }
        val target = File(store.docsDir, "$id.pdf")
        if (!target.exists()) src.copyTo(target, true)
        val count = makeCover(id, target)
        store.update { s ->
            val entry = DocEntry(id, title, category, if (category == Category.COURSE) folderId else null, true,
                System.currentTimeMillis(), count, target.length())
            s.copy(docs = s.docs + (id to entry))
        }
        id
    }.getOrNull()

    private fun looksLikePdf(f: File): Boolean = runCatching {
        f.inputStream().use { val b = ByteArray(5); it.read(b); String(b) == "%PDF-" }
    }.getOrDefault(false)

    /** Kapağı oluşturur ve sayfa sayısını döndürür. */
    fun makeCover(id: String, file: File): Int = runCatching {
        val (bmp, n) = PdfDoc.renderCover(file, 360)
        if (bmp != null) {
            store.coverFile(id).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
            bmp.recycle()
        }
        n
    }.getOrDefault(0)

    /**
     * "Birlikte aç" ile gelen belgeyi hazırlar. Belge daha önce görüldüyse aynı kimliği döndürür,
     * böylece kalınan yer korunur.
     */
    suspend fun prepareExternal(uri: Uri): String? = withContext(Dispatchers.IO) {
        val tmp = File(store.externalDir, "open-${System.nanoTime()}.tmp")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val id = copyHashing(input, tmp)
            val lib = File(store.docsDir, "$id.pdf")
            val existing = store.state.value.docs[id]
            if (existing != null && existing.inLibrary && lib.exists()) {
                tmp.delete()
                return@withContext id
            }
            val ext = File(store.externalDir, "$id.pdf")
            if (ext.exists()) ext.delete()
            if (!tmp.renameTo(ext)) { tmp.copyTo(ext, true); tmp.delete() }
            if (existing == null) {
                val count = PdfDoc.pageCountOf(ext)
                val entry = DocEntry(
                    id = id, title = displayName(uri), category = Category.BOOK, folderId = null,
                    inLibrary = false, addedAt = System.currentTimeMillis(), pageCount = count, fileSize = ext.length(),
                )
                store.update { it.copy(docs = it.docs + (id to entry)) }
            }
            id
        } catch (e: Exception) {
            tmp.delete()
            null
        }
    }

    /** Dışarıdan açılmış belgeyi kitaplığa taşır. */
    suspend fun adoptExternal(id: String, category: Category, folderId: String?) = withContext(Dispatchers.IO) {
        val ext = File(store.externalDir, "$id.pdf")
        val target = File(store.docsDir, "$id.pdf")
        if (ext.exists() && !target.exists()) {
            if (!ext.renameTo(target)) { ext.copyTo(target, true); ext.delete() }
        }
        val count = makeCover(id, target)
        store.update { s ->
            val d = s.docs[id] ?: return@update s
            s.copy(docs = s.docs + (id to d.copy(
                inLibrary = true, category = category,
                folderId = if (category == Category.COURSE) folderId else null,
                addedAt = System.currentTimeMillis(), pageCount = if (count > 0) count else d.pageCount,
            )))
        }
    }

    fun isMissing(id: String) = !File(store.docsDir, "$id.pdf").exists()
}
