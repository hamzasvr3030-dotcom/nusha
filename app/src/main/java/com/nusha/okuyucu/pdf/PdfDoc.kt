package com.nusha.okuyucu.pdf

import android.graphics.Bitmap
import android.graphics.Color
import com.artifex.mupdf.fitz.Cookie
import com.artifex.mupdf.fitz.Document
import com.artifex.mupdf.fitz.Page
import com.artifex.mupdf.fitz.Point
import com.artifex.mupdf.fitz.Quad
import com.artifex.mupdf.fitz.StructuredText
import com.artifex.mupdf.fitz.android.AndroidDrawDevice
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.concurrent.Executors
import kotlin.coroutines.coroutineContext

class PasswordRequiredException : Exception("password")

data class OutlineItem(val title: String, val page: Int, val level: Int)

data class TextSelection(
    val page: Int,
    val ax: Float, val ay: Float,
    val bx: Float, val by: Float,
    val quads: List<FloatArray>,
    val text: String,
)

fun Quad.toFloats() = floatArrayOf(ul_x, ul_y, ur_x, ur_y, ll_x, ll_y, lr_x, lr_y)

/**
 * MuPDF belgesinin iş parçacığı güvenli sarmalayıcısı. Tüm MuPDF çağrıları
 * tek bir arka plan iş parçacığında sırayla çalışır.
 */
