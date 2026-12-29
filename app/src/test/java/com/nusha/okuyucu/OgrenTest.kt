package com.nusha.okuyucu

import com.nusha.okuyucu.data.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
import com.nusha.okuyucu.data.Soru as S

class OgrenTest {
    private val q = S("2+2?", listOf("3", "4", "5", "6"), 1, "Toplama")
    @Test fun yanlisAraliklari() {
        var l = Yanlislar.ekle(emptyList(), q, "Mat", 100); assertEquals(101, l[0].due); assertTrue(Yanlislar.bugunku(l, 100).isEmpty()); assertEquals(1, Yanlislar.bugunku(l, 101).size)
        l = Yanlislar.cevap(l, q.soru, true, 101); assertEquals(104, l[0].due); l = Yanlislar.cevap(l, q.soru, true, 104); assertEquals(111, l[0].due); assertTrue(Yanlislar.cevap(l, q.soru, true, 111).isEmpty())
        l = Yanlislar.cevap(l, q.soru, false, 111); assertEquals(1, l.size); assertEquals(112L to 0, l[0].due to l[0].step); assertEquals(2, l[0].kez); assertEquals(1, Yanlislar.ekle(l, q, "Mat", 120).size)
        assertEquals(l[0], Yanlislar.oku(JSONObject(Yanlislar.json(l[0]).toString()))) }
    @Test fun saklama() {
        val c = Cozum("a", 5, "soru", listOf("m = 2 kg"), "F", listOf(Adim("Yasa", "F = m a\nF = 2·3", "Newton")), "6 N"); val s = SesNot("r", "Ad", listOf("x"), listOf("y"), "metin"); val a = Anlatim("n", 7, "Bernoulli", 80, listOf("d"), listOf("e"), listOf("p" to "q"), "s?")
        assertEquals(c, OgrenJson.cozum(JSONObject(OgrenJson.cozum(c).toString()))); assertEquals(s, OgrenJson.ses(JSONObject(OgrenJson.ses(s).toString()))); assertEquals(a, OgrenJson.anlatim(JSONObject(OgrenJson.anlatim(a).toString()))); assertEquals(100, OgrenJson.anlatim(JSONObject("{\"p\":900}")).puan) }
    @Test fun boslukDoldurma() {
        val t = "Reynolds sayısı boruda akışın laminer ya da türbülanslı olduğunu gösteren boyutsuz bir büyüklüktür. Laminer akışta sürtünme katsayısı yalnızca Reynolds sayısına bağlıdır. Türbülanslı akışta pürüzlülük sürtünme katsayısını belirgin biçimde artırır. Basınç düşüşü boru uzunluğuyla doğru, çapla ters orantılı olarak değişir. Süreklilik denklemi kütlenin korunduğunu, Bernoulli denklemi enerjinin korunduğunu anlatır. Viskozite akışkanın akmaya gösterdiği direnci ölçer ve sıcaklıkla değişir. Bernoulli denklemi sürtünmesiz akışta basınç ile hızı birbirine bağlar. Pürüzlülük arttıkça basınç düşüşü büyür. "
        val s = List(3) { t }; repeat(20) { i -> val l = Bosluk.uret(listOf("d" to s), 5, Random(i)); assertTrue(l.size >= 3); l.forEach { x -> assertEquals(4, x.sik.toSet().size); assertTrue("______" in x.soru); assertTrue(x.neden.lowercase(TRL).contains(x.sik[x.dogru])); x.sik.filterIndexed { k, _ -> k != x.dogru }.forEach { y -> assertFalse(sade(y) in sade(x.neden)) } } }
        assertTrue(Bosluk.uret(listOf("d" to listOf("Kısa.")), 5).isEmpty()) }
}
