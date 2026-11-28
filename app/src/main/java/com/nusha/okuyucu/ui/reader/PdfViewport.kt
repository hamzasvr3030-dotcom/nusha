package com.nusha.okuyucu.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.Highlight
import com.nusha.okuyucu.data.ReaderTheme
import com.nusha.okuyucu.pdf.Affine
import com.nusha.okuyucu.ui.common.toColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlin.math.abs

data class ReaderColors(val bg: Color, val paper: Color, val shadow: Color, val filter: ColorFilter?, val multiply: Boolean)

fun readerColors(t: ReaderTheme, paged: Boolean): ReaderColors = when (t) {
    ReaderTheme.DAY -> ReaderColors(if (paged) Color(0xFFF4F3F0) else Color(0xFFE6E4DF), Color.White, Color(0x22000000), null, true)
    ReaderTheme.SEPIA -> ReaderColors(
        if (paged) Color(0xFFEFE6D2) else Color(0xFFE2D7BF), Color(0xFFF4ECD8), Color(0x2A5A4020),
        ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            0.7216f, 0f, 0f, 0f, 60f,
            0f, 0.749f, 0f, 0f, 45f,
            0f, 0f, 0.729f, 0f, 30f,
            0f, 0f, 0f, 1f, 0f,
        ))), true,
    )
    // Akıllı ters çevirme: parlaklık ters çevrilir, renk tonu 180° döndürülerek korunur — görseller doğal kalır.
    ReaderTheme.NIGHT -> ReaderColors(
        if (paged) Color(0xFF0B0C14) else Color(0xFF07080E), Color(0xFF14151D), Color(0x00000000),
        ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            0.505f, -1.258f, -0.127f, 0f, 225f,
            -0.375f, -0.378f, -0.127f, 0f, 225f,
            -0.375f, -1.258f, 0.753f, 0f, 225f,
            0f, 0f, 0f, 1f, 0f,
        ))), false,
    )
    ReaderTheme.GREEN -> ReaderColors(
        if (paged) Color(0xFFDCEBDD) else Color(0xFFCFE2D1), Color(0xFFCCE8CF), Color(0x2A1F4020),
        ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            0.682f, 0f, 0f, 0f, 30f,
            0f, 0.733f, 0f, 0f, 45f,
            0f, 0f, 0.686f, 0f, 32f,
            0f, 0f, 0f, 1f, 0f,
        ))), true,
    )
}

interface ViewportCallbacks {
    fun onTapCenter()
    fun onInteraction()
    fun onNoteTap(page: Int)
    fun onHighlightTap(h: Highlight)
    fun onBrightness(delta: Float)
    fun onSelection()
    fun onMaskLong(m: com.nusha.okuyucu.data.Mask) {}
}

private enum class Drag { PAN, EDGE_CANDIDATE, EDGE, INK, HANDLE1, HANDLE2, EXTEND, REGION, FOCUS, NONE }

