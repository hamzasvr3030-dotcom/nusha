package com.nusha.okuyucu.ui.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.artifex.mupdf.fitz.Buffer
import com.artifex.mupdf.fitz.Document
import com.artifex.mupdf.fitz.PDFDocument
import com.artifex.mupdf.fitz.Rect
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.DocData
import com.nusha.okuyucu.pdf.Affine
import com.nusha.okuyucu.pdf.PdfDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Vurgu özeti PDF'i: bir belgedeki tüm vurgu ve notlar sayfa numaralarıyla tek PDF'te. */
object SummaryPdf {
    suspend fun export(ctx: Context, docId: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val s = App.store.state.value
            val doc = s.docs[docId] ?: return@withContext false
            val d = s.dataOf(docId)
            val pages = (d.highlights.map { it.page } + d.notes.map { it.page } + d.pageTags.keys).toSortedSet()
            val pdf = PdfDocument()
            val W = 595; val H = 842; val M = 48
            val title = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 22f; isFakeBoldText = true; color = 0xFF1A1E3A.toInt() }
            val head = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f; isFakeBoldText = true; color = 0xFF4F46E5.toInt() }
            val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = 0xFF1A1E3A.toInt() }
            val muted = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f; color = 0xFF6B6F86.toInt() }
            var pageNo = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
            var y = M.toFloat()
            fun newPage() {
                page.canvas.drawText("Nüsha · ${doc.title} · ${pageNo}", M.toFloat(), (H - 24).toFloat(), muted)
                pdf.finishPage(page); pageNo++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create()); y = M.toFloat()
            }
            fun block(text: String, paint: TextPaint, indent: Int = 0, bar: Int? = null, after: Float = 6f) {
                val lay = StaticLayout.Builder.obtain(text, 0, text.length, paint, W - 2 * M - indent).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1f).build()
                if (y + lay.height > H - M) newPage()
                if (bar != null) page.canvas.drawRect((M + indent - 8).toFloat(), y, (M + indent - 5).toFloat(), y + lay.height, Paint().apply { color = bar })
                page.canvas.save(); page.canvas.translate((M + indent).toFloat(), y); lay.draw(page.canvas); page.canvas.restore()
                y += lay.height + after
            }
            block(doc.title, title, after = 4f)
            block("Vurgu ve not özeti · ${d.highlights.size} vurgu · ${d.notes.size} not · ${SimpleDateFormat("d MMMM yyyy", Locale("tr")).format(Date())}", muted, after = 18f)
            if (pages.isEmpty()) block("Bu belgede henüz vurgu ya da not yok.", body)
            pages.forEach { p ->
                val tags = d.pageTags[p].orEmpty().mapNotNull { s.tag(it)?.name }
                block("Sayfa ${p + 1}" + if (tags.isNotEmpty()) "  ·  ${tags.joinToString(", ")}" else "", head, after = 4f)
                d.highlights.filter { it.page == p }.sortedBy { it.quads.firstOrNull()?.get(1) ?: 0f }.forEach { h ->
                    block("“" + h.text.trim().replace(Regex("\\s+"), " ") + "”", body, indent = 10, bar = (h.color or 0xFF000000).toInt())
                }
                d.notes.filter { it.page == p }.forEach { n -> block("Not: " + n.text.trim(), body.apply { }, indent = 10, bar = 0xFF0EA5E9.toInt()) }
                y += 8f
            }
            page.canvas.drawText("Nüsha · ${doc.title} · $pageNo", M.toFloat(), (H - 24).toFloat(), muted)
            pdf.finishPage(page)
            ctx.contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) }
            pdf.close()
            true
        }.getOrDefault(false)
    }
}

/** Araya boş, çizgili ya da kareli not sayfası ekleme. Notlar ve işaretler kaydırılır. */
object PageInsert {
    enum class Kind(val label: String) { BLANK("Boş"), LINED("Çizgili"), GRID("Kareli") }

    suspend fun insert(docId: String, at: Int, kind: Kind, w: Float = 595f, h: Float = 842f): Boolean = withContext(Dispatchers.IO) {
        val store = App.store
        val file = store.fileFor(docId)
        val tmp = File(file.parentFile, "$docId.ins.pdf")
        runCatching {
            val src = com.nusha.okuyucu.pdf.Fitz.open(file)
            val pdf = src.asPDF() ?: run { src.destroy(); return@withContext false }
            val dst = PDFDocument()
            val n = pdf.countPages()
            val pos = at.coerceIn(0, n)
            for (i in 0 until pos) dst.graftPage(-1, pdf, i)
            val buf = Buffer()
            when (kind) {
                Kind.LINED -> { buf.writeLine("0.75 0.78 0.88 RG 0.6 w"); var y = h - 90f; while (y > 40f) { buf.writeLine("40 $y m ${w - 40} $y l S"); y -= 24f }; buf.writeLine("0.88 0.45 0.5 RG 0.8 w 70 40 m 70 ${h - 40} l S") }
                Kind.GRID -> { buf.writeLine("0.82 0.84 0.92 RG 0.4 w"); var y = h - 30f; while (y > 20f) { buf.writeLine("20 $y m ${w - 20} $y l S"); y -= 18f }; var x = 20f; while (x < w - 20f) { buf.writeLine("$x 20 m $x ${h - 30} l S"); x += 18f } }
                Kind.BLANK -> buf.writeLine("")
            }
            val pg = dst.addPage(Rect(0f, 0f, w, h), 0, dst.newDictionary(), buf)
            dst.insertPage(-1, pg)
            for (i in pos until n) dst.graftPage(-1, pdf, i)
            dst.save(tmp.absolutePath, "garbage,compress")
            dst.destroy(); src.destroy()
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
            File(store.metaDir, "$docId.meta").delete()
            fun sh(p: Int) = if (p >= pos) p + 1 else p
            store.update { s ->
                val d = s.dataOf(docId)
                val nd = DocData(
                    bookmarks = d.bookmarks.map(::sh).toSet(), pageTags = d.pageTags.mapKeys { sh(it.key) },
                    notes = d.notes.map { it.copy(page = sh(it.page)) }, highlights = d.highlights.map { it.copy(page = sh(it.page)) },
                    ink = d.ink.map { it.copy(page = sh(it.page)) }, rotations = d.rotations.mapKeys { if (it.key < 0) it.key else sh(it.key) },
                    masks = d.masks.map { it.copy(page = sh(it.page)) },
                )
                s.copy(
                    data = s.data + (docId to nd),
                    docs = s.docs[docId]?.let { e -> s.docs + (docId to e.copy(pageCount = e.pageCount + 1, fileSize = file.length())) } ?: s.docs,
                    states = s.states + (docId to s.state(docId).let { it.copy(page = sh(it.page)) }),
                    cards = s.cards.map { if (it.docId == docId) it.copy(page = sh(it.page)) else it },
                    wrongs = s.wrongs.map { if (it.docId == docId) it.copy(page = sh(it.page)) else it },
                )
            }
            Ocr.shift(docId, pos)
            store.saveNow()
            true
        }.getOrElse { tmp.delete(); false }
    }
}

