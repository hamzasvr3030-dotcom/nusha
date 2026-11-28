package com.nusha.okuyucu.ui.reader

import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Velocity
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.DocData
import com.nusha.okuyucu.data.Highlight
import com.nusha.okuyucu.data.InkColors
import com.nusha.okuyucu.data.InkStroke
import com.nusha.okuyucu.data.ReadMode
import com.nusha.okuyucu.data.ReadingState
import com.nusha.okuyucu.data.Store
import com.nusha.okuyucu.pdf.Affine
import com.nusha.okuyucu.pdf.PageGeom
import com.nusha.okuyucu.pdf.PdfDoc
import com.nusha.okuyucu.pdf.TextSelection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class PageBmp(val bmp: ImageBitmap, val pxW: Int, val version: Int)
class Tile(val bmp: ImageBitmap, val ux0: Float, val uy0: Float, val ux1: Float, val uy1: Float, val scale: Float, val version: Int)
data class Placement(val left: Float, val top: Float, val scale: Float)
data class SearchHit(val page: Int, val rect: FloatArray)

enum class InkTool { PEN, MARKER, LASSO, ERASER }
enum class RegionMode { CARD, MASK }

sealed class EditOp {
    data class AddInk(val s: InkStroke) : EditOp()
    data class ReplaceInk(val removed: List<InkStroke>, val added: List<InkStroke>) : EditOp()
    data class RemoveInk(val list: List<InkStroke>) : EditOp()
    data class AddHl(val h: Highlight) : EditOp()
    data class RemoveHl(val h: Highlight) : EditOp()
    /** Vurguları değiştirme: [removed] silinir, [added] eklenir. */
    data class ReplaceHl(val removed: List<Highlight>, val added: Highlight?) : EditOp()
}