@Composable
fun PdfViewport(
    c: PaneController,
    theme: ReaderTheme,
    tapZones: Boolean,
    tagColors: Map<String, Color>,
    callbacks: ViewportCallbacks,
    modifier: Modifier = Modifier,
    focusBand: Int = 1,
) {
    val colors = readerColors(theme, c.mode == com.nusha.okuyucu.data.ReadMode.PAGED)
    val cb by rememberUpdatedState(callbacks)
    val zones by rememberUpdatedState(tapZones)
    val notePainter = rememberVectorPainter(Icons.Rounded.StickyNote2)
    val maskPainter = rememberVectorPainter(Icons.Rounded.VisibilityOff)
    val focusSize by rememberUpdatedState(focusBand)
    val d = c.density

    // Görünür alan değişince sayfaları çiz
    LaunchedEffect(c) {
        snapshotFlow { listOf(c.scrollX, c.scrollY, c.zoom, c.pagedIndex, c.swipe, c.viewW, c.viewH, c.version, c.mode) }
            .debounce(90)
            .collect { c.requestRenders() }
    }

    val loading by remember(c) { androidx.compose.runtime.derivedStateOf { c.ready && c.visiblePages().any { c.bitmaps[it]?.version != c.version } } }
    val shimmerT = if (loading) {
        val tr = androidx.compose.animation.core.rememberInfiniteTransition(label = "pg")
        tr.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1300, easing = androidx.compose.animation.core.LinearEasing)), label = "t").value
    } else 0f

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { c.setViewSize(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(c) {
                val slop = viewConfiguration.touchSlop
                val longPress = viewConfiguration.longPressTimeoutMillis
                val doubleTap = viewConfiguration.doubleTapTimeoutMillis
                val edge = 22f * d
                var lastTap = 0L
                var lastTapPos = Offset.Zero
                var tapJob: Job? = null
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        c.stopAnimations()
                        cb.onInteraction()
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var moved = false
                        var multi = false
                        var longPressed = false
                        var acc = Offset.Zero
                        val handles = c.handlePositions()
                        var mode = when {
                            handles != null && (down.position - handles.first).getDistance() < 34f * d -> Drag.HANDLE1
                            handles != null && (down.position - handles.second).getDistance() < 34f * d -> Drag.HANDLE2
                            c.focus && abs(down.position.x - (size.width - 22f * d)) < 30f * d &&
                                abs(down.position.y - c.focusY * size.height) < 40f * d -> Drag.FOCUS
                            c.regionMode != null -> if (c.regionStart(down.position)) Drag.REGION else Drag.NONE
                            c.inkTool != null -> if (c.inkStart(down.position)) Drag.INK else Drag.PAN
                            down.position.x < edge -> Drag.EDGE_CANDIDATE
                            else -> Drag.PAN
                        }
                        val trackLong = mode == Drag.PAN || mode == Drag.EDGE_CANDIDATE
                        val t0 = System.currentTimeMillis()
                        var lastPos = down.position
                        while (true) {
                            val event = if (trackLong && !moved && !longPressed && !multi) {
                                val remaining = longPress - (System.currentTimeMillis() - t0)
                                withTimeoutOrNull(remaining.coerceAtLeast(1)) { awaitPointerEvent() }
                            } else awaitPointerEvent()
                            if (event == null) {
                                // uzun basma: test bandı ya da metin seçimi
                                longPressed = true
                                val m = if (c.data.masks.isNotEmpty()) c.maskAt(down.position) else null
                                if (m != null && c.testMode) { mode = Drag.NONE; cb.onMaskLong(m); continue }
                                mode = Drag.EXTEND
                                c.startSelection(down.position) { ok -> if (ok) cb.onSelection() }
                                continue
                            }
                            event.changes.firstOrNull()?.let { lastPos = it.position }
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (pressed.size >= 2) {
                                if (mode == Drag.INK) c.inkCancel()
                                multi = true; moved = true
                                if (mode != Drag.HANDLE1 && mode != Drag.HANDLE2) mode = Drag.PAN
                                c.transform(event.calculateCentroid(), event.calculateZoom(), event.calculatePan())
                                event.changes.forEach { it.consume() }
                                continue
                            }
                            if (multi) { event.changes.forEach { it.consume() }; continue }
                            val ch = pressed[0]
                            val delta = ch.positionChange()
                            tracker.addPosition(ch.uptimeMillis, ch.position)
                            if (!moved) {
                                acc += delta
                                if (acc.getDistance() > slop || mode == Drag.INK || mode == Drag.REGION || mode == Drag.FOCUS) {
                                    moved = true
                                    if (mode == Drag.EDGE_CANDIDATE) mode = if (abs(acc.y) > abs(acc.x) * 1.4f) Drag.EDGE else Drag.PAN
                                } else continue
                            }
                            when (mode) {
                                Drag.HANDLE1 -> c.moveHandle(1, ch.position)
                                Drag.HANDLE2, Drag.EXTEND -> c.moveHandle(2, ch.position)
                                Drag.INK -> c.inkMove(ch.position)
                                Drag.REGION -> c.regionMove(ch.position)
                                Drag.FOCUS -> c.focusY = (c.focusY + delta.y / size.height).coerceIn(0.08f, 0.92f)
                                Drag.NONE -> Unit
                                Drag.EDGE -> cb.onBrightness(-delta.y / size.height * 1.4f)
                                else -> c.pan(delta)
                            }
                            ch.consume()
                        }
                        val upPos = lastPos
                        when {
                            mode == Drag.INK -> c.inkEnd()
                            mode == Drag.REGION -> if (moved) c.regionEnd() else c.regionCancel()
                            mode == Drag.FOCUS || mode == Drag.NONE -> Unit
                            mode == Drag.HANDLE1 || mode == Drag.HANDLE2 || mode == Drag.EXTEND -> cb.onSelection()
                            multi -> c.settleSwipe()
                            moved && mode == Drag.PAN -> c.endDrag(tracker.calculateVelocity())
                            !moved && !longPressed -> {
                                val now = System.currentTimeMillis()
                                val w = size.width
                                val inCenter = !zones || (upPos.x > w * 0.25f && upPos.x < w * 0.75f) || c.zoom > 1.05f
                                val mask = if (c.testMode) c.maskAt(upPos) else null
                                if (c.selection != null) { c.clearSelection(); cb.onSelection() }
                                else if (c.inkTool != null || c.regionMode != null) Unit
                                else if (mask != null) c.toggleReveal(mask)
                                else if (!inCenter) {
                                    tapJob?.cancel()
                                    if (upPos.x < w * 0.25f) c.prev() else c.next()
                                } else if (now - lastTap < doubleTap && (upPos - lastTapPos).getDistance() < 48f * d) {
                                    tapJob?.cancel(); lastTap = 0L
                                    c.doubleTap(upPos)
                                } else {
                                    lastTap = now; lastTapPos = upPos
                                    tapJob?.cancel()
                                    tapJob = launch {
                                        delay(doubleTap)
                                        handleTap(c, upPos, d, cb)
                                    }
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(colors.bg)
            if (c.geoms.isEmpty()) return@Canvas
            val vis = c.visiblePages()
            for (i in vis) {
                val g = c.geoms[i]
                val pl = c.placement(i)
                val w = g.dw * pl.scale
                val h = g.dh * pl.scale
                if (pl.left > size.width || pl.top > size.height || pl.left + w < 0 || pl.top + h < 0) continue
                // gölge
                if (colors.shadow.alpha > 0f) {
                    for (k in 1..3) {
                        val o = k * 1.6f * d
                        drawRoundRect(colors.shadow.copy(alpha = colors.shadow.alpha / (k * 1.6f)), Offset(pl.left - o * 0.4f, pl.top + o * 0.2f), Size(w + o * 0.8f, h + o * 1.1f), CornerRadius(o))
                    }
                }
                drawRect(colors.paper, Offset(pl.left, pl.top), Size(w, h))
                val b = c.bitmaps[i]
                if (b != null && b.version == c.version) {
                    drawImage(
                        b.bmp, dstOffset = IntOffset(pl.left.toInt(), pl.top.toInt()),
                        dstSize = IntSize(w.toInt() + 1, h.toInt() + 1),
                        colorFilter = colors.filter, filterQuality = FilterQuality.Medium,
                    )
                } else {
                    drawShimmer(pl.left, pl.top, w, h, colors.paper, shimmerT)
                }
                val t = c.tiles[i]
                if (t != null && t.version == c.version) {
                    val x = pl.left + t.ux0 * pl.scale
                    val y = pl.top + t.uy0 * pl.scale
                    drawImage(
                        t.bmp, dstOffset = IntOffset(x.toInt(), y.toInt()),
                        dstSize = IntSize(((t.ux1 - t.ux0) * pl.scale).toInt() + 1, ((t.uy1 - t.uy0) * pl.scale).toInt() + 1),
                        colorFilter = colors.filter, filterQuality = FilterQuality.Medium,
                    )
                }
                val tr = g.toScreen(pl.left, pl.top, pl.scale)
                clipRect(pl.left, pl.top, pl.left + w, pl.top + h) {
                    drawOverlays(c, i, tr, colors, tagColors)
                }
                // kendini test et bantları
                if (c.data.masks.isNotEmpty()) clipRect(pl.left, pl.top, pl.left + w, pl.top + h) {
                    c.data.masks.forEach { m ->
                        if (m.page != i) return@forEach
                        val a = tr.map(m.rect[0], m.rect[1]); val b = tr.map(m.rect[2], m.rect[3])
                        val tl = Offset(minOf(a.x, b.x), minOf(a.y, b.y))
                        val sz = Size(kotlin.math.abs(b.x - a.x), kotlin.math.abs(b.y - a.y))
                        if (c.testMode && m.id !in c.revealed) {
                            drawRoundRect(if (colors.multiply) Color(0xFFC9CED6) else Color(0xFF3A3D44), tl, sz, CornerRadius(6f * d))
                            val ic = minOf(22f * d, sz.height * 0.7f, sz.width * 0.7f)
                            translate(tl.x + sz.width / 2 - ic / 2, tl.y + sz.height / 2 - ic / 2) {
                                with(maskPainter) { draw(Size(ic, ic), colorFilter = ColorFilter.tint(if (colors.multiply) Color(0xFF6B7280) else Color(0xFF9CA3AF))) }
                            }
                        } else if (c.testMode) {
                            drawRoundRect(Color(0xFF2F9E7A), tl, sz, CornerRadius(6f * d), style = Stroke(1.5f * d, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f * d, 6f * d))))
                        }
                    }
                }
                // canlı bölge çerçevesi
                if (c.regionPage == i) {
                    val ra = c.regionA; val rb = c.regionB
                    if (ra != null && rb != null) {
                        val a = tr.map(ra.x, ra.y); val b = tr.map(rb.x, rb.y)
                        val tl = Offset(minOf(a.x, b.x), minOf(a.y, b.y))
                        val sz = Size(kotlin.math.abs(b.x - a.x), kotlin.math.abs(b.y - a.y))
                        val col = if (c.regionMode == RegionMode.MASK) Color(0xFF6B7280) else Color(0xFF4F46E5)
                        drawRect(col.copy(alpha = 0.15f), tl, sz)
                        drawRect(col, tl, sz, style = Stroke(2f * d, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f * d, 6f * d))))
                    }
                }
                // yer imi şeridi
                if (i in c.data.bookmarks) {
                    val rw = 16f * d; val rh = 30f * d
                    val rx = pl.left + w - rw - 18f * d
                    val p = Path().apply {
                        moveTo(rx, pl.top); lineTo(rx + rw, pl.top); lineTo(rx + rw, pl.top + rh)
                        lineTo(rx + rw / 2, pl.top + rh - 6f * d); lineTo(rx, pl.top + rh); close()
                    }
                    drawPath(p, Color(0xFFD9AE5F))
                }
                // etiket şeritleri
                val tags = c.data.pageTags[i].orEmpty().mapNotNull { tagColors[it] }
                tags.forEachIndexed { k, col ->
                    drawRoundRect(col, Offset(pl.left + w - 5f * d, pl.top + 60f * d + k * 32f * d), Size(5f * d, 26f * d), CornerRadius(3f * d))
                }
                // not simgesi
                if (c.data.notes.any { it.page == i }) {
                    val s = 24f * d
                    val nx = pl.left + w - s - 6f * d; val ny = pl.top + h - s - 6f * d
                    drawRoundRect(Color(0xE6FFD866), Offset(nx, ny), Size(s, s), CornerRadius(7f * d))
                    translate(nx + 4f * d, ny + 4f * d) {
                        with(notePainter) { draw(Size(s - 8f * d, s - 8f * d), colorFilter = ColorFilter.tint(Color(0xFF5A4300))) }
                    }
                }
            }
            // odak modu
            if (c.focus) {
                val bandH = listOf(72f, 112f, 168f)[focusSize.coerceIn(0, 2)] * d
                val cy = c.focusY * size.height
                val top = (cy - bandH / 2).coerceAtLeast(0f)
                val bottom = (cy + bandH / 2).coerceAtMost(size.height)
                val dim = Color.Black.copy(alpha = if (colors.multiply) 0.55f else 0.72f)
                drawRect(dim, Offset.Zero, Size(size.width, top))
                drawRect(dim, Offset(0f, bottom), Size(size.width, size.height - bottom))
                val hx = size.width - 22f * d
                drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(hx - 4f * d, cy - 22f * d), Size(8f * d, 44f * d), CornerRadius(4f * d))
            }
            // seçim tutamaçları
            c.handlePositions()?.let { (a, bpos) ->
                val col = Color(0xFF2F7FD6)
                listOf(a, bpos).forEachIndexed { k, p ->
                    val y = p.y
                    drawLine(col, Offset(p.x, y - 22f * d), Offset(p.x, y + 4f * d), 2.5f * d)
                    drawCircle(col, 8f * d, Offset(p.x, if (k == 0) y - 26f * d else y + 10f * d))
                }
            }
        }
    }
}

