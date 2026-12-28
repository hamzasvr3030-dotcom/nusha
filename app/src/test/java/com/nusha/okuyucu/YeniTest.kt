package com.nusha.okuyucu

import com.nusha.okuyucu.data.*
import com.nusha.okuyucu.ui.yeni.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class YeniTest {
    @Test fun formulTestiDogru() { repeat(50) { t -> val l = Formuller.hazir; val q = formulTesti(l, 10, kotlin.random.Random(t)); assertEquals(10, q.size)
        q.forEach { s -> assertEquals(4, s.sik.toSet().size); val d = s.sik[s.dogru]; val f = l.filter { it.ad == d || it.yazi == d }; assertTrue(f.any { s.soru.startsWith(it.ad) || s.soru.startsWith(it.yazi) }); s.sik.filterIndexed { i, _ -> i != s.dogru }.forEach { y -> assertFalse(l.any { (it.yazi == y && s.soru == "${it.ad} hangisidir?") || (it.ad == y && s.soru == "${it.yazi} neyin formülüdür?") }) } } } }
    @Test fun gunlukPayi() { assertEquals(10, gunlukPay(120, 15)); assertEquals(120, gunlukPay(120, 1)); assertEquals(0, gunlukPay(0, 5)) }
    @Test fun yakinSayfa() { val s = listOf("Giriş ve tanımlar", "Isı iletimi Fourier yasası ile bulunur", "Reynolds sayısı akışın laminer olup olmadığını gösterir"); assertEquals(2, Yapay.yakin(s, "reynolds sayisi nedir", 2).first()); assertEquals(1, Yapay.yakin(s, "Fourier yasası", 2).first()); assertTrue(Yapay.yakin(s, "zzzz", 2).isEmpty()) }
    @Test fun yanitCoz() { val o = Yapay.coz("""{"candidates":[{"content":{"parts":[{"text":"düşünüyorum {","thought":true},{"text":"{\"cevap\":\"Evet\",\"sayfa\":4}"}]}}]}"""); assertEquals("Evet", o.getString("cevap")); assertThrows(Yapay.Hata::class.java) { Yapay.coz("{}") } }
    @Test fun bozukSoruElenir() { val l = Yapay.sorular(JSONObject("""{"sorular":[{"q":"a","o":["1","2","3","4"],"c":2,"w":"","p":5},{"q":"b","o":["1","2"],"c":0},{"q":"c","o":["1","2","3","4"],"c":7}]}"""), "d"); assertEquals(1, l.size); assertEquals(4, l[0].sayfa) }
    @Test fun okulTakvimi() { Okul.yukle("""{"dersler":[{"ad":"Isı Transferi","kisa":"Isı"}],"sinavlar":[{"ders":"Isı Transferi","final":"2027-01-10T10:30","salon":"3103","but":"2027-01-25T14:30","butSalon":"3104"}],"program":[{"gun":1,"bas":780,"bit":960,"ders":"Isı Transferi"}]}"""); val s = LibraryState(folders = listOf(Folder("f", "ISI TRANSFERİ", 0, 0)))
        val x = Okul.sinavlar(s, java.time.LocalDateTime.of(2026, 12, 28, 9, 0)); assertEquals(listOf("Final"), x.map { it.tur }); assertEquals("f", x[0].folderId); assertEquals("Bütünleme", Okul.sinavlar(s, java.time.LocalDateTime.of(2027, 1, 11, 9, 0)).single().tur)
        assertEquals("Isı Transferi" to "13:00", Okul.suAnkiDers(java.time.LocalDateTime.of(2026, 12, 28, 14, 0))); assertNull(Okul.suAnkiDers(java.time.LocalDateTime.of(2026, 12, 28, 9, 0))) }
    @Test fun tahtaKosesi() { val w = 128; val h = 170; val p = floatArrayOf(20f, 40f, 110f, 30f, 105f, 130f, 26f, 140f)
        fun ic(x: Float, y: Float): Boolean { for (i in 0..3) { val j = (i + 1) % 4; if ((p[2 * j] - p[2 * i]) * (y - p[2 * i + 1]) - (p[2 * j + 1] - p[2 * i + 1]) * (x - p[2 * i]) < 0) return false }; return true }
        val r = java.util.Random(4); val g = FloatArray(w * h) { val x = it % w; val y = it / w; (if (ic(x.toFloat(), y.toFloat())) (if (y % 17 == 5 && x in 40..90) 200f else 70f) else 190f) + r.nextFloat() * 8 }; val k = Kose.bul(g, w, h)
        for (i in 0..3) { assertTrue("köşe $i ${k.toList()}", abs(k[2 * i] * w - p[2 * i]) < 5 && abs(k[2 * i + 1] * h - p[2 * i + 1]) < 5) }; assertArrayEquals(Kose.tam, Kose.bul(FloatArray(w * h) { 100f + r.nextFloat() * 6 }, w, h), 0f) }
    @Test fun kartArkasiSaklanir() { val c = FlashCard("k", "", 0, FloatArray(0), "Süreklilik", 1, back = "A₁V₁ = A₂V₂"); assertEquals("A₁V₁ = A₂V₂", Store.fromJson(JSONObject(Store.toJson(LibraryState(cards = listOf(c))).toString())).cards.single().back) }
    @Test fun birimler() { assertEquals("100.000", sayi(100000.0)); assertEquals("14,504", sayi(14.503774)) }
}
