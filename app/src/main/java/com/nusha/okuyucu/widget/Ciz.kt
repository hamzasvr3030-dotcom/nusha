package com.nusha.okuyucu.widget

import android.graphics.*
import kotlin.math.absoluteValue

/** Widget resimleri: kitap kapağı, halka, okuma çubukları. */
object Ciz {
    private fun bos(w: Int, h: Int) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    private val KAPAK = listOf(0xFF8C8C90 to 0xFF2A2A2D, 0xFF6A6A6F to 0xFF1A1A1C, 0xFFB4B4B8 to 0xFF4A4A4E, 0xFF55555A to 0xFF111112, 0xFF9A9A9F to 0xFF333336, 0xFF77777B to 0xFF202022)
    fun kapak(ad: String): Bitmap = bos(200, 284).also { b -> val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); val (x, y) = KAPAK[ad.hashCode().absoluteValue % KAPAK.size]
        c.clipPath(Path().apply { addRoundRect(0f, 0f, 200f, 284f, floatArrayOf(12f, 12f, 30f, 30f, 30f, 30f, 12f, 12f), Path.Direction.CW) }); p.shader = LinearGradient(0f, 0f, 200f, 284f, x.toInt(), y.toInt(), Shader.TileMode.CLAMP); c.drawPaint(p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = 0x73E4EEFF; repeat(13) { i -> val h = 78f + i * 18; val d = (26 - i * 4) * .9f; c.drawPath(Path().apply { moveTo(-20f, h); cubicTo(50f, h, 60f, h + if (i < 7) d else -d, 110f, h + d); cubicTo(160f, h + d, 190f, h, 240f, h) }, p) }
        p.style = Paint.Style.FILL; p.color = 0x38000000; c.drawRect(0f, 0f, 16f, 284f, p) }
    fun halka(oran: Float): Bitmap = bos(300, 300).also { b -> val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 22f; strokeCap = Paint.Cap.ROUND; color = 0xFF3E3E41.toInt() }; val r = RectF(20f, 20f, 280f, 280f); c.drawArc(r, 0f, 360f, false, p); if (oran > 0) { p.color = 0xFFF2F2F3.toInt(); c.drawArc(r, -90f, 360 * oran.coerceIn(.01f, 1f), false, p) } }
    fun cubuk(g: List<Long>): Bitmap = bos(360, 160).also { b -> val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); val m = g.max().coerceAtLeast(1); g.forEachIndexed { i, x -> val h = 34f + 126f * x / m; p.color = if (i == g.lastIndex) 0xFFF2F2F3.toInt() else 0xFF3E3E41.toInt(); c.drawRoundRect(i * 54f, 160 - h, i * 54f + 34, 160f, 17f, 17f, p) } }
}