private fun handleTap(c: PaneController, p: Offset, d: Float, cb: ViewportCallbacks) {
    // not simgesi
    for (i in c.visiblePages()) {
        if (c.data.notes.none { it.page == i }) continue
        val pl = c.placement(i)
        val g = c.geoms[i]
        val s = 24f * d
        val nx = pl.left + g.dw * pl.scale - s - 6f * d; val ny = pl.top + g.dh * pl.scale - s - 6f * d
        if (p.x in nx - 12f * d..nx + s + 12f * d && p.y in ny - 12f * d..ny + s + 12f * d) { cb.onNoteTap(i); return }
    }
    c.highlightAt(p)?.let { cb.onHighlightTap(it); return }
    cb.onTapCenter()
}

private fun DrawScope.drawShimmer(x: Float, y: Float, w: Float, h: Float, paper: Color, t: Float) {
    val base = paper
    val hi = if (paper.red < 0.3f) Color(0xFF1E1E1E) else Color(0xFFF0EEEA)
    val sx = x - w + t * w * 3
    drawRect(Brush.linearGradient(listOf(base, hi, base), Offset(sx, y), Offset(sx + w * 0.6f, y + h * 0.3f)), Offset(x, y), Size(w, h))
    // metin satırı hissi veren iskelet
    val lineH = 7f * (w / 400f).coerceIn(0.6f, 2f)
    var yy = y + h * 0.08f
    val col = if (paper.red < 0.3f) Color(0x14FFFFFF) else Color(0x0D000000)
    while (yy < y + h * 0.9f) {
        drawRoundRect(col, Offset(x + w * 0.1f, yy), Size(w * 0.8f, lineH), CornerRadius(lineH / 2))
        yy += lineH * 2.6f
    }
}

