package com.nusha.okuyucu.ui.reader

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Şekil tanıma: elle çizilen nokta dizisine çizgi, ok, elips ve dikdörtgen uydurur
 * (en küçük kareler / yakınlık ölçütleri). Tanınamazsa null.
 */
object Shapes {
    enum class Kind { LINE, ARROW, ELLIPSE, RECT }
    class Result(val kind: Kind, val points: FloatArray, val rect: FloatArray? = null)

    private fun len(p: FloatArray): Float {
        var l = 0f; var i = 2
        while (i < p.size - 1) { l += hypot(p[i] - p[i - 2], p[i + 1] - p[i - 1]); i += 2 }
        return l
    }

    /** Noktanın (ax,ay)-(bx,by) doğrusuna uzaklığı. */
    private fun distLine(x: Float, y: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = bx - ax; val dy = by - ay; val l = hypot(dx, dy)
        if (l < 1e-3f) return hypot(x - ax, y - ay)
        return abs(dy * x - dx * y + bx * ay - by * ax) / l
    }

    /** En küçük kareler doğrusu ile en büyük sapma / uzunluk oranı. */
    private fun straightness(p: FloatArray, from: Int, to: Int): Float {
        val ax = p[from]; val ay = p[from + 1]; val bx = p[to]; val by = p[to + 1]
        val l = hypot(bx - ax, by - ay).coerceAtLeast(1f)
        var mx = 0f; var i = from
        while (i <= to) { mx = maxOf(mx, distLine(p[i], p[i + 1], ax, ay, bx, by)); i += 2 }
        return mx / l
    }

    fun recognize(p: FloatArray): Result? {
        val n = p.size / 2
        if (n < 6) return null
        var x0 = Float.MAX_VALUE; var y0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
        for (i in 0 until n) { x0 = minOf(x0, p[2 * i]); x1 = maxOf(x1, p[2 * i]); y0 = minOf(y0, p[2 * i + 1]); y1 = maxOf(y1, p[2 * i + 1]) }
        val w = x1 - x0; val h = y1 - y0; val diag = hypot(w, h)
        if (diag < 12f) return null
        val total = len(p)
        val gap = hypot(p[p.size - 2] - p[0], p[p.size - 1] - p[1])

        // ---- düz çizgi ----
        if (straightness(p, 0, p.size - 2) < 0.06f && total < gap * 1.15f)
            return Result(Kind.LINE, floatArrayOf(p[0], p[1], p[p.size - 2], p[p.size - 1]))

        // ---- ok: uzun düz gövde + kısa uç ----
        var far = 0; var fd = 0f
        for (i in 0 until n) { val d = hypot(p[2 * i] - p[0], p[2 * i + 1] - p[1]); if (d > fd) { fd = d; far = i } }
        if (far in (n / 2) until n - 2 && straightness(p, 0, far * 2) < 0.07f) {
            val tail = FloatArray(p.size - far * 2); System.arraycopy(p, far * 2, tail, 0, tail.size)
            val tl = len(tail)
            if (tl in fd * 0.08f..fd * 0.7f) {
                val tx = p[far * 2]; val ty = p[far * 2 + 1]
                val ang = atan2(ty - p[1], tx - p[0])
                val hl = (fd * 0.18f).coerceIn(10f, 40f)
                val a1 = ang + Math.PI.toFloat() * 0.82f; val a2 = ang - Math.PI.toFloat() * 0.82f
                return Result(Kind.ARROW, floatArrayOf(p[0], p[1], tx, ty, tx + hl * cos(a1), ty + hl * sin(a1), tx, ty, tx + hl * cos(a2), ty + hl * sin(a2)))
            }
        }

        // ---- kapalı şekiller ----
        if (gap > diag * 0.28f || total < diag * 1.6f) return null
        val cx = (x0 + x1) / 2; val cy = (y0 + y1) / 2; val rx = w / 2; val ry = h / 2
        if (rx < 6f || ry < 6f) return null
        // elips sapması: (x/rx)^2 + (y/ry)^2 ≈ 1
        var se = 0f
        for (i in 0 until n) { val u = (p[2 * i] - cx) / rx; val v = (p[2 * i + 1] - cy) / ry; val r = sqrt(u * u + v * v); se += (r - 1) * (r - 1) }
        val ellipseErr = sqrt(se / n)
        // dikdörtgen: noktaların kenarlara yakınlığı
        val tol = minOf(w, h) * 0.13f
        var near = 0
        for (i in 0 until n) {
            val x = p[2 * i]; val y = p[2 * i + 1]
            val d = minOf(minOf(abs(x - x0), abs(x - x1)), minOf(abs(y - y0), abs(y - y1)))
            if (d <= tol) near++
        }
        val rectScore = near.toFloat() / n
        // köşe yoğunluğu: dikdörtgende köşelere yakın nokta olur, elipste olmaz
        var corners = 0
        val ct = diag * 0.12f
        listOf(x0 to y0, x1 to y0, x0 to y1, x1 to y1).forEach { (qx, qy) -> if ((0 until n).any { hypot(p[2 * it] - qx, p[2 * it + 1] - qy) < ct }) corners++ }
        if (rectScore > 0.86f && corners >= 3) {
            return Result(Kind.RECT, floatArrayOf(x0, y0, x1, y0, x1, y1, x0, y1, x0, y0), floatArrayOf(x0, y0, x1, y1))
        }
        if (ellipseErr < 0.16f) {
            val k = 56
            val out = FloatArray((k + 1) * 2)
            for (i in 0..k) { val t = (2 * Math.PI * i / k).toFloat(); out[2 * i] = cx + rx * cos(t); out[2 * i + 1] = cy + ry * sin(t) }
            return Result(Kind.ELLIPSE, out)
        }
        return null
    }

    /** Nokta çokgenin içinde mi (ışın yöntemi). */
    fun inside(x: Float, y: Float, poly: List<Float>): Boolean {
        var c = false; val n = poly.size / 2; var j = n - 1
        for (i in 0 until n) {
            val xi = poly[2 * i]; val yi = poly[2 * i + 1]; val xj = poly[2 * j]; val yj = poly[2 * j + 1]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 1e-6f) + xi) c = !c
            j = i
        }
        return c
    }
}
