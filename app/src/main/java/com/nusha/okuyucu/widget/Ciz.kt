package com.nusha.okuyucu.widget

import android.graphics.*
import kotlin.math.absoluteValue

/** Widget resimleri: kitap kapağı, halka, okuma çubukları. */
object Ciz {
    private fun bos(w: Int, h: Int) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    private val KAPAK = listOf(0xFF5C86C9 to 0xFF1E3764, 0xFF3F8C86 to 0xFF17443F, 0xFF7B8494 to 0xFF3A414D, 0xFF5D6E9E to 0xFF272F4E, 0xFF5FA0BF to 0xFF1D4759, 0xFF6F8A86 to 0xFF2C403D)
    fun kapak(ad: String): Bitmap = bos(200, 284).also { b -> val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); val (x, y) = KAPAK[ad.hashCode().absoluteValue % KAPAK.size]
        c.clipPath(Path().apply { addRoundRect(0f, 0f, 200f, 284f, floatArrayOf(12f, 12f, 30f, 30f, 30f, 30f, 12f, 12f), Path.Direction.CW) }); p.shader = LinearGradient(0f, 0f, 200f, 284f, x.toInt(), y.toInt(), Shader.TileMode.CLAMP); c.drawPaint(p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = 0x73E4EEFF; repeat(13) { i -> val h = 78f + i * 18; val d = (26 - i * 4) * .9f; c.drawPath(Path().apply { moveTo(-20f, h); cubicTo(50f, h, 60f, h + if (i < 7) d else -d, 110f, h + d); cubicTo(160f, h + d, 190f, h, 240f, h) }, p) }
        p.style = Paint.Style.FILL; p.color = 0x38000000; c.drawRect(0f, 0f, 16f, 284f, p) }
    fun halka(oran: Float): Bitmap = bos(300, 300).also { b -> val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 22f; strokeCap = Paint.Cap.ROUND; color = 0xFF454B57.toInt() }; val r = RectF(20f, 20f, 280f, 280f); c.drawArc(r, 0f, 360f, false, p); if (oran > 0) { p.color = 0xFF9BBDF5.toInt(); c.drawArc(r, -90f, 360 * oran.coerceIn(.01f, 1f), false, p) } }
    fun cubuk(g: List<Long>): Bitmap = bos(360, 160).also { b -> val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); val m = g.max().coerceAtLeast(1); g.forEachIndexed { i, x -> val h = 34f + 126f * x / m; p.color = if (i == g.lastIndex) 0xFF9BBDF5.toInt() else 0xFF454B57.toInt(); c.drawRoundRect(i * 54f, 160 - h, i * 54f + 34, 160f, 17f, 17f, p) } }
}