private fun DrawScope.drawOverlays(c: PaneController, page: Int, tr: Affine, colors: ReaderColors, tagColors: Map<String, Color>) {
    val data = c.data
    val scale = tr.scaleFactor()
    // vurgular
    data.highlights.forEach { h ->
        if (h.page != page) return@forEach
        val col = h.color.toColor().copy(alpha = if (colors.multiply) 0.55f else 0.38f)
        h.quads.forEach { q -> drawPath(quadPath(tr, q), col, blendMode = if (colors.multiply) BlendMode.Multiply else BlendMode.SrcOver) }
    }
    // arama sonuçları
    if (c.hits.isNotEmpty()) {
        c.hits.forEachIndexed { idx, hit ->
            if (hit.page != page) return@forEachIndexed
            val r = hit.rect
            val q = floatArrayOf(r[0], r[1], r[2], r[1], r[0], r[3], r[2], r[3])
            val current = idx == c.hitIndex
            drawPath(quadPath(tr, q), if (current) Color(0x99FF8A00) else Color(0x66FFD400), blendMode = if (colors.multiply) BlendMode.Multiply else BlendMode.SrcOver)
            if (current) drawPath(quadPath(tr, q), Color(0xFFFF8A00), style = Stroke(1.5f * c.density))
        }
    }
    // sesli okuma: okunan satır
    c.speakLine?.let { (p, r) ->
        if (p == page) {
            val q = floatArrayOf(r[0] - 2f, r[1] - 1f, r[2] + 2f, r[1] - 1f, r[0] - 2f, r[3] + 1f, r[2] + 2f, r[3] + 1f)
            drawPath(quadPath(tr, q), Color(0x550EA5E9), blendMode = if (colors.multiply) BlendMode.Multiply else BlendMode.SrcOver)
        }
    }
    // seçim
    c.selection?.let { s ->
        if (s.page == page) s.quads.forEach { q -> drawPath(quadPath(tr, q), Color(0x552F7FD6)) }
    }
    // mürekkep
    val sel = if (c.lassoPage == page) c.lassoSel.toSet() else emptySet()
    val off = c.moveOff
    data.ink.forEach { s ->
        if (s.page != page) return@forEach
        if (s.id in sel && off != Offset.Zero) {
            val pts = FloatArray(s.points.size) { i -> s.points[i] + if (i % 2 == 0) off.x else off.y }
            drawStroke(tr, pts, s.width * scale, s.color.toColor().copy(alpha = s.alpha), colors)
        } else drawStroke(tr, s.points, s.width * scale, s.color.toColor().copy(alpha = s.alpha), colors)
    }
    // kement: canlı çokgen ve seçim çerçevesi
    if (c.lassoPage == page && c.lassoPts.size >= 4) {
        val path = Path(); val a = tr.map(c.lassoPts[0], c.lassoPts[1]); path.moveTo(a.x, a.y)
        var i = 2; while (i < c.lassoPts.size - 1) { val q = tr.map(c.lassoPts[i], c.lassoPts[i + 1]); path.lineTo(q.x, q.y); i += 2 }
        path.close()
        drawPath(path, Color(0x224F46E5)); drawPath(path, Color(0xFF4F46E5), style = Stroke(1.5f * c.density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
    }
    if (sel.isNotEmpty()) c.lassoBounds()?.let { b ->
        val pad = 8f * c.density
        val p0 = tr.map(b[0] + off.x, b[1] + off.y); val p1 = tr.map(b[2] + off.x, b[3] + off.y)
        val l = minOf(p0.x, p1.x) - pad; val tp = minOf(p0.y, p1.y) - pad
        drawRoundRect(Color(0xFF4F46E5), Offset(l, tp), Size(abs(p1.x - p0.x) + 2 * pad, abs(p1.y - p0.y) + 2 * pad), CornerRadius(8f * c.density),
            style = Stroke(1.5f * c.density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))))
    }
    if (c.livePage == page && c.livePoints.size >= 2 && c.inkTool != InkTool.ERASER && c.inkTool != InkTool.LASSO) {
        val marker = c.inkTool == InkTool.MARKER
        val wDp = if (marker) listOf(10f, 16f, 24f)[c.inkWidth] else listOf(1.5f, 3f, 6f)[c.inkWidth]
        drawStroke(tr, c.livePoints.toFloatArray(), wDp * c.density, c.inkColor.toColor().copy(alpha = if (marker) 0.35f else 1f), colors)
    }
}