/** Taranmış PDF'te OCR arama: ML Kit (çevrimdışı) ile sayfa metni ve satır kutuları çıkarılır. */
object Ocr {
    class Line(val text: String, val rect: FloatArray)
    private val cache = HashMap<String, Map<Int, List<Line>>>()
    private fun file(id: String) = File(App.store.metaDir, "$id.ocr.json")

    fun load(id: String): Map<Int, List<Line>> = cache.getOrPut(id) {
        runCatching {
            val o = JSONObject(file(id).readText())
            o.keys().asSequence().associate { k ->
                val a = o.getJSONArray(k)
                k.toInt() to (0 until a.length()).map { i -> val l = a.getJSONObject(i); val r = l.getJSONArray("r"); Line(l.getString("t"), FloatArray(4) { r.getDouble(it).toFloat() }) }
            }
        }.getOrDefault(emptyMap())
    }
    fun has(id: String) = file(id).exists()
    private fun save(id: String, m: Map<Int, List<Line>>) {
        val o = JSONObject()
        m.forEach { (p, ls) -> o.put(p.toString(), JSONArray().apply { ls.forEach { l -> put(JSONObject().put("t", l.text).put("r", JSONArray(l.rect.map { it.toDouble() }))) } }) }
        file(id).writeText(o.toString()); cache[id] = m
    }
    fun ekle(id: String, p: Int, l: List<Line>) = save(id, load(id) + (p to l))
    fun shift(id: String, at: Int) { if (!has(id)) return; save(id, load(id).mapKeys { if (it.key >= at) it.key + 1 else it.key }) }

    /** Metni olmayan (taranmış) sayfaları tanır; tanınan sayfa sayısını döndürür. */
    suspend fun run(ctx: Context, pdf: PdfDoc, id: String, onProgress: (Float) -> Unit): Int {
        val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val out = load(id).toMutableMap()
        var done = 0
        try {
            for (p in 0 until pdf.pageCount) {
                onProgress(p.toFloat() / pdf.pageCount)
                if (out.containsKey(p)) continue
                if (pdf.pageText(p).trim().length > 40) continue
                val g = pdf.geom(p, 0, false)
                val wPx = 1600
                val scale = wPx / g.dw
                val bmp: Bitmap = pdf.render(p, g.toUnit.then(Affine.scale(scale)), wPx, (g.dh * scale).toInt().coerceAtLeast(1)) ?: continue
                val res = withContext(Dispatchers.IO) { Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0))) }
                val inv = g.toUnit.then(Affine.scale(scale)).invert()
                out[p] = res.textBlocks.flatMap { it.lines }.mapNotNull { l ->
                    val b = l.boundingBox ?: return@mapNotNull null
                    val a = inv.map(b.left.toFloat(), b.top.toFloat()); val c = inv.map(b.right.toFloat(), b.bottom.toFloat())
                    Line(l.text, floatArrayOf(minOf(a.x, c.x), minOf(a.y, c.y), maxOf(a.x, c.x), maxOf(a.y, c.y)))
                }
                bmp.recycle(); done++
                if (done % 5 == 0) save(id, out)
            }
        } finally { rec.close(); save(id, out); onProgress(1f) }
        return done
    }

    fun search(id: String, q: String): List<SearchHit> {
        val qq = q.trim().lowercase(Locale("tr")); if (qq.isEmpty()) return emptyList()
        return load(id).flatMap { (p, ls) -> ls.filter { it.text.lowercase(Locale("tr")).contains(qq) }.map { SearchHit(p, it.rect) } }
    }
    fun pageText(id: String, p: Int): String = load(id)[p]?.joinToString("\n") { it.text } ?: ""
}

/** Cihaz içi İngilizce → Türkçe çeviri (ML Kit; dil paketi bir kez indirilir, sonra çevrimdışı). */
object Translate {
    private val tr by lazy { Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.TURKISH).build()) }
    fun looksEnglish(s: String) = s.isNotBlank() && s.none { it in "çğıöşüÇĞİÖŞÜ" } && s.count { it in 'a'..'z' || it in 'A'..'Z' } >= s.count { !it.isWhitespace() } * 0.8

    suspend fun en2tr(text: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            Tasks.await(tr.downloadModelIfNeeded(DownloadConditions.Builder().build()))
            Tasks.await(tr.translate(text))
        }
    }
}
