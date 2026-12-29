package com.nusha.okuyucu.data

import com.nusha.okuyucu.App
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

// ============================ Yanlış defteri: sorunun kendisi ============================
/** Yanlış yapılan soru: şıklarıyla saklanır, 1, 3 ve 7 gün sonra yeniden sorulur. due = epochDay. */
data class YanlisSoru(val id: String, val soru: Soru, val ders: String, val due: Long, val step: Int = 0, val kez: Int = 1)
object Yanlislar {
    private val adim = longArrayOf(1, 3, 7)
    private fun bugun() = LocalDate.now().toEpochDay()
    fun ekle(l: List<YanlisSoru>, s: Soru, ders: String, gun: Long = bugun()): List<YanlisSoru> { val e = l.firstOrNull { it.soru.soru == s.soru }; return (l.filter { it !== e } + (e?.copy(due = gun + 1, step = 0, kez = e.kez + 1) ?: YanlisSoru(Store.newId(), s, ders, gun + 1))).takeLast(400) }
    /** Üç aralıkta da bilinen soru defterden düşer. */
    fun cevap(l: List<YanlisSoru>, soru: String, dogru: Boolean, gun: Long = bugun()): List<YanlisSoru> { val e = l.firstOrNull { it.soru.soru == soru } ?: return l; if (!dogru) return ekle(l, e.soru, e.ders, gun); val s = e.step + 1; return if (s >= adim.size) l - e else l.map { if (it === e) it.copy(step = s, due = gun + adim[s]) else it } }
    fun bugunku(l: List<YanlisSoru>, gun: Long = bugun()) = l.filter { it.due <= gun }
    fun json(y: YanlisSoru): JSONObject = Ek.soruJson(y.soru).put("id", y.id).put("d", y.ders).put("du", y.due).put("st", y.step).put("k", y.kez)
    fun oku(o: JSONObject) = YanlisSoru(o.getString("id"), Ek.soru(o, o.optString("doc")), o.optString("d"), o.optLong("du"), o.optInt("st"), o.optInt("k", 1))
}

// ============================ Sesli not ============================
/** Kaydın yazıya dökülmüş hâli. */
data class SesNot(val id: String, val ad: String, val ozet: List<String>, val sinav: List<String>, val metin: String)
// ============================ Adım adım çözüm ============================
data class Adim(val baslik: String, val islem: String, val neden: String)
data class Cozum(val id: String, val at: Long, val soru: String, val verilen: List<String>, val istenen: String, val adimlar: List<Adim>, val sonuc: String, val uyari: String = "")
// ============================ Bana anlat ============================
data class Anlatim(val id: String, val at: Long, val konu: String, val puan: Int, val dogru: List<String>, val eksik: List<String>, val yanlis: List<Pair<String, String>>, val soru: String)