private fun DrawScope.drawStroke(tr: Affine, pts: FloatArray, width: Float, color: Color, colors: ReaderColors) {
    if (pts.size < 2) return
    val path = Path()
    val p0 = tr.map(pts[0], pts[1])
    path.moveTo(p0.x, p0.y)
    var i = 2
    var prev = p0
    while (i < pts.size - 1) {
        val p = tr.map(pts[i], pts[i + 1])
        val mid = Offset((prev.x + p.x) / 2, (prev.y + p.y) / 2)
        path.quadraticTo(prev.x, prev.y, mid.x, mid.y)
        prev = p
        i += 2
    }
    path.lineTo(prev.x, prev.y)
    // gece modunda koyu mürekkebi açığa çevir ki görünsün
    val c = if (!colors.multiply && color.red + color.green + color.blue < 0.4f) Color(0xFFE8E8E8).copy(alpha = color.alpha) else color
    drawPath(path, c, style = Stroke(width = width.coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun quadPath(tr: Affine, q: FloatArray): Path {
    val ul = tr.map(q[0], q[1]); val ur = tr.map(q[2], q[3]); val ll = tr.map(q[4], q[5]); val lr = tr.map(q[6], q[7])
    return Path().apply { moveTo(ul.x, ul.y); lineTo(ur.x, ur.y); lineTo(lr.x, lr.y); lineTo(ll.x, ll.y); close() }
}