/** Bir okuma panosunun tüm durumu: görünüm, çizim, seçim, arama. */
class PaneController(
    val docId: String,
    val pdf: PdfDoc,
    private val scope: CoroutineScope,
    val density: Float,
) {
    val pageCount = pdf.pageCount

    // ---- Görünüm ayarları ----
    var mode by mutableStateOf(ReadMode.PAGED)
        private set
    var crop by mutableStateOf(true)
        private set
    var data by mutableStateOf(DocData())
        private set

    var geoms by mutableStateOf<List<PageGeom>>(emptyList())
        private set
    var version by mutableIntStateOf(0)
        private set
    private var tops = FloatArray(0)
    private var totalH1 = 0f
    private var rotKey = ""

    // ---- Görünüm durumu ----
    var viewW by mutableFloatStateOf(0f)
        private set
    var viewH by mutableFloatStateOf(0f)
        private set
    var zoom by mutableFloatStateOf(1f)
        private set
    var scrollX by mutableFloatStateOf(0f)
        private set
    var scrollY by mutableFloatStateOf(0f)
        private set
    var pagedIndex by mutableIntStateOf(0)
        private set
    var swipe by mutableFloatStateOf(0f)
        private set
    var ready by mutableStateOf(false)
        private set
    private var pendingRestore: ReadingState? = null

    val gap get() = 10f * density

    // ---- Çizimler ----
    val bitmaps = mutableStateMapOf<Int, PageBmp>()
    val tiles = mutableStateMapOf<Int, Tile>()
    private val baseJobs = HashMap<Int, Job>()
    private val baseTarget = HashMap<Int, Int>()
    private val tileJobs = HashMap<Int, Job>()
    private val thumbs = LruCache<Int, ImageBitmap>(160)

    // ---- Seçim ----
    var selection by mutableStateOf<TextSelection?>(null)
    private var selJob: Job? = null

    // ---- Çizim (mürekkep) ----
    var inkTool by mutableStateOf<InkTool?>(null)
    var inkColor by mutableLongStateOf(InkColors[0])
    var inkWidth by mutableIntStateOf(1)
    var livePage by mutableIntStateOf(-1)
        private set
    val livePoints = mutableStateListOf<Float>()
    private var liveScale = 1f
    private val erased = mutableListOf<InkStroke>()
    // ---- Kement (seç, taşı, büyüt, renk) ----
    val lassoPts = mutableStateListOf<Float>()
    var lassoPage by mutableIntStateOf(-1)
        private set
    val lassoSel = mutableStateListOf<String>()
    var moveOff by mutableStateOf(Offset.Zero)
        private set
    private var moving = false
    private var lastPP = Offset.Zero
    /** Kalemle çizilen dikdörtgen: formül kartına dönüştürme önerisi (sayfa, x0,y0,x1,y1). */
    var rectSuggest by mutableStateOf<Pair<Int, FloatArray>?>(null)
    /** Sesli okumada okunan satır (sayfa, kutu). */
    var speakLine by mutableStateOf<Pair<Int, FloatArray>?>(null)
    val undo = mutableStateListOf<EditOp>()
    val redo = mutableStateListOf<EditOp>()

    // ---- Bölge seçimi (kart / test bandı) ----
    var regionMode by mutableStateOf<RegionMode?>(null)
    var regionPage by mutableIntStateOf(-1)
        private set
    var regionA by mutableStateOf<Offset?>(null)
        private set
    var regionB by mutableStateOf<Offset?>(null)
        private set
    var onRegion: ((RegionMode, Int, FloatArray) -> Unit)? = null

    // ---- Kendini test et ----
    var testMode by mutableStateOf(false)
    val revealed = mutableStateListOf<String>()

    // ---- Odak modu ----
    var focus by mutableStateOf(false)
    var focusY by mutableFloatStateOf(0.42f)

    // ---- Arama ----
    var searchQuery by mutableStateOf("")
    val hits = mutableStateListOf<SearchHit>()
    var hitIndex by mutableIntStateOf(-1)
    var searching by mutableStateOf(false)
    var searchProgress by mutableFloatStateOf(0f)
    private var searchJob: Job? = null

    private var anim: Job? = null

    // =====================================================================
    // Kurulum
    // =====================================================================

    fun configure(mode: ReadMode, crop: Boolean) {
        val modeChanged = mode != this.mode
        val cropChanged = crop != this.crop
        if (!modeChanged && !cropChanged && geoms.isNotEmpty()) return
        val keep = if (ready) snapshot() else null
        this.mode = mode
        this.crop = crop
        if (cropChanged || geoms.isEmpty()) rebuildGeoms() else layoutChanged()
        if (keep != null) restore(keep.copy(zoom = 1f, fracX = 0f))
    }

    fun setDocData(d: DocData) {
        val newKey = d.rotations.entries.sortedBy { it.key }.joinToString { "${it.key}:${it.value}" }
        data = d
        if (newKey != rotKey) {
            rotKey = newKey
            val keep = if (ready) snapshot() else null
            rebuildGeoms()
            if (keep != null) restore(keep)
        }
    }

    private fun rebuildGeoms() {
        geoms = (0 until pageCount).map { pdf.geom(it, data.rotationOf(it), crop) }
        version++
        bitmaps.clear(); tiles.clear()
        baseJobs.values.forEach { it.cancel() }; baseJobs.clear(); baseTarget.clear()
        tileJobs.values.forEach { it.cancel() }; tileJobs.clear()
        thumbs.evictAll()
        layoutChanged()
    }

    private fun layoutChanged() {
        val n = geoms.size
        tops = FloatArray(n + 1)
        var acc = 0f
        for (i in 0 until n) {
            tops[i] = viewW * acc + gap * i
            acc += geoms[i].aspect
        }
        tops[n] = viewW * acc + gap * n
        totalH1 = if (n > 0) tops[n] - gap else 0f
        clamp()
    }

    fun setViewSize(w: Float, h: Float) {
        if (w <= 0 || h <= 0) return
        if (w == viewW && h == viewH) return
        val keep = if (ready) snapshot() else pendingRestore
        viewW = w; viewH = h
        layoutChanged()
        tiles.clear()
        if (keep != null) { restore(keep); pendingRestore = null }
        ready = true
    }

    fun requestRestore(s: ReadingState) {
        if (viewW > 0 && geoms.isNotEmpty()) restore(s) else pendingRestore = s
    }

    // =====================================================================
    // Yerleşim
    // =====================================================================

    private fun fitScale(i: Int): Float {
        val g = geoms[i]
        return min(viewW / g.dw, viewH / g.dh)
    }

    fun pageW() = viewW * zoom

    fun placement(i: Int): Placement {
        val g = geoms[i]
        return if (mode == ReadMode.SCROLL) {
            Placement(-scrollX, tops[i] * zoom - scrollY, pageW() / g.dw)
        } else {
            if (i == pagedIndex) {
                val s = fitScale(i) * zoom
                val w = g.dw * s
                val h = g.dh * s
                val left = if (w <= viewW) (viewW - w) / 2 else -scrollX
                val top = if (h <= viewH) (viewH - h) / 2 else -scrollY
                Placement(left + swipe, top, s)
            } else {
                val s = fitScale(i)
                val w = g.dw * s
                val h = g.dh * s
                val dir = i - pagedIndex
                Placement((viewW - w) / 2 + swipe + dir * (viewW + gap), (viewH - h) / 2, s)
            }
        }
    }

    fun visiblePages(): List<Int> {
        if (geoms.isEmpty() || viewW <= 0) return emptyList()
        return if (mode == ReadMode.SCROLL) {
            val y0 = scrollY / zoom
            val y1 = (scrollY + viewH) / zoom
            var i = pageAtY1(y0)
            val out = mutableListOf<Int>()
            while (i < pageCount && tops[i] <= y1) { out += i; i++ }
            out
        } else {
            val out = mutableListOf(pagedIndex)
            if (swipe > 0.5f && pagedIndex > 0) out.add(0, pagedIndex - 1)
            if (swipe < -0.5f && pagedIndex < pageCount - 1) out += pagedIndex + 1
            out
        }
    }

    /** zoom=1 koordinatında y'yi içeren sayfa. */
    private fun pageAtY1(y: Float): Int {
        var lo = 0
        var hi = pageCount - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (tops[mid] <= y) lo = mid else hi = mid - 1
        }
        return lo.coerceIn(0, max(0, pageCount - 1))
    }

    val currentPage: Int
        get() = if (mode == ReadMode.SCROLL) {
            if (geoms.isEmpty() || viewH <= 0) 0 else pageAtY1((scrollY + viewH * 0.3f) / zoom)
        } else pagedIndex

    private fun pagedSize(): Pair<Float, Float> {
        if (geoms.isEmpty()) return 0f to 0f
        val g = geoms[pagedIndex]
        val s = fitScale(pagedIndex) * zoom
        return g.dw * s to g.dh * s
    }

    private fun clamp() {
        if (viewW <= 0 || geoms.isEmpty()) return
        if (mode == ReadMode.SCROLL) {
            scrollX = scrollX.coerceIn(0f, max(0f, pageW() - viewW))
            scrollY = scrollY.coerceIn(0f, max(0f, totalH1 * zoom - viewH))
        } else {
            pagedIndex = pagedIndex.coerceIn(0, pageCount - 1)
            val (w, h) = pagedSize()
            scrollX = scrollX.coerceIn(0f, max(0f, w - viewW))
            scrollY = scrollY.coerceIn(0f, max(0f, h - viewH))
        }
    }

    // =====================================================================
    // Hareketler
    // =====================================================================

    fun stopAnimations() { anim?.cancel(); anim = null }

    fun transform(c: Offset, z: Float, pan: Offset) {
        if (geoms.isEmpty()) return
        val newZoom = (zoom * z).coerceIn(1f, 6f)
        val k = newZoom / zoom
        if (mode == ReadMode.SCROLL) {
            val cx = scrollX + c.x
            val cy = scrollY + c.y
            zoom = newZoom
            scrollX = cx * k - c.x - pan.x
            scrollY = cy * k - c.y - pan.y
        } else {
            if (swipe != 0f) swipe = 0f
            val pl = placement(pagedIndex)
            val u = c.x - pl.left
            val v = c.y - pl.top
            zoom = newZoom
            scrollX = -(c.x + pan.x - u * k)
            scrollY = -(c.y + pan.y - v * k)
        }
        clamp()
    }

    fun pan(d: Offset) {
        if (geoms.isEmpty()) return
        if (mode == ReadMode.SCROLL) {
            scrollX -= d.x; scrollY -= d.y; clamp()
        } else {
            val (w, h) = pagedSize()
            if (swipe != 0f) {
                val ns = swipe + d.x
                if (w > viewW + 1 && ns * swipe < 0f) {
                    // sıfırı geçti: yeniden sayfa içinde kaydırmaya dön
                    swipe = 0f
                    scrollX = (scrollX - ns).coerceIn(0f, w - viewW)
                } else swipe = ns
            } else if (w > viewW + 1) {
                val nx = scrollX - d.x
                val maxX = w - viewW
                when {
                    nx < 0 -> { scrollX = 0f; swipe += -nx }
                    nx > maxX -> { scrollX = maxX; swipe -= (nx - maxX) }
                    else -> scrollX = nx
                }
            } else {
                swipe += d.x
            }
            if (h > viewH + 1) scrollY = (scrollY - d.y).coerceIn(0f, h - viewH)
            // sınırlarda direnç
            if (pagedIndex == 0 && swipe > 0) swipe = min(swipe, viewW * 0.25f)
            if (pagedIndex == pageCount - 1 && swipe < 0) swipe = max(swipe, -viewW * 0.25f)
        }
    }

    fun endDrag(v: Velocity) {
        if (mode == ReadMode.SCROLL) {
            anim = scope.launch {
                launch {
                    val a = Animatable(scrollY)
                    a.updateBounds(0f, max(0f, totalH1 * zoom - viewH))
                    a.animateDecay(-v.y, exponentialDecay(frictionMultiplier = 0.9f)) { scrollY = value }
                }
                launch {
                    val a = Animatable(scrollX)
                    a.updateBounds(0f, max(0f, pageW() - viewW))
                    a.animateDecay(-v.x, exponentialDecay(frictionMultiplier = 0.9f)) { scrollX = value }
                }
            }
        } else settleSwipe(v.x)
    }

    fun settleSwipe(vx: Float = 0f) {
        if (mode != ReadMode.PAGED) { clamp(); return }
        val s = swipe
        if (s == 0f) return
        val thr = viewW * 0.16f
        val target = when {
            (s < -thr || vx < -900f) && s < 0 && pagedIndex < pageCount - 1 -> -(viewW + gap)
            (s > thr || vx > 900f) && s > 0 && pagedIndex > 0 -> viewW + gap
            else -> 0f
        }
        animateSwipe(target)
    }

    private fun animateSwipe(target: Float) {
        anim?.cancel()
        anim = scope.launch {
            val a = Animatable(swipe)
            a.animateTo(target, if (target == 0f) spring(0.8f, 500f) else tween(260)) { swipe = value }
            if (target != 0f) {
                pagedIndex += if (target < 0) 1 else -1
                swipe = 0f; zoom = 1f; scrollX = 0f; scrollY = 0f
                clamp()
            }
        }
    }

    fun next() {
        if (mode == ReadMode.PAGED) {
            if (pagedIndex < pageCount - 1) { if (swipe == 0f) swipe = -1f; animateSwipe(-(viewW + gap)) }
        } else animateScrollBy(viewH - 56f * density)
    }

    fun prev() {
        if (mode == ReadMode.PAGED) {
            if (pagedIndex > 0) { if (swipe == 0f) swipe = 1f; animateSwipe(viewW + gap) }
        } else animateScrollBy(-(viewH - 56f * density))
    }

    private fun animateScrollBy(dy: Float) {
        anim?.cancel()
        anim = scope.launch {
            val a = Animatable(scrollY)
            a.animateTo((scrollY + dy).coerceIn(0f, max(0f, totalH1 * zoom - viewH)), tween(320)) { scrollY = value }
        }
    }

    fun doubleTap(p: Offset) {
        anim?.cancel()
        anim = scope.launch {
            val from = zoom
            val to = if (zoom > 1.05f) 1f else 2.5f
            val a = Animatable(from)
            var last = from
            a.animateTo(to, tween(260)) {
                transform(p, value / last, Offset.Zero)
                last = value
            }
        }
    }

    /** Yakınlaştırmayı animasyonla sıfırlar (ekranı sığdır). */
    fun resetZoom() {
        if (zoom <= 1.001f) return
        anim?.cancel()
        anim = scope.launch {
            val a = Animatable(zoom)
            var last = zoom
            val center = Offset(viewW / 2, viewH / 2)
            a.animateTo(1f, tween(280)) {
                transform(center, value / last, Offset.Zero)
                last = value
            }
        }
    }

    fun goTo(page: Int, animate: Boolean = false) {
        if (geoms.isEmpty()) return
        val p = page.coerceIn(0, pageCount - 1)
        stopAnimations()
        if (mode == ReadMode.SCROLL) {
            val target = tops[p] * zoom
            if (animate && abs(target - scrollY) < viewH * 3) {
                anim = scope.launch {
                    val a = Animatable(scrollY)
                    a.animateTo(target.coerceIn(0f, max(0f, totalH1 * zoom - viewH)), tween(380)) { scrollY = value }
                }
            } else { scrollY = target; clamp() }
        } else {
            pagedIndex = p; swipe = 0f; zoom = 1f; scrollX = 0f; scrollY = 0f
        }
    }

    /** Sayfa içindeki bir dikdörtgeni (sayfa koordinatı) görünür hale getirir. */
    fun reveal(page: Int, rect: FloatArray) {
        if (geoms.isEmpty()) return
        val g = geoms[page]
        val u = g.toUnit
        val p0 = u.map(rect[0], rect[1])
        val p1 = u.map(rect[2], rect[3])
        val uy = min(p0.y, p1.y)
        if (mode == ReadMode.SCROLL) {
            val s = pageW() / g.dw
            scrollY = tops[page] * zoom + uy * s - viewH * 0.3f
            clamp()
        } else {
            pagedIndex = page; swipe = 0f
            if (zoom > 1f) {
                val s = fitScale(page) * zoom
                scrollY = uy * s - viewH * 0.3f
                scrollX = min(p0.x, p1.x) * s - viewW * 0.2f
            }
            clamp()
        }
    }

    // =====================================================================
    // Durum kaydı
    // =====================================================================

    fun snapshot(): ReadingState {
        val p = currentPage
        if (geoms.isEmpty()) return ReadingState(page = p)
        return if (mode == ReadMode.SCROLL) {
            val pl = placement(p)
            val h = geoms[p].dh * pl.scale
            ReadingState(page = p, zoom = zoom, fracX = if (pageW() > 0) scrollX / pageW() else 0f, fracY = if (h > 0) (-pl.top / h) else 0f)
        } else {
            val (w, h) = pagedSize()
            ReadingState(page = p, zoom = zoom, fracX = if (w > 0) scrollX / w else 0f, fracY = if (h > 0) scrollY / h else 0f)
        }
    }

    private fun restore(s: ReadingState) {
        if (geoms.isEmpty() || viewW <= 0) { pendingRestore = s; return }
        val p = s.page.coerceIn(0, pageCount - 1)
        zoom = s.zoom.coerceIn(1f, 6f)
        if (mode == ReadMode.SCROLL) {
            val h = pageW() * geoms[p].aspect
            scrollY = tops[p] * zoom + s.fracY * h
            scrollX = s.fracX * pageW()
        } else {
            pagedIndex = p
            val (w, h) = pagedSize()
            scrollX = s.fracX * w; scrollY = s.fracY * h
        }
        swipe = 0f
        clamp()
    }

    // =====================================================================
    // Çizim (render)
    // =====================================================================

    fun requestRenders() {
        if (!ready || geoms.isEmpty()) return
        val vis = visiblePages()
        val want = (vis + (if (mode == ReadMode.PAGED) listOf(pagedIndex - 1, pagedIndex + 1) else listOf((vis.firstOrNull() ?: 0) - 1, (vis.lastOrNull() ?: 0) + 1)))
            .filter { it in 0 until pageCount }.distinct()
        val maxBase = (max(viewW, viewH) * 1.3f).toInt()
        for (i in want) {
            val g = geoms[i]
            val pl = if (mode == ReadMode.PAGED && i != pagedIndex) Placement(0f, 0f, fitScale(i)) else placement(i)
            val displayW = (g.dw * pl.scale).toInt()
            val target = ((min(displayW, maxBase) + 63) / 64 * 64).coerceAtLeast(64)
            val have = bitmaps[i]
            val ok = have != null && have.version == version && have.pxW >= target * 0.85f && have.pxW <= target * 1.6f
            if (!ok && baseTarget[i] != target) {
                baseJobs[i]?.cancel()
                baseTarget[i] = target
                val ver = version
                baseJobs[i] = scope.launch {
                    val b = pdf.renderFit(i, g, target)
                    if (b != null && ver == version) bitmaps[i] = PageBmp(b.asImageBitmap(), target, ver)
                    baseTarget.remove(i)
                }
            }
        }
        // uzak sayfaları bellekten at
        val keep = want.toSet()
        bitmaps.keys.filter { it !in keep && (want.isEmpty() || it < want.min() - 2 || it > want.max() + 2) }.forEach { bitmaps.remove(it) }
        // ayrıntı karoları
        for (i in vis) {
            val g = geoms[i]
            val pl = placement(i)
            val displayW = g.dw * pl.scale
            val base = bitmaps[i]
            if (base == null || displayW <= base.pxW * 1.15f || swipe != 0f) { tiles.remove(i); tileJobs[i]?.cancel(); continue }
            val x0 = max(0f, pl.left); val y0 = max(0f, pl.top)
            val x1 = min(viewW, pl.left + g.dw * pl.scale); val y1 = min(viewH, pl.top + g.dh * pl.scale)
            if (x1 <= x0 || y1 <= y0) continue
            val ux0 = (x0 - pl.left) / pl.scale; val uy0 = (y0 - pl.top) / pl.scale
            val ux1 = (x1 - pl.left) / pl.scale; val uy1 = (y1 - pl.top) / pl.scale
            val cur = tiles[i]
            if (cur != null && cur.version == version && abs(cur.scale - pl.scale) < 0.01f &&
                cur.ux0 <= ux0 + 0.5f && cur.uy0 <= uy0 + 0.5f && cur.ux1 >= ux1 - 0.5f && cur.uy1 >= uy1 - 0.5f) continue
            tileJobs[i]?.cancel()
            val s = pl.scale
            val ver = version
            val w = ((ux1 - ux0) * s).toInt()
            val h = ((uy1 - uy0) * s).toInt()
            tileJobs[i] = scope.launch {
                val t = g.toUnit.then(Affine.scale(s)).then(Affine.translate(-ux0 * s, -uy0 * s))
                val b = pdf.render(i, t, w, h)
                if (b != null && ver == version) tiles[i] = Tile(b.asImageBitmap(), ux0, uy0, ux0 + w / s, uy0 + h / s, s, ver)
            }
        }
        tiles.keys.filter { it !in vis }.forEach { tiles.remove(it) }
    }

    suspend fun thumb(i: Int, width: Int): ImageBitmap? {
        thumbs.get(i)?.let { return it }
        if (geoms.isEmpty()) return null
        val b = pdf.renderFit(i, geoms[i], width) ?: return null
        return b.asImageBitmap().also { thumbs.put(i, it) }
    }

    // =====================================================================
    // İsabet testi
    // =====================================================================

    fun hit(p: Offset): Pair<Int, Offset>? {
        for (i in visiblePages()) {
            val pl = placement(i)
            val g = geoms[i]
            if (p.x >= pl.left && p.x <= pl.left + g.dw * pl.scale && p.y >= pl.top && p.y <= pl.top + g.dh * pl.scale) {
                return i to g.toScreen(pl.left, pl.top, pl.scale).invert().map(p)
            }
        }
        return null
    }

    fun toPage(page: Int, p: Offset): Offset? {
        if (page !in geoms.indices) return null
        val pl = placement(page)
        return geoms[page].toScreen(pl.left, pl.top, pl.scale).invert().map(p)
    }

    fun toScreen(page: Int): Affine? {
        if (page !in geoms.indices) return null
        val pl = placement(page)
        return geoms[page].toScreen(pl.left, pl.top, pl.scale)
    }

    // =====================================================================
    // Metin seçimi
    // =====================================================================

    fun startSelection(p: Offset, onDone: (Boolean) -> Unit) {
        val (page, pp) = hit(p) ?: return onDone(false)
        selJob?.cancel()
        selJob = scope.launch {
            val s = pdf.wordAt(page, pp.x, pp.y)
            selection = s
            onDone(s != null)
        }
    }

    /** handle: 1 = başlangıç, 2 = bitiş */
    fun moveHandle(handle: Int, p: Offset) {
        val s = selection ?: return
        val pp = toPage(s.page, p - Offset(0f, 28f * density)) ?: return
        val (ax, ay, bx, by) = if (handle == 1) listOf(pp.x, pp.y, s.bx, s.by) else listOf(s.ax, s.ay, pp.x, pp.y)
        selection = s.copy(ax = ax, ay = ay, bx = bx, by = by)
        selJob?.cancel()
        selJob = scope.launch {
            val n = pdf.selection(s.page, ax, ay, bx, by)
            if (n != null && selection != null) selection = n
        }
    }

    fun handlePositions(): Pair<Offset, Offset>? {
        val s = selection ?: return null
        if (s.quads.isEmpty()) return null
        val t = toScreen(s.page) ?: return null
        val f = s.quads.first()
        val l = s.quads.last()
        return t.map(f[4], f[5]) to t.map(l[6], l[7])
    }

    fun clearSelection() { selJob?.cancel(); selection = null }

    private fun rectOf(q: FloatArray) = floatArrayOf(
        minOf(q[0], q[4]), minOf(q[1], q[3]), maxOf(q[2], q[6]), maxOf(q[5], q[7]),
    )

    /** Seçimle çakışan mevcut vurgular. */
    fun selectedHighlights(): List<Highlight> {
        val s = selection ?: return emptyList()
        val sel = s.quads.map { rectOf(it) }
        return data.highlights.filter { h ->
            h.page == s.page && h.quads.any { q ->
                val r = rectOf(q)
                sel.any { a ->
                    val ix = minOf(a[2], r[2]) - maxOf(a[0], r[0])
                    val iy = minOf(a[3], r[3]) - maxOf(a[1], r[1])
                    ix > 0.5f && iy > 0.5f
                }
            }
        }
    }

    fun highlightSelection(color: Long) {
        val s = selection ?: return
        if (s.quads.isEmpty()) return
        val removed = selectedHighlights()
        val h = Highlight(Store.newId(), s.page, color, s.quads, s.text, System.currentTimeMillis())
        val ids = removed.map { it.id }.toSet()
        App.store.updateData(docId) { d -> d.copy(highlights = d.highlights.filterNot { it.id in ids } + h) }
        pushOp(EditOp.ReplaceHl(removed, h))
        clearSelection()
    }

    /** Seçili yerdeki vurguları kaldırır (eski haline getirir). */
    fun removeSelectedHighlights(): Boolean {
        val removed = selectedHighlights()
        if (removed.isEmpty()) return false
        val ids = removed.map { it.id }.toSet()
        App.store.updateData(docId) { d -> d.copy(highlights = d.highlights.filterNot { it.id in ids }) }
        pushOp(EditOp.ReplaceHl(removed, null))
        clearSelection()
        return true
    }

    fun deleteHighlight(h: Highlight) {
        App.store.updateData(docId) { d -> d.copy(highlights = d.highlights.filterNot { it.id == h.id }) }
        pushOp(EditOp.RemoveHl(h))
    }

    fun highlightAt(p: Offset): Highlight? {
        val (page, pp) = hit(p) ?: return null
        return data.highlights.firstOrNull { h ->
            h.page == page && h.quads.any { q ->
                val x0 = minOf(q[0], q[4]); val x1 = maxOf(q[2], q[6]); val y0 = minOf(q[1], q[3]); val y1 = maxOf(q[5], q[7])
                pp.x in x0..x1 && pp.y in y0..y1
            }
        }
    }

    // =====================================================================
    // Mürekkep
    // =====================================================================

    fun inkStart(p: Offset): Boolean {
        val (page, pp) = hit(p) ?: return false
        if (inkTool == InkTool.LASSO) {
            liveScale = placement(page).scale
            val b = lassoBounds()
            val pad = 16f * density / liveScale
            if (b != null && page == lassoPage && pp.x in b[0] - pad..b[2] + pad && pp.y in b[1] - pad..b[3] + pad) {
                moving = true; lastPP = pp; moveOff = Offset.Zero
            } else {
                moving = false; lassoSel.clear(); lassoPage = page; lassoPts.clear(); lassoPts += pp.x; lassoPts += pp.y
            }
            livePage = page
            return true
        }
        livePage = page
        liveScale = placement(page).scale
        livePoints.clear()
        erased.clear()
        if (inkTool == InkTool.ERASER) eraseAt(page, pp) else { livePoints += pp.x; livePoints += pp.y }
        return true
    }

    fun inkMove(p: Offset) {
        if (livePage < 0) return
        val pp = toPage(livePage, p) ?: return
        if (inkTool == InkTool.LASSO) {
            if (moving) { moveOff += pp - lastPP; lastPP = pp } else { lassoPts += pp.x; lassoPts += pp.y }
            return
        }
        if (inkTool == InkTool.ERASER) { eraseAt(livePage, pp); return }
        val n = livePoints.size
        if (n >= 2) {
            val dx = pp.x - livePoints[n - 2]; val dy = pp.y - livePoints[n - 1]
            if (dx * dx + dy * dy < (0.8f / liveScale) * (0.8f / liveScale)) return
        }
        livePoints += pp.x; livePoints += pp.y
    }

    fun inkEnd() {
        val page = livePage
        livePage = -1
        if (page < 0) return
        if (inkTool == InkTool.LASSO) {
            if (moving) {
                moving = false
                val off = moveOff; moveOff = Offset.Zero
                if (off.getDistance() > 0.5f) transformSelection { x, y -> Offset(x + off.x, y + off.y) }
            } else {
                val poly = lassoPts.toList(); lassoPts.clear()
                if (poly.size >= 6) {
                    data.ink.filter { it.page == page }.forEach { s ->
                        var inside = 0; var i = 0
                        while (i < s.points.size - 1) { if (Shapes.inside(s.points[i], s.points[i + 1], poly)) inside++; i += 2 }
                        if (inside * 2 >= s.points.size * 0.6f) lassoSel += s.id
                    }
                }
                if (lassoSel.isEmpty()) lassoPage = -1
            }
            return
        }
        if (inkTool == InkTool.ERASER) {
            if (erased.isNotEmpty()) pushOp(EditOp.RemoveInk(erased.toList()))
            erased.clear(); return
        }
        val pts = livePoints.toFloatArray()
        livePoints.clear()
        if (pts.size < 4) {
            if (pts.size == 2) { /* nokta: küçük çizgi yap */ } else return
        }
        val marker = inkTool == InkTool.MARKER
        val wDp = if (marker) listOf(10f, 16f, 24f)[inkWidth] else listOf(1.5f, 3f, 6f)[inkWidth]
        var finalPts = if (pts.size == 2) floatArrayOf(pts[0], pts[1], pts[0] + 0.1f, pts[1] + 0.1f) else pts
        if (!marker && App.settings.value.shapeSnap) Shapes.recognize(pts)?.let { r ->
            finalPts = r.points
            if (r.kind == Shapes.Kind.RECT && r.rect != null) rectSuggest = page to r.rect
        }
        val rec = AudioNotes.current(docId)
        val stroke = InkStroke(
            Store.newId(), page, inkColor, wDp * density / liveScale, if (marker) 0.35f else 1f,
            finalPts, System.currentTimeMillis(), rec?.first, rec?.second ?: 0,
        )
        rememberFavorite()
        App.store.updateData(docId) { it.copy(ink = it.ink + stroke) }
        pushOp(EditOp.AddInk(stroke))
    }

    fun inkCancel() { livePage = -1; livePoints.clear(); lassoPts.clear(); moving = false; moveOff = Offset.Zero }

    // ---- Kement işlemleri ----
    fun selectedStrokes(): List<InkStroke> = data.ink.filter { it.id in lassoSel }

    fun lassoBounds(): FloatArray? {
        val ss = selectedStrokes(); if (ss.isEmpty()) return null
        var x0 = Float.MAX_VALUE; var y0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
        ss.forEach { s -> var i = 0; while (i < s.points.size - 1) { x0 = minOf(x0, s.points[i]); x1 = maxOf(x1, s.points[i]); y0 = minOf(y0, s.points[i + 1]); y1 = maxOf(y1, s.points[i + 1]); i += 2 } }
        return floatArrayOf(x0, y0, x1, y1)
    }

    private fun transformSelection(recolor: Long? = null, scaleW: Float = 1f, f: (Float, Float) -> Offset) {
        val old = selectedStrokes(); if (old.isEmpty()) return
        val new = old.map { s ->
            val np = FloatArray(s.points.size); var i = 0
            while (i < s.points.size - 1) { val o = f(s.points[i], s.points[i + 1]); np[i] = o.x; np[i + 1] = o.y; i += 2 }
            s.copy(points = np, color = recolor ?: s.color, width = s.width * scaleW)
        }
        val ids = old.map { it.id }.toSet()
        data = data.copy(ink = data.ink.filterNot { it.id in ids } + new)
        App.store.updateData(docId) { d -> d.copy(ink = d.ink.filterNot { it.id in ids } + new) }
        pushOp(EditOp.ReplaceInk(old, new))
    }

    fun lassoScale(k: Float) {
        val b = lassoBounds() ?: return
        val cx = (b[0] + b[2]) / 2; val cy = (b[1] + b[3]) / 2
        transformSelection(scaleW = k) { x, y -> Offset(cx + (x - cx) * k, cy + (y - cy) * k) }
    }
    fun lassoRecolor(c: Long) = transformSelection(f = { x: Float, y: Float -> Offset(x, y) }, recolor = c)
    fun lassoDelete() {
        val old = selectedStrokes(); if (old.isEmpty()) return
        val ids = old.map { it.id }.toSet()
        data = data.copy(ink = data.ink.filterNot { it.id in ids })
        App.store.updateData(docId) { d -> d.copy(ink = d.ink.filterNot { it.id in ids }) }
        pushOp(EditOp.RemoveInk(old)); lassoClear()
    }
    fun lassoClear() { lassoSel.clear(); lassoPage = -1; lassoPts.clear() }

    // ---- Sık kullanılanlar: son 3 kalem/renk/kalınlık ----
    private fun rememberFavorite() {
        val f = Fav(inkTool ?: InkTool.PEN, inkColor, inkWidth)
        favorites.remove(f); favorites.add(0, f); while (favorites.size > 3) favorites.removeAt(favorites.lastIndex)
    }
    fun applyFavorite(f: Fav) { inkTool = f.tool; inkColor = f.color; inkWidth = f.width }

    data class Fav(val tool: InkTool, val color: Long, val width: Int)
    companion object { val favorites = mutableStateListOf<Fav>() }

    private fun eraseAt(page: Int, pp: Offset) {
        val r = 14f * density / liveScale
        val r2 = r * r
        val victims = data.ink.filter { s ->
            s.page == page && run {
                var hit = false
                var i = 0
                val pad = s.width / 2
                while (i < s.points.size - 1 && !hit) {
                    val dx = s.points[i] - pp.x; val dy = s.points[i + 1] - pp.y
                    if (dx * dx + dy * dy <= r2 + pad * pad) hit = true
                    i += 2
                }
                hit
            }
        }
        if (victims.isEmpty()) return
        val ids = victims.map { it.id }.toSet()
        erased += victims
        data = data.copy(ink = data.ink.filterNot { it.id in ids })
        App.store.updateData(docId) { d -> d.copy(ink = d.ink.filterNot { it.id in ids }) }
    }

    private fun pushOp(op: EditOp) { undo += op; redo.clear() }

    fun undo() {
        val op = undo.removeLastOrNull() ?: return
        apply(op, reverse = true); redo += op
    }

    fun redo() {
        val op = redo.removeLastOrNull() ?: return
        apply(op, reverse = false); undo += op
    }

    private fun apply(op: EditOp, reverse: Boolean) {
        App.store.updateData(docId) { d ->
            when (op) {
                is EditOp.ReplaceInk -> {
                    val rm = (if (reverse) op.added else op.removed).map { it.id }.toSet()
                    d.copy(ink = d.ink.filterNot { it.id in rm } + (if (reverse) op.removed else op.added))
                }
                is EditOp.AddInk -> if (reverse) d.copy(ink = d.ink.filterNot { it.id == op.s.id }) else d.copy(ink = d.ink + op.s)
                is EditOp.RemoveInk -> if (reverse) d.copy(ink = d.ink + op.list) else d.copy(ink = d.ink.filterNot { s -> op.list.any { it.id == s.id } })
                is EditOp.AddHl -> if (reverse) d.copy(highlights = d.highlights.filterNot { it.id == op.h.id }) else d.copy(highlights = d.highlights + op.h)
                is EditOp.RemoveHl -> if (reverse) d.copy(highlights = d.highlights + op.h) else d.copy(highlights = d.highlights.filterNot { it.id == op.h.id })
                is EditOp.ReplaceHl -> {
                    val rm = op.removed.map { it.id }.toSet()
                    if (reverse) d.copy(highlights = d.highlights.filterNot { it.id == op.added?.id } + op.removed)
                    else d.copy(highlights = d.highlights.filterNot { it.id in rm } + listOfNotNull(op.added))
                }
            }
        }
    }

    // =====================================================================
    // Bölge seçimi, test bantları
    // =====================================================================

    fun regionStart(p: Offset): Boolean {
        val (page, pp) = hit(p) ?: return false
        regionPage = page; regionA = pp; regionB = pp
        return true
    }

    fun regionMove(p: Offset) {
        if (regionPage < 0) return
        regionB = toPage(regionPage, p) ?: return
    }

    fun regionEnd() {
        val a = regionA; val b = regionB; val page = regionPage; val m = regionMode
        regionPage = -1; regionA = null; regionB = null
        if (a == null || b == null || page < 0 || m == null) return
        val r = floatArrayOf(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
        if (r[2] - r[0] < 8f || r[3] - r[1] < 6f) { App.toast("Biraz daha büyük bir alan çerçevele"); return }
        onRegion?.invoke(m, page, r)
    }

    fun regionCancel() { regionPage = -1; regionA = null; regionB = null }

    /** Seçili metnin çevresini kapsayan dikdörtgen (kart için). */
    fun selectionRect(): Pair<Int, FloatArray>? {
        val s = selection ?: return null
        if (s.quads.isEmpty()) return null
        var x0 = Float.MAX_VALUE; var y0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
        s.quads.forEach { q -> val r = rectOf(q); x0 = minOf(x0, r[0]); y0 = minOf(y0, r[1]); x1 = maxOf(x1, r[2]); y1 = maxOf(y1, r[3]) }
        val pad = 6f
        return s.page to floatArrayOf(x0 - pad, y0 - pad, x1 + pad, y1 + pad)
    }

    fun addMask(page: Int, r: FloatArray) {
        val m = com.nusha.okuyucu.data.Mask(Store.newId(), page, r)
        App.store.updateData(docId) { it.copy(masks = it.masks + m) }
    }

    fun deleteMask(m: com.nusha.okuyucu.data.Mask) {
        App.store.updateData(docId) { d -> d.copy(masks = d.masks.filterNot { it.id == m.id }) }
        revealed.remove(m.id)
    }

    fun maskAt(p: Offset): com.nusha.okuyucu.data.Mask? {
        val (page, pp) = hit(p) ?: return null
        return data.masks.lastOrNull { it.page == page && pp.x in it.rect[0]..it.rect[2] && pp.y in it.rect[1]..it.rect[3] }
    }

    fun toggleReveal(m: com.nusha.okuyucu.data.Mask) {
        if (m.id in revealed) revealed.remove(m.id) else revealed.add(m.id)
    }

    // =====================================================================
    // Arama
    // =====================================================================

    fun search(q: String) {
        searchJob?.cancel()
        hits.clear(); hitIndex = -1
        searchQuery = q
        if (q.isBlank()) { searching = false; return }
        searching = true
        searchProgress = 0f
        val start = currentPage
        searchJob = scope.launch {
            for (k in 0 until pageCount) {
                val p = k
                val r = pdf.search(p, q.trim())
                r.forEach { hits += SearchHit(p, it) }
                searchProgress = (k + 1f) / pageCount
                if (hitIndex < 0 && hits.isNotEmpty()) {
                    val idx = hits.indexOfFirst { it.page >= start }.takeIf { it >= 0 }
                    if (idx != null || k == pageCount - 1) { hitIndex = idx ?: 0; reveal(hits[hitIndex].page, hits[hitIndex].rect) }
                }
            }
            // taranmış sayfalar: OCR metninde ara
            Ocr.search(docId, q).forEach { h -> if (hits.none { it.page == h.page && it.rect.contentEquals(h.rect) }) hits += h }
            if (hitIndex < 0 && hits.isNotEmpty()) { hitIndex = 0; reveal(hits[0].page, hits[0].rect) }
            searching = false
        }
    }

    fun gotoHit(i: Int) {
        if (hits.isEmpty()) return
        hitIndex = ((i % hits.size) + hits.size) % hits.size
        val h = hits[hitIndex]
        reveal(h.page, h.rect)
    }

    fun clearSearch() { searchJob?.cancel(); hits.clear(); hitIndex = -1; searchQuery = ""; searching = false }

    fun dispose() {
        searchJob?.cancel(); anim?.cancel()
        baseJobs.values.forEach { it.cancel() }; tileJobs.values.forEach { it.cancel() }
    }
}