class PdfDoc private constructor(
    val file: File,
    private val doc: Document,
    private val dispatcher: CoroutineDispatcher,
    private val executor: java.util.concurrent.ExecutorService,
    val pageCount: Int,
    /** Her sayfa için x0,y0,x1,y1 */
    val bounds: Array<FloatArray>,
    /** Belge geneli kenar kırpma oranları: sol, üst, sağ, alt (0..1) veya null */
    val cropFractions: FloatArray?,
) {
    private val pages = object : LinkedHashMap<Int, Page>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Page>?): Boolean {
            if (size > 10) { eldest?.value?.destroy(); return true }
            return false
        }
    }
    private val texts = object : LinkedHashMap<Int, StructuredText>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, StructuredText>?): Boolean {
            if (size > 6) { eldest?.value?.destroy(); return true }
            return false
        }
    }
    @Volatile var closed = false
        private set

    private fun page(i: Int): Page = pages.getOrPut(i) { doc.loadPage(i) }
    private fun stext(i: Int): StructuredText = texts.getOrPut(i) { page(i).toStructuredText("preserve-whitespace") }

    fun geom(page: Int, rotation: Int, crop: Boolean): PageGeom {
        val b = bounds[page]
        val w = b[2] - b[0]
        val h = b[3] - b[1]
        val c = if (crop) cropFractions else null
        return if (c == null) PageGeom(b[0], b[1], b[2], b[3], rotation)
        else PageGeom(b[0] + c[0] * w, b[1] + c[1] * h, b[0] + c[2] * w, b[1] + c[3] * h, rotation)
    }

    suspend fun render(page: Int, transform: Affine, width: Int, height: Int): Bitmap? = withContext(dispatcher) {
        if (closed || width <= 0 || height <= 0) return@withContext null
        coroutineContext.ensureActive()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        val dev = AndroidDrawDevice(bmp)
        try {
            page(page).run(dev, transform.toMatrix(), Cookie())
            dev.close()
        } catch (e: Exception) {
            // bozuk sayfa: beyaz bırak
        } finally {
            dev.destroy()
        }
        bmp
    }

    /** Sayfayı belirtilen genişlikte (kırpma/döndürme uygulanmış) çizer. */
    suspend fun renderFit(page: Int, geom: PageGeom, width: Int): Bitmap? {
        val s = width / geom.dw
        val h = (geom.dh * s).toInt().coerceAtLeast(1)
        return render(page, geom.toUnit.then(Affine.scale(s)), width, h)
    }

    suspend fun wordAt(page: Int, x: Float, y: Float): TextSelection? = withContext(dispatcher) {
        if (closed) return@withContext null
        val st = stext(page)
        // en yakın karakteri bul
        var best: StructuredText.TextChar? = null
        var bestLine: StructuredText.TextLine? = null
        var bestD = Float.MAX_VALUE
        for (b in st.blocks ?: emptyArray()) for (l in b.lines ?: emptyArray()) for (ch in l.chars ?: emptyArray()) {
            val r = ch.quad.toRect()
            val cx = (r.x0 + r.x1) / 2
            val cy = (r.y0 + r.y1) / 2
            val inside = x >= r.x0 && x <= r.x1 && y >= r.y0 && y <= r.y1
            val d = if (inside) 0f else (cx - x) * (cx - x) + (cy - y) * (cy - y)
            if (d < bestD) { bestD = d; best = ch; bestLine = l }
        }
        val ch = best ?: return@withContext null
        if (bestD > 40f * 40f) return@withContext null
        val line = bestLine!!
        // kelime sınırlarını bul
        val chars = line.chars
        val idx = chars.indexOf(ch)
        var s = idx
        var e = idx
        while (s > 0 && !chars[s - 1].isWhitespace()) s--
        while (e < chars.size - 1 && !chars[e + 1].isWhitespace()) e++
        if (ch.isWhitespace()) { s = idx; e = idx }
        val sr = chars[s].quad.toRect()
        val er = chars[e].quad.toRect()
        val ax = sr.x0 + 0.5f
        val ay = (sr.y0 + sr.y1) / 2
        val bx = er.x1 - 0.5f
        val by = (er.y0 + er.y1) / 2
        selectionInternal(page, ax, ay, bx, by)
    }

    suspend fun selection(page: Int, ax: Float, ay: Float, bx: Float, by: Float): TextSelection? =
        withContext(dispatcher) { if (closed) null else selectionInternal(page, ax, ay, bx, by) }

    private fun selectionInternal(page: Int, ax: Float, ay: Float, bx: Float, by: Float): TextSelection {
        val st = stext(page)
        val a = Point(ax, ay)
        val b = Point(bx, by)
        val quads = st.highlight(a, b)?.map { it.toFloats() } ?: emptyList()
        val text = st.copy(a, b) ?: ""
        return TextSelection(page, ax, ay, bx, by, quads, text)
    }

    /** Sayfanın satırları ve kutuları (sesli okumada satır vurgusu için). */
    suspend fun lines(page: Int): List<Pair<String, FloatArray>> = withContext(dispatcher) {
        if (closed) return@withContext emptyList()
        runCatching {
            val out = mutableListOf<Pair<String, FloatArray>>()
            for (b in stext(page).blocks ?: emptyArray()) for (l in b.lines ?: emptyArray()) {
                val sb = StringBuilder(); l.chars?.forEach { sb.appendCodePoint(it.c) }
                val s = sb.toString().trim()
                if (s.isNotEmpty()) out += s to floatArrayOf(l.bbox.x0, l.bbox.y0, l.bbox.x1, l.bbox.y1)
            }
            out
        }.getOrDefault(emptyList())
    }

    suspend fun pageText(page: Int): String = withContext(dispatcher) {
        if (closed) "" else runCatching { stext(page).asText() ?: "" }.getOrDefault("")
    }

    suspend fun search(page: Int, query: String): List<FloatArray> = withContext(dispatcher) {
        if (closed) return@withContext emptyList()
        coroutineContext.ensureActive()
        val flags = StructuredText.SEARCH_IGNORE_CASE or StructuredText.SEARCH_IGNORE_DIACRITICS
        val hits = runCatching { page(page).search(query, flags) }.getOrNull() ?: return@withContext emptyList()
        hits.map { hit ->
            // bir eşleşme birden fazla quad içerebilir; birleşik dikdörtgene çevir
            var x0 = Float.MAX_VALUE; var y0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
            hit.forEach { q -> val r = q.toRect(); x0 = minOf(x0, r.x0); y0 = minOf(y0, r.y0); x1 = maxOf(x1, r.x1); y1 = maxOf(y1, r.y1) }
            floatArrayOf(x0, y0, x1, y1)
        }
    }

    suspend fun outline(): List<OutlineItem> = withContext(dispatcher) {
        if (closed) return@withContext emptyList()
        val out = mutableListOf<OutlineItem>()
        fun walk(items: Array<com.artifex.mupdf.fitz.Outline>?, level: Int) {
            items?.forEach { o ->
                val p = runCatching { doc.pageNumberFromLocation(doc.resolveLink(o)) }.getOrDefault(-1)
                out += OutlineItem(o.title ?: "", p, level)
                walk(o.down, level + 1)
            }
        }
        runCatching { walk(doc.loadOutline(), 0) }
        out
    }

    fun close() {
        if (closed) return
        closed = true
        executor.execute {
            runCatching {
                texts.values.forEach { it.destroy() }; texts.clear()
                pages.values.forEach { it.destroy() }; pages.clear()
                doc.destroy()
            }
        }
        executor.shutdown()
    }

    companion object {
        /** Belgeyi açar; sayfa boyutlarını ve kırpma oranlarını [metaFile] içinde önbelleğe alır. */
        suspend fun open(file: File, metaFile: File?, password: String? = null): PdfDoc {
            val executor = Executors.newSingleThreadExecutor { r -> Thread(r, "mupdf").apply { priority = Thread.NORM_PRIORITY } }
            val dispatcher = executor.asCoroutineDispatcher()
            try {
            return withContext(dispatcher) {
                val doc = Document.openDocument(file.absolutePath)
                if (doc.needsPassword()) {
                    if (password == null || !doc.authenticatePassword(password)) {
                        doc.destroy(); executor.shutdown()
                        throw PasswordRequiredException()
                    }
                }
                val n = doc.countPages()
                var bounds: Array<FloatArray>? = null
                var crop: FloatArray? = null
                var cropKnown = false
                if (metaFile != null && metaFile.exists()) {
                    runCatching {
                        DataInputStream(metaFile.inputStream().buffered()).use { inp ->
                            val cnt = inp.readInt()
                            if (cnt == n) {
                                bounds = Array(cnt) { FloatArray(4) { inp.readFloat() } }
                                val hasCrop = inp.readBoolean()
                                crop = if (hasCrop) FloatArray(4) { inp.readFloat() } else null
                                cropKnown = true
                            }
                        }
                    }
                }
                if (bounds == null) {
                    bounds = Array(n) { i ->
                        val p = doc.loadPage(i)
                        val r = p.bounds
                        p.destroy()
                        floatArrayOf(r.x0, r.y0, r.x1, r.y1)
                    }
                }
                if (!cropKnown) {
                    crop = computeCrop(doc, n)
                    if (metaFile != null) runCatching {
                        DataOutputStream(metaFile.outputStream().buffered()).use { o ->
                            o.writeInt(n)
                            bounds!!.forEach { b -> b.forEach { o.writeFloat(it) } }
                            o.writeBoolean(crop != null)
                            crop?.forEach { o.writeFloat(it) }
                        }
                    }
                }
                PdfDoc(file, doc, dispatcher, executor, n, bounds!!, crop)
            }
            } catch (e: Throwable) {
                executor.shutdown()
                throw e
            }
        }

        /** Örnek sayfalardan belge geneli içerik sınırlarını hesaplar. */
        private fun computeCrop(doc: Document, n: Int): FloatArray? {
            if (n == 0) return null
            val samples = when {
                n <= 3 -> (0 until n).toList()
                else -> {
                    val count = minOf(10, n - 1)
                    (0 until count).map { 1 + (it.toLong() * (n - 1) / count).toInt() }.distinct()
                }
            }
            var l = 1f; var t = 1f; var r = 0f; var b = 0f
            var any = false
            for (i in samples) {
                val f = runCatching { contentFractions(doc, i) }.getOrNull() ?: continue
                any = true
                l = minOf(l, f[0]); t = minOf(t, f[1]); r = maxOf(r, f[2]); b = maxOf(b, f[3])
            }
            if (!any) return null
            val pad = 0.015f
            l = (l - pad).coerceAtLeast(0f); t = (t - pad).coerceAtLeast(0f)
            r = (r + pad).coerceAtMost(1f); b = (b + pad).coerceAtMost(1f)
            if (r - l < 0.2f || b - t < 0.2f) return null
            if (r - l > 0.95f && b - t > 0.95f) return null
            return floatArrayOf(l, t, r, b)
        }

        private fun contentFractions(doc: Document, i: Int): FloatArray? {
            val p = doc.loadPage(i)
            try {
                val rb = p.bounds
                val w = rb.x1 - rb.x0
                val h = rb.y1 - rb.y0
                if (w <= 0 || h <= 0) return null
                val bw = 200
                val s = bw / w
                val bh = (h * s).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                val dev = AndroidDrawDevice(bmp)
                p.run(dev, Affine.translate(-rb.x0, -rb.y0).then(Affine.scale(s)).toMatrix(), Cookie())
                dev.close(); dev.destroy()
                val px = IntArray(bw * bh)
                bmp.getPixels(px, 0, bw, 0, 0, bw, bh)
                bmp.recycle()
                val rowDark = IntArray(bh)
                val colDark = IntArray(bw)
                for (y in 0 until bh) for (x in 0 until bw) {
                    val c = px[y * bw + x]
                    val lum = (Color.red(c) * 3 + Color.green(c) * 6 + Color.blue(c)) / 10
                    if (lum < 225) { rowDark[y]++; colDark[x]++ }
                }
                val minHits = 1
                val top = rowDark.indexOfFirst { it > minHits }
                val bottom = rowDark.indexOfLast { it > minHits }
                val left = colDark.indexOfFirst { it > minHits }
                val right = colDark.indexOfLast { it > minHits }
                if (top < 0 || left < 0) return null
                return floatArrayOf(left / bw.toFloat(), top / bh.toFloat(), (right + 1) / bw.toFloat(), (bottom + 1) / bh.toFloat())
            } finally {
                p.destroy()
            }
        }

        /** Belgenin ilk sayfasını kapak olarak çizer (arka plan iş parçacığında çağrılmalı). */
        fun renderCover(file: File, width: Int): Pair<Bitmap?, Int> {
            val doc = Document.openDocument(file.absolutePath)
            try {
                if (doc.needsPassword()) return null to 0
                val n = doc.countPages()
                if (n == 0) return null to 0
                val p = doc.loadPage(0)
                val rb = p.bounds
                val s = width / (rb.x1 - rb.x0)
                val h = ((rb.y1 - rb.y0) * s).toInt().coerceIn(1, width * 3)
                val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                val dev = AndroidDrawDevice(bmp)
                p.run(dev, Affine.translate(-rb.x0, -rb.y0).then(Affine.scale(s)).toMatrix(), Cookie())
                dev.close(); dev.destroy(); p.destroy()
                return bmp to n
            } finally {
                doc.destroy()
            }
        }

        fun pageCountOf(file: File): Int = runCatching {
            val d = Document.openDocument(file.absolutePath)
            val n = if (d.needsPassword()) 0 else d.countPages()
            d.destroy(); n
        }.getOrDefault(0)
    }
}