object OgrenJson {
    fun JSONArray?.yazilar(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter { it.isNotBlank() }
    fun JSONArray?.nesneler(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
    fun ses(n: SesNot) = JSONObject().put("id", n.id).put("ad", n.ad).put("o", JSONArray(n.ozet)).put("s", JSONArray(n.sinav)).put("m", n.metin)
    fun ses(o: JSONObject, id: String = o.optString("id")) = SesNot(id, o.optString("ad"), o.optJSONArray("o").yazilar(), o.optJSONArray("s").yazilar(), o.optString("m"))
    fun cozum(c: Cozum) = JSONObject().put("id", c.id).put("at", c.at).put("q", c.soru).put("v", JSONArray(c.verilen)).put("i", c.istenen).put("a", JSONArray(c.adimlar.map { JSONObject().put("b", it.baslik).put("i", it.islem).put("n", it.neden) })).put("s", c.sonuc).put("u", c.uyari)
    fun cozum(o: JSONObject, id: String = o.optString("id"), at: Long = o.optLong("at")) = Cozum(id, at, o.optString("q"), o.optJSONArray("v").yazilar(), o.optString("i"), o.optJSONArray("a").nesneler().map { Adim(it.optString("b"), it.optString("i"), it.optString("n")) }.filter { it.islem.isNotBlank() || it.neden.isNotBlank() }, o.optString("s"), o.optString("u"))
    fun anlatim(a: Anlatim) = JSONObject().put("id", a.id).put("at", a.at).put("k", a.konu).put("p", a.puan).put("d", JSONArray(a.dogru)).put("e", JSONArray(a.eksik)).put("y", JSONArray(a.yanlis.map { JSONObject().put("dedin", it.first).put("dogrusu", it.second) })).put("s", a.soru)
    fun anlatim(o: JSONObject, id: String = o.optString("id"), at: Long = o.optLong("at"), konu: String = o.optString("k")) = Anlatim(id, at, konu, o.optInt("p").coerceIn(0, 100), o.optJSONArray("d").yazilar(), o.optJSONArray("e").yazilar(), o.optJSONArray("y").nesneler().map { it.optString("dedin") to it.optString("dogrusu") }.filter { it.second.isNotBlank() }, o.optString("s"))
}

// ============================ İnternetsiz soru: boşluk doldurma ============================
object Bosluk {
    private val yaygin = setOf("olarak", "olan", "icin", "daha", "gibi", "kadar", "sonra", "once", "ancak", "ayrica", "bunlar", "sekil", "tablo", "bolum", "sayfa", "arasinda", "tarafindan", "uzerinde", "oldugu", "edilir", "yapilir", "kullanilir", "genellikle", "asagida", "yukarida", "ornek", "bircok", "birlikte", "nedenle", "durumda", "degeri", "olur", "vardir", "seklinde", "gore", "butun", "farkli", "buyuk", "kucuk")
    private fun kelimeler(t: String) = Regex("\\p{L}{5,}").findAll(t).map { it.value }.toList()
    /** Belgede birkaç kez geçen terimi cümleden çıkarır; öbür şıklar aynı belgenin yakın uzunluktaki terimleridir. */
    fun uret(sayfalar: List<Pair<String, List<String>>>, n: Int, r: Random = Random.Default): List<Soru> {
        val say = HashMap<String, Int>(); val yazim = HashMap<String, String>(); sayfalar.forEach { (_, s) -> s.forEach { t -> kelimeler(t).forEach { k -> val a = sade(k); say[a] = (say[a] ?: 0) + 1; yazim.putIfAbsent(a, k.lowercase(TRL)) } } }
        val terim = say.filter { (k, v) -> v >= 3 && k !in yaygin }.keys; if (terim.size < 8) return emptyList()
        val aday = sayfalar.flatMap { (id, s) -> s.flatMapIndexed { i, t -> t.replace(Regex("-\\s*\\n\\s*"), "").replace(Regex("\\s+"), " ").split(Regex("(?<=[.!?])\\s+(?=\\p{Lu})")).filter { it.length in 60..220 && it.last() == '.' && it.count(Char::isDigit) < 8 }.map { Triple(id, i, it) } } }.distinctBy { it.third }.shuffled(r)
        val kul = HashSet<String>(); val cik = ArrayList<Soru>()
        for ((id, i, c) in aday) { if (cik.size >= n) break
            val k = kelimeler(c).filter { sade(it) in terim && sade(it) !in kul }.maxByOrNull { sade(it).length * 2 - (say[sade(it)] ?: 0).coerceAtMost(12) } ?: continue; val a = sade(k); val dog = k.lowercase(TRL)
            val yan = terim.filter { it != a && it.take(5) != a.take(5) && kotlin.math.abs(it.length - a.length) <= 4 && it !in sade(c) }.shuffled(r).distinctBy { it.take(5) }.take(3).map { yazim.getValue(it) }; if (yan.size < 3) continue
            val sik = (yan + dog).shuffled(r); kul += a; cik += Soru(c.replaceFirst(k, "______"), sik, sik.indexOf(dog), c, i, id) }
        return cik
    }
}

/** Gemini istekleri: çözüm, ses, anlatım. */
object Ogretmen {
    private const val DIL = "Türkçe yaz. Formülleri düz yazı ve Unicode simgelerle ver (², √, Δ, ρ), LaTeX kullanma."
    suspend fun coz(resim: ByteArray?, yazi: String): Cozum {
        val o = Yapay.iste("Bir makine mühendisliği öğrencisine ${if (resim != null) "fotoğraftaki" else "aşağıdaki"} soruyu sıfırdan, işlem işlem çöz. Hiç işlem atlama: her adımda önce formül, sonra sayıların yerine konmuş hâli, sonra ara sonuç birimiyle yazılsın. Bitince sonucu başka yoldan ya da birim kontrolüyle denetle. Soru okunmuyorsa ya da veri eksikse \"u\" alanında açıkça söyle ve uydurma değer kullanma. $DIL JSON: {\"q\":sorunun metni,\"v\":[verilenler],\"i\":istenen,\"a\":[{\"b\":adımın kısa adı,\"i\":işlem satırları (alt satır için \\n),\"n\":neden böyle yapıldığı, tek cümle}],\"s\":sonuç,\"u\":uyarı ya da boş}" + if (yazi.isBlank()) "" else "\n\n${if (resim != null) "Öğrencinin notu" else "Soru"}: $yazi", listOfNotNull(resim?.let { "image/jpeg" to it }))
        return OgrenJson.cozum(o, Store.newId(), System.currentTimeMillis()).also { if (it.adimlar.isEmpty()) throw Yapay.Hata(it.uyari.ifBlank { "Soru okunamadı, daha yakından çek" }) }
    }
    suspend fun ses(id: String, f: File): SesNot { val u = Yapay.yukle(f, "audio/mp4")
        try { val o = Yapay.iste("Bu, bir üniversite dersinin ses kaydı. Söylenenleri yazıya dök, tekrarları ve dolgu sözleri at, konu değişince boş satır bırak. Anlaşılmayan yere [anlaşılmadı] yaz, uydurma. $DIL JSON: {\"ad\":konunun kısa adı,\"o\":[en çok 8 maddelik özet],\"s\":[hocanın önemli dediği ya da sınavda çıkabilir dediği yerler, yoksa boş],\"m\":tam metin}", dosya = "audio/mp4" to u.second); return OgrenJson.ses(o, id).also { if (it.metin.isBlank() && it.ozet.isEmpty()) throw Yapay.Hata("Kayıtta konuşma duyulmadı") } } finally { Yapay.dosyaSil(u.first) } }
    suspend fun anlat(konu: String, f: File, docId: String?): Anlatim { val s = docId?.let { Yapay.sayfalar(it) }.orEmpty(); val y = if (s.isEmpty()) "" else Yapay.baglam(s, Yapay.yakin(s, konu, 6), 20_000)
        val o = Yapay.iste("Öğrenci \"$konu\" konusunu kendi sözleriyle anlattı; ses kaydı ekte. Dikkatli ama yüreklendirici bir hoca gibi değerlendir. ${if (y.isBlank()) "Genel mühendislik bilgisine göre" else "Aşağıdaki ders notlarına göre"} neyi doğru söylediğini, neyi atladığını ve neyi yanlış söylediğini ayır. Söylemediği şeyi söylemiş sayma. $DIL JSON: {\"p\":0-100 puan,\"d\":[doğru anlattıkları],\"e\":[eksik kalanlar],\"y\":[{\"dedin\":yanlış söylediği,\"dogrusu\":doğrusu}],\"s\":anlayıp anlamadığını ölçen tek soru}" + if (y.isBlank()) "" else "\n\n$y", listOf("audio/mp4" to f.readBytes()))
        return OgrenJson.anlatim(o, Store.newId(), System.currentTimeMillis(), konu) }
    /** Yazıdan ya da fotoğraftan soru. */
    suspend fun sorular(yazi: String, resim: ByteArray?, n: Int, zor: String): List<Soru> { val o = Yapay.iste("${if (resim != null) "Fotoğraftaki ders notundan" else "Aşağıdaki ders notundan"} $n adet Türkçe, 4 şıklı, $zor düzeyde soru yaz. Yalnızca nottaki bilgiyi kullan, hesap sorusunda sonucu iki kez denetle. $DIL JSON: {\"sorular\":[{\"q\":soru,\"o\":[4 şık],\"c\":doğru şıkkın sırası (0-3),\"w\":tek cümle açıklama,\"p\":0}]}\n\n" + yazi.take(40_000), listOfNotNull(resim?.let { "image/jpeg" to it })); return Yapay.sorular(o, "").take(n).ifEmpty { throw Yapay.Hata("Nottan soru çıkmadı, daha uzun bir not dene") } }
}
