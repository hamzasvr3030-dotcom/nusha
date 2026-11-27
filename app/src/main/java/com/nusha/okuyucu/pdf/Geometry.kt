package com.nusha.okuyucu.pdf

import androidx.compose.ui.geometry.Offset

/** 2B afin dönüşüm. MuPDF ile aynı düzen: x' = x*a + y*c + e, y' = x*b + y*d + f */
data class Affine(
    val a: Float = 1f, val b: Float = 0f, val c: Float = 0f,
    val d: Float = 1f, val e: Float = 0f, val f: Float = 0f,
) {
    fun mapX(x: Float, y: Float) = x * a + y * c + e
    fun mapY(x: Float, y: Float) = x * b + y * d + f
    fun map(x: Float, y: Float) = Offset(mapX(x, y), mapY(x, y))
    fun map(o: Offset) = map(o.x, o.y)

    /** Önce bu dönüşüm, sonra [o]. */
    fun then(o: Affine) = Affine(
        a = a * o.a + b * o.c,
        b = a * o.b + b * o.d,
        c = c * o.a + d * o.c,
        d = c * o.b + d * o.d,
        e = e * o.a + f * o.c + o.e,
        f = e * o.b + f * o.d + o.f,
    )

    fun invert(): Affine {
        val det = a * d - b * c
        if (det == 0f) return Affine()
        val ia = d / det
        val ib = -b / det
        val ic = -c / det
        val id = a / det
        return Affine(ia, ib, ic, id, -(e * ia + f * ic), -(e * ib + f * id))
    }

    fun scaleFactor(): Float = kotlin.math.sqrt(kotlin.math.abs(a * d - b * c))

    fun toMatrix() = com.artifex.mupdf.fitz.Matrix(a, b, c, d, e, f)

    companion object {
        fun translate(x: Float, y: Float) = Affine(e = x, f = y)
        fun scale(s: Float) = Affine(a = s, d = s)
    }
}

/** Bir sayfanın kırpma ve döndürme sonrası görüntü geometrisi. */
data class PageGeom(
    val x0: Float, val y0: Float, val x1: Float, val y1: Float, // kırpılmış dikdörtgen (sayfa koordinatı)
    val rotation: Int,
) {
    val cw get() = x1 - x0
    val ch get() = y1 - y0
    /** Döndürülmüş görüntü boyutu (birim = PDF noktası). */
    val dw get() = if (rotation % 180 == 0) cw else ch
    val dh get() = if (rotation % 180 == 0) ch else cw
    val aspect get() = dh / dw

    /** Sayfa koordinatı -> görüntü birimi (0..dw, 0..dh). */
    val toUnit: Affine
        get() {
            val t = Affine.translate(-x0, -y0)
            val r = when (rotation) {
                90 -> Affine(0f, 1f, -1f, 0f, ch, 0f)
                180 -> Affine(-1f, 0f, 0f, -1f, cw, ch)
                270 -> Affine(0f, -1f, 1f, 0f, 0f, cw)
                else -> Affine()
            }
            return t.then(r)
        }

    /** Sayfa -> ekran: (left, top) noktasında [scale] ölçeğiyle çizilmiş sayfa için. */
    fun toScreen(left: Float, top: Float, scale: Float): Affine =
        toUnit.then(Affine.scale(scale)).then(Affine.translate(left, top))
}
