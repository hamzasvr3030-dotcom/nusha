package com.nusha.okuyucu.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nusha.okuyucu.App
import com.nusha.okuyucu.ui.reader.Ocr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

val TRL = Locale("tr")
/** Arama için sadeleştirme: küçük harf, Türkçe harfler düz. */
fun sade(s: String): String = s.lowercase(TRL).map { "çğıöşüâî".indexOf(it).let { i -> if (i >= 0) "cgiosuai"[i] else it } }.joinToString("")

// ============================ Formüller ============================
data class Formul(val id: String, val ders: String, val ad: String, val yazi: String, val not: String = "", val hazir: Boolean = false)

object Formuller {
    private fun f(d: String, vararg x: String) = x.toList().chunked(3).mapIndexed { i, (a, b, c) -> Formul("h-$d-$i", d, a, b, c, true) }
    /** Ders kitaplarında ortak olan temel bağıntılar. */
    val hazir: List<Formul> = f("Akışkanlar", "Reynolds sayısı", "Re = ρVD / μ", "Boruda 2300 altı laminer", "Bernoulli", "P/ρg + V²/2g + z = sabit", "Sürtünmesiz, sürekli akış", "Süreklilik", "A₁V₁ = A₂V₂", "Yoğunluk sabitken", "Darcy–Weisbach", "h = f (L/D) V²/2g", "Boruda sürekli yük kaybı", "Laminer sürtünme katsayısı", "f = 64 / Re", "Dairesel boru, tam gelişmiş", "Hidrostatik basınç", "P = ρgh", "Durgun akışkan") +
        f("Isı Transferi", "Fourier (iletim)", "q = −k dT/dx", "Bir boyutlu iletim, W/m²", "Newton (taşınım)", "Q = hA (Ty − T∞)", "Yüzeyden akışkana", "Stefan–Boltzmann", "Q = εσA (Ty⁴ − Tç⁴)", "σ = 5,67·10⁻⁸ W/m²K⁴, T kelvin", "Düz duvar direnci", "R = L / kA", "Seri dirençler toplanır", "Silindir direnci", "R = ln(r₂/r₁) / 2πkL", "Boru yalıtımı", "Nusselt sayısı", "Nu = hL / k", "k akışkanın iletkenliği", "Biot sayısı", "Bi = hLc / k", "0,1 altında yığık sistem", "Log. ort. sıcaklık farkı", "ΔTlm = (ΔT₁ − ΔT₂) / ln(ΔT₁/ΔT₂)", "Isı değiştirici") +
        f("Termodinamik", "Birinci yasa (kapalı)", "Q − W = ΔU", "Kinetik ve potansiyel ihmal", "Sürekli akış", "Q̇ − Ẇ = ṁ (h₂ − h₁)", "Tek giriş, tek çıkış", "İdeal gaz", "Pv = RT", "Hava için R = 0,287 kJ/kgK", "Carnot verimi", "η = 1 − TL / TH", "Sıcaklıklar kelvin", "Soğutma etkinliği", "COP = QL / Wnet", "Carnot: TL / (TH − TL)", "Kuruluk derecesi", "x = m buhar / m toplam", "h = hf + x·hfg") +
        f("Mukavemet", "Normal gerilme", "σ = P / A", "Eksenel yük", "Hooke yasası", "σ = E ε", "Elastik bölge", "Uzama", "δ = PL / AE", "Sabit kesit", "Burulma gerilmesi", "τ = Tρ / J", "Dolu mil: J = πd⁴/32", "Burulma açısı", "φ = TL / GJ", "Radyan", "Eğilme gerilmesi", "σ = My / I", "Dikdörtgen: I = bh³/12", "Kesme gerilmesi", "τ = VQ / It", "Kirişte") +
        f("Makine Elemanları", "von Mises (düzlem)", "σe = √(σ² + 3τ²)", "Eğilme ve burulma birlikte", "Emniyet katsayısı", "n = Sy / σe", "Statik, sünek malzeme", "Goodman", "σa/Se + σm/Sut = 1/n", "Yorulma", "Güç ve tork", "P = T ω", "ω = 2πn/60", "Çevrim oranı", "i = n₁/n₂ = z₂/z₁", "Dişli çifti", "Modül", "m = d / z", "Bölüm dairesi çapı / diş sayısı") +
        f("Mekanizma", "Gruebler", "F = 3(n − 1) − 2j₁ − j₂", "Düzlemsel serbestlik derecesi", "Grashof", "s + l ≤ p + q", "En az bir uzuv tam döner", "Hız", "v = ω r", "Dönen uzuvda nokta", "Normal ivme", "aₙ = ω² r", "Merkeze doğru", "Teğetsel ivme", "aₜ = α r", "Hıza paralel", "Coriolis ivmesi", "a꜀ = 2 ω v", "Kayan ve dönen çift") +
        f("Dinamik", "Newton'un ikinci yasası", "ΣF = m a", "Bileşenlere ayır", "İş–enerji", "T₁ + U₁₂ = T₂", "T = ½mv²", "İmpuls–momentum", "mv₁ + ∫F dt = mv₂", "Çarpışma, kısa süre", "Sabit ivme", "v² = v₀² + 2a(s − s₀)", "Yalnız ivme sabitken", "Dönme", "ΣM = I α", "Kütle merkezine göre") +
        f("Isıtma", "Isı kaybı", "Q = U A Δt", "İletimle kayıp, W", "Toplam geçiş katsayısı", "1/U = 1/αi + Σ(d/λ) + 1/αd", "Katmanlı duvar", "Su debisi", "ṁ = Q / (c Δt)", "Su: c = 4,187 kJ/kgK") +
        f("Ekonomi", "Gelecek değer", "F = P (1 + i)ⁿ", "Bileşik faiz", "Bugünkü değer", "P = F / (1 + i)ⁿ", "", "Eş ödeme", "A = P · i(1+i)ⁿ / ((1+i)ⁿ − 1)", "Taksit", "Başabaş noktası", "Q = SM / (f − d)", "Sabit masraf / (fiyat − değişken)") +
        f("Malzeme", "Bragg", "nλ = 2d sinθ", "X ışını kırınımı", "Kaldıraç kuralı", "Wα = (Cs − C₀) / (Cs − Cα)", "Faz diyagramı")
    val dersler get() = (hazir.map { it.ders } + Ek.formuller.map { it.ders }).distinct()
    fun hepsi(ders: String? = null) = (Ek.formuller + hazir.filter { it.id !in Ek.gizliFormul }).filter { ders == null || it.ders == ders }
    /** Ders adını formül listesindeki adla eşler. */
    fun dersBul(ad: String): String? = sade(ad).let { a -> dersler.firstOrNull { a.contains(sade(it)) || sade(it).contains(a) } }
}

// ============================ Deneme soruları ============================
data class Soru(val soru: String, val sik: List<String>, val dogru: Int, val neden: String, val sayfa: Int = -1, val docId: String = "")
/** Çöpteki kart, kelime ya da yanlış: kitaplık biçiminde saklanır, geri getirince birleşir. */
data class Parca(val id: String, val ad: String, val at: Long, val json: String)
data class Test(val id: String, val ad: String, val at: Long, val sorular: List<Soru>, val puan: Int = -1)

/** Kitaplıktan ayrı saklanan ekler: formüller, denemeler, tahta sayacı, çöp kutusu. */
object Ek {
    var formuller by mutableStateOf<List<Formul>>(emptyList()); private set
    var gizliFormul by mutableStateOf<Set<String>>(emptySet()); private set
    var testler by mutableStateOf<List<Test>>(emptyList()); private set
    /** belge → (silindiği an, geçmişi de silinsin mi) */
    var cop by mutableStateOf<Map<String, Pair<Long, Boolean>>>(emptyMap()); private set
    var parca by mutableStateOf<List<Parca>>(emptyList()); private set
    var yanlis by mutableStateOf<List<YanlisSoru>>(emptyList()); private set
    var sesNot by mutableStateOf<Map<String, SesNot>>(emptyMap()); private set
    var cozumler by mutableStateOf<List<Cozum>>(emptyList()); private set
    var anlatimlar by mutableStateOf<List<Anlatim>>(emptyList()); private set
    fun yanlisYaz(f: (List<YanlisSoru>) -> List<YanlisSoru>) { yanlis = f(yanlis); yaz() }
    fun yanlisSil(ids: Set<String>) { val l = yanlis.filter { it.id in ids }; if (l.isEmpty()) return; yanlis = yanlis.filter { it.id !in ids }; parcaAt(l.map { Parca(Store.newId(), "Yanlış: ${it.soru.soru.take(80)}", System.currentTimeMillis(), JSONObject().put("yanlisSoru", Yanlislar.json(it)).toString()) }) }
    fun sesYaz(id: String, n: SesNot?) { sesNot = if (n == null) sesNot - id else sesNot + (id to n); yaz() }
    fun cozumEkle(c: Cozum) { cozumler = (listOf(c) + cozumler.filter { it.id != c.id }).take(100); yaz() }
    fun cozumSil(ids: Set<String>): () -> Unit { val e = cozumler; cozumler = e.filter { it.id !in ids }; yaz(); return { cozumler = e; yaz() } }
    fun anlatimEkle(a: Anlatim) { anlatimlar = (listOf(a) + anlatimlar).take(100); yaz() }
    fun parcaAt(p: List<Parca>) { parca = p + parca; yaz() }
    fun parcaCikar(ids: Set<String>) { parca = parca.filter { it.id !in ids }; yaz() }
    val copSayi get() = cop.size + parca.size
    var tahtaGun = ""; private set
    var tahtaSayi by mutableStateOf(0); private set
    var formulGun = ""; private set
    private lateinit var dosya: File

    fun init(ctx: Context) { dosya = File(ctx.filesDir, "ek.json"); runCatching { if (dosya.exists()) oku(JSONObject(dosya.readText())) } }
    fun json(): JSONObject = JSONObject().put("formul", JSONArray(formuller.map { JSONObject().put("id", it.id).put("d", it.ders).put("a", it.ad).put("y", it.yazi).put("n", it.not) })).put("gizli", JSONArray(gizliFormul.toList()))
        .put("test", JSONArray(testler.map { t -> JSONObject().put("id", t.id).put("ad", t.ad).put("at", t.at).put("p", t.puan).put("s", JSONArray(t.sorular.map(::soruJson))) }))
        .put("cop", JSONObject().apply { cop.forEach { (k, v) -> put(k, JSONArray().put(v.first).put(v.second)) } }).put("parca", JSONArray(parca.map { JSONObject().put("id", it.id).put("ad", it.ad).put("at", it.at).put("j", it.json) })).put("yanlis", JSONArray(yanlis.map(Yanlislar::json))).put("ses", JSONArray(sesNot.values.map(OgrenJson::ses))).put("cozum", JSONArray(cozumler.map(OgrenJson::cozum))).put("anlat", JSONArray(anlatimlar.map(OgrenJson::anlatim))).put("tg", tahtaGun).put("ts", tahtaSayi).put("fg", formulGun)
    fun soruJson(s: Soru) = JSONObject().put("q", s.soru).put("o", JSONArray(s.sik)).put("c", s.dogru).put("w", s.neden).put("p", s.sayfa).put("doc", s.docId)
    private fun JSONArray?.n() = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
    fun oku(o: JSONObject) {
        formuller = o.optJSONArray("formul").n().map { Formul(it.getString("id"), it.optString("d"), it.optString("a"), it.optString("y"), it.optString("n")) }
        gizliFormul = o.optJSONArray("gizli")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet()
        testler = o.optJSONArray("test").n().map { t -> Test(t.getString("id"), t.optString("ad"), t.optLong("at"), t.optJSONArray("s").n().map { s -> soru(s, s.optString("doc")) }, t.optInt("p", -1)) }
        cop = o.optJSONObject("cop")?.let { c -> c.keys().asSequence().associateWith { k -> c.getJSONArray(k).let { it.getLong(0) to it.optBoolean(1) } } } ?: emptyMap()
        parca = o.optJSONArray("parca").n().map { Parca(it.getString("id"), it.optString("ad"), it.optLong("at"), it.optString("j")) }.filter { it.at > System.currentTimeMillis() - 30L * 86_400_000 }
        yanlis = o.optJSONArray("yanlis").n().map(Yanlislar::oku); sesNot = o.optJSONArray("ses").n().map { OgrenJson.ses(it) }.associateBy { it.id }; cozumler = o.optJSONArray("cozum").n().map { OgrenJson.cozum(it) }; anlatimlar = o.optJSONArray("anlat").n().map { OgrenJson.anlatim(it) }
        tahtaGun = o.optString("tg"); tahtaSayi = if (tahtaGun == LocalDate.now().toString()) o.optInt("ts") else 0; formulGun = o.optString("fg")
    }
    fun soru(s: JSONObject, doc: String): Soru { val a = s.optJSONArray("o") ?: JSONArray(); return Soru(s.optString("q"), (0 until a.length()).map { a.optString(it) }, s.optInt("c"), s.optString("w"), s.optInt("p", -1), doc) }
    private fun yaz() { if (::dosya.isInitialized) runCatching { val t = File(dosya.parentFile, "ek.tmp"); t.writeText(json().toString()); if (!t.renameTo(dosya)) { dosya.delete(); t.renameTo(dosya) } } }
    fun birlestir(o: JSONObject) { val f = formuller; val g = gizliFormul; val t = testler; val c = cop; val pr = parca; val tg = tahtaGun; val ts = tahtaSayi; val fg = formulGun; val yy = yanlis; val sn = sesNot; val cz = cozumler; val an = anlatimlar; oku(o); yanlis = (yy + yanlis).distinctBy { it.soru.soru }; sesNot = sesNot + sn; cozumler = (cz + cozumler).distinctBy { it.id }; anlatimlar = (an + anlatimlar).distinctBy { it.id }; formuller = (f + formuller).distinctBy { it.id }; gizliFormul = g; testler = (t + testler).distinctBy { it.id }.take(20); cop = c; parca = (pr + parca).distinctBy { it.id }; tahtaGun = tg; tahtaSayi = ts; formulGun = fg; yaz() }
    fun formulEkle(f: Formul) { formuller = listOf(f) + formuller.filter { it.id != f.id }; yaz() }
    fun formulSil(ids: Set<String>): () -> Unit { val e = formuller; val g = gizliFormul; formuller = e.filter { it.id !in ids }; gizliFormul = g + ids.filter { it.startsWith("h-") }; yaz(); return { formuller = e; gizliFormul = g; yaz() } }
    fun testEkle(t: Test) { testler = (listOf(t) + testler.filter { it.id != t.id }).take(20); yaz() }
    fun copeAt(id: String, gecmis: Boolean) { cop = cop + (id to (System.currentTimeMillis() to gecmis)); yaz() }
    fun coptenCikar(id: String) { cop = cop - id; yaz() }
    fun tahtaCekildi() { val g = LocalDate.now().toString(); tahtaSayi = if (tahtaGun == g) tahtaSayi + 1 else 1; tahtaGun = g; yaz() }
    fun formulSoruldu() { formulGun = LocalDate.now().toString(); yaz() }
}

// ============================ Okul (Rota ile aynı kaynak) ============================
data class Sinav(val ders: String, val kisa: String, val at: LocalDateTime, val salon: String, val tur: String, val folderId: String?) { fun gun(b: LocalDate = LocalDate.now()) = ChronoUnit.DAYS.between(b, at.toLocalDate()) }
object Okul {
    private const val ADRES = "https://raw.githubusercontent.com/hamzasvr3030-dotcom/rota/main/veri/okul.json"
    private var veri by mutableStateOf<JSONObject?>(null)
    private lateinit var dosya: File
    fun init(ctx: Context) { dosya = File(ctx.filesDir, "okul.json"); runCatching { if (dosya.exists()) veri = JSONObject(dosya.readText()) } }
    fun yukle(j: String) { veri = JSONObject(j) }
    suspend fun yenile() = withContext(Dispatchers.IO) { runCatching { if (dosya.exists() && System.currentTimeMillis() - dosya.lastModified() < 6 * 3600_000L) return@runCatching
        val c = URL(ADRES).openConnection() as HttpURLConnection; c.connectTimeout = 10_000; c.readTimeout = 10_000
        val t = try { if (c.responseCode != 200) return@runCatching; c.inputStream.bufferedReader().readText() } finally { c.disconnect() }
        val o = JSONObject(t); dosya.writeText(t); withContext(Dispatchers.Main) { veri = o } } }
    private fun l(k: String): List<JSONObject> = veri?.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()
    fun kisa(ad: String) = l("dersler").firstOrNull { it.optString("ad") == ad }?.optString("kisa") ?: ad
    fun klasor(s: LibraryState, ad: String): String? { val a = sade(ad); val k = sade(kisa(ad)); return s.folders.firstOrNull { f -> sade(f.name).let { it.contains(a) || a.contains(it) || it.contains(k) } }?.id }
    /** Yaklaşan sınavlar: okul takvimi ve elle eklenenler. */
    fun sinavlar(s: LibraryState, simdi: LocalDateTime = LocalDateTime.now()): List<Sinav> {
        val o = l("sinavlar").flatMap { x -> val d = x.optString("ders"); listOf(Triple("final", "salon", "Final"), Triple("but", "butSalon", "Bütünleme")).mapNotNull { (a, b, t) -> runCatching { LocalDateTime.parse(x.getString(a)) }.getOrNull()?.let { Sinav(d, kisa(d), it, x.optString(b), t, klasor(s, d)) } } }
        val e = s.exams.map { x -> Sinav(x.title.ifBlank { Study.folderName(s, x.folderId) }, x.title.ifBlank { Study.folderName(s, x.folderId) }, LocalDate.ofEpochDay(x.day).atTime(9, 0), "", x.kind, x.folderId) }
        return (o.filter { it.tur == "Final" || o.none { f -> f.tur == "Final" && f.ders == it.ders && f.at > simdi } } + e.filter { x -> o.none { it.folderId == x.folderId && x.folderId != null && it.at.toLocalDate() == x.at.toLocalDate() } }).filter { it.at > simdi }.sortedBy { it.at }
    }
    /** Şu anki ya da son üç saatte biten ders: tahta fotoğrafı oraya gider. */
    fun suAnkiDers(simdi: LocalDateTime = LocalDateTime.now()): Pair<String, String>? { val d = simdi.hour * 60 + simdi.minute
        return l("program").filter { it.optInt("gun") == simdi.dayOfWeek.value && d >= it.optInt("bas") - 10 && d <= it.optInt("bit") + 180 }.maxByOrNull { it.optInt("bas") }?.let { it.optString("ders") to "%02d:%02d".format(it.optInt("bas") / 60, it.optInt("bas") % 60) } }
    val dersler get() = l("dersler").map { it.optString("ad") }
}

// ============================ Yapay zekâ (Gemini) ============================
object Yapay {
    private const val MODEL = "gemini-flash-latest"
    private const val TAKMA = "nusha_yapay"
    var anahtarVar by mutableStateOf(false); private set
    private lateinit var sp: android.content.SharedPreferences
    fun init(ctx: Context) { sp = ctx.getSharedPreferences("yapay", Context.MODE_PRIVATE); anahtarVar = sp.contains("k") }
    val acik get() = anahtarVar && App.settings.value.yapay

    private fun gizli(): SecretKey { val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }; (ks.getKey(TAKMA, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(KeyGenParameterSpec.Builder(TAKMA, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()) }.generateKey() }
    /** Anahtar telefonun güvenli deposuyla şifrelenir; yedeğe ve Köprü'ye girmez. */
    fun anahtarYaz(k: String?) { if (k.isNullOrBlank()) sp.edit().remove("k").apply() else { val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, gizli()); sp.edit().putString("k", Base64.encodeToString(c.iv + c.doFinal(k.trim().toByteArray()), Base64.NO_WRAP)).apply() }; anahtarVar = sp.contains("k") }
    private fun anahtar(): String? = runCatching { val b = Base64.decode(sp.getString("k", null) ?: return null, Base64.NO_WRAP); val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE, gizli(), GCMParameterSpec(128, b, 0, 12)); String(c.doFinal(b, 12, b.size - 12)) }.getOrNull()

    class Hata(m: String) : Exception(m)
    private suspend fun iste(istem: String, resim: ByteArray?): JSONObject = iste(istem, listOfNotNull(resim?.let { "image/jpeg" to it }))
    /** ekler: (tür, içerik) olarak doğrudan; dosya: (tür, adres) olarak önceden yüklenmiş. */
    suspend fun iste(istem: String, ekler: List<Pair<String, ByteArray>> = emptyList(), dosya: Pair<String, String>? = null): JSONObject = withContext(Dispatchers.IO) {
        val k = anahtar() ?: throw Hata("Gemini anahtarı yok. Ayarlar'dan ekle.")
        val parts = JSONArray(); ekler.forEach { (t, b) -> parts.put(JSONObject().put("inline_data", JSONObject().put("mime_type", t).put("data", Base64.encodeToString(b, Base64.NO_WRAP)))) }; dosya?.let { (t, u) -> parts.put(JSONObject().put("file_data", JSONObject().put("mime_type", t).put("file_uri", u))) }; parts.put(JSONObject().put("text", istem))
        val g = JSONObject().put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts))).put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent").openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"; c.connectTimeout = 15_000; c.readTimeout = if (dosya != null) 420_000 else 120_000; c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("x-goog-api-key", k)
            c.outputStream.use { it.write(g.toString().toByteArray()) }
            when (val s = c.responseCode) { 200 -> {}; 400, 401, 403 -> throw Hata("Gemini anahtarı kabul edilmedi"); 429 -> throw Hata("Gemini kotası doldu, biraz sonra dene"); else -> throw Hata("Gemini yanıt vermedi ($s)") }
            coz(c.inputStream.bufferedReader().readText())
        } catch (e: java.io.IOException) { throw Hata("İnternete bağlanılamadı") } finally { c.disconnect() }
    }
    /** Uzun ses kaydı isteğe sığmaz: önce Google'ın geçici deposuna yüklenir. (ad, adres) döner. */
    suspend fun yukle(f: File, tur: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val k = anahtar() ?: throw Hata("Gemini anahtarı yok. Ayarlar'dan ekle.")
        fun ac(u: String, y: String) = (URL(u).openConnection() as HttpURLConnection).apply { requestMethod = y; connectTimeout = 15_000; readTimeout = 180_000; setRequestProperty("x-goog-api-key", k) }
        try {
            val a = ac("https://generativelanguage.googleapis.com/upload/v1beta/files", "POST").apply { doOutput = true; setRequestProperty("X-Goog-Upload-Protocol", "resumable"); setRequestProperty("X-Goog-Upload-Command", "start"); setRequestProperty("X-Goog-Upload-Header-Content-Length", "${f.length()}"); setRequestProperty("X-Goog-Upload-Header-Content-Type", tur); setRequestProperty("Content-Type", "application/json") }
            a.outputStream.use { it.write("{\"file\":{\"display_name\":\"ders\"}}".toByteArray()) }
            if (a.responseCode in listOf(400, 401, 403)) throw Hata("Gemini anahtarı kabul edilmedi"); val u = a.getHeaderField("X-Goog-Upload-URL") ?: throw Hata("Kayıt yüklenemedi (${a.responseCode})"); a.disconnect()
            val b = ac(u, "POST").apply { doOutput = true; setFixedLengthStreamingMode(f.length()); setRequestProperty("X-Goog-Upload-Offset", "0"); setRequestProperty("X-Goog-Upload-Command", "upload, finalize") }
            b.outputStream.use { o -> f.inputStream().use { it.copyTo(o) } }; if (b.responseCode != 200) throw Hata("Kayıt yüklenemedi (${b.responseCode})")
            var o = JSONObject(b.inputStream.bufferedReader().readText()).getJSONObject("file"); b.disconnect(); val ad = o.getString("name"); var n = 0
            while (o.optString("state") == "PROCESSING" && n++ < 60) { kotlinx.coroutines.delay(3000); val c = ac("https://generativelanguage.googleapis.com/v1beta/$ad", "GET"); o = JSONObject(c.inputStream.bufferedReader().readText()); c.disconnect() }
            if (o.optString("state") != "ACTIVE") throw Hata("Kayıt işlenemedi"); ad to o.getString("uri")
        } catch (e: java.io.IOException) { throw Hata("İnternete bağlanılamadı") }
    }
    suspend fun dosyaSil(ad: String) { withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) { runCatching { val c = URL("https://generativelanguage.googleapis.com/v1beta/$ad").openConnection() as HttpURLConnection; c.requestMethod = "DELETE"; c.setRequestProperty("x-goog-api-key", anahtar()); c.connectTimeout = 10_000; c.readTimeout = 10_000; c.responseCode; c.disconnect() } } }

    /** Yanıtın içindeki JSON'u ayıklar; düşünme parçaları atlanır. */
    fun coz(yanit: String): JSONObject {
        val p = JSONObject(yanit).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: throw Hata("Gemini boş yanıt verdi")
        val t = (0 until p.length()).map { p.getJSONObject(it) }.filter { !it.optBoolean("thought") }.joinToString("") { it.optString("text") }
        val a = t.indexOf('{'); val b = t.lastIndexOf('}'); if (a < 0 || b <= a) throw Hata("Yanıt okunamadı"); return runCatching { JSONObject(t.substring(a, b + 1)) }.getOrElse { throw Hata("Yanıt okunamadı") }
    }

    data class Cevap(val metin: String, val formul: String = "", val sayfa: Int = -1, val yapay: Boolean = true)
    suspend fun sayfalar(id: String): List<String> = withContext(Dispatchers.IO) { FullText.sayfalar(id).mapIndexed { i, t -> t.ifBlank { Ocr.pageText(id, i) } } }

    /** Soruya en yakın sayfalar: kelime örtüşmesi, seyrek kelime daha değerli. */
    fun yakin(s: List<String>, soru: String, n: Int): List<Int> {
        val k = sade(soru).split(Regex("[^a-z0-9]+")).filter { it.length > 2 }.map { it.take(6) }.distinct(); if (k.isEmpty()) return emptyList(); val sd = s.map(::sade); val ag = k.associateWith { w -> val c = sd.count { w in it }; if (c == 0) 0.0 else Math.log(1.0 + s.size.toDouble() / c) }
        return sd.mapIndexed { i, t -> i to k.sumOf { w -> if (w in t) ag.getValue(w) * (1 + minOf(4, t.split(w).size - 2) * .15) else 0.0 } }.filter { it.second > 0 }.sortedByDescending { it.second }.take(n).map { it.first }
    }
    fun baglam(s: List<String>, p: List<Int>, sinir: Int): String = buildString { p.sorted().forEach { i -> if (length < sinir) append("[Sayfa ${i + 1}]\n${s[i].take(sinir / 3)}\n\n") } }

    suspend fun sor(id: String, soru: String): Cevap {
        val s = sayfalar(id); if (s.all { it.isBlank() }) throw Hata("Bu belge taranmış, yazısı yok. Okuyucuda önce metin tanımayı çalıştır.")
        val y = yakin(s, soru, 6)
        if (!acik) { val i = y.firstOrNull() ?: throw Hata("Belgede bununla ilgili bir yer bulamadım"); return Cevap(parca(s[i], soru), "", i, false) }
        val o = iste("Bir makine mühendisliği öğrencisine yardım ediyorsun. Yalnızca aşağıdaki belge sayfalarına dayanarak Türkçe, kısa ve sade yanıtla. Belgede yoksa bunu açıkça söyle. JSON döndür: {\"cevap\": string, \"formul\": string (yoksa boş, düz yazı), \"sayfa\": yanıtın geçtiği sayfa numarası ya da 0}\n\nSoru: $soru\n\n" + baglam(s, y.ifEmpty { (0 until minOf(5, s.size)).toList() }, 24_000))
        return Cevap(o.optString("cevap"), o.optString("formul"), o.optInt("sayfa") - 1)
    }
    fun parca(t: String, soru: String): String { val c = t.replace(Regex("\\s+"), " ").split(Regex("(?<=[.!?])\\s")); val k = sade(soru).split(Regex("[^a-z0-9]+")).filter { it.length > 2 }.map { it.take(6) }; val i = c.indices.maxByOrNull { j -> val x = sade(c[j]); k.count { it in x } } ?: 0; return c.subList(i, minOf(c.size, i + 2)).joinToString(" ").take(320) }
    suspend fun ozet(id: String): Cevap { val s = sayfalar(id); val n = App.store.state.value.state(id).page; val p = (n - 4..n + 4).filter { it in s.indices }; val o = iste("Aşağıdaki sayfaları Türkçe, en çok 6 kısa cümleyle özetle. JSON: {\"cevap\": string, \"formul\": en önemli formül ya da boş}\n\n" + baglam(s, p, 24_000)); return Cevap(o.optString("cevap"), o.optString("formul"), n) }

    /** Belgelerden çoktan seçmeli deneme üretir; bozuk soru elenir. */
    suspend fun test(docs: List<DocEntry>, n: Int, zor: String = "üniversite"): List<Soru> {
        val d = docs.map { it to sayfalar(it.id) }.filter { (_, s) -> s.any { it.length > 200 } }; if (d.isEmpty()) throw Hata("Bu derste yazısı okunabilen belge yok")
        return d.shuffled().take(3).flatMap { (doc, s) -> val dolu = s.indices.filter { s[it].length > 200 }; val sec = dolu.shuffled().take(10); val adet = (n + minOf(3, d.size) - 1) / minOf(3, d.size)
            val o = iste("Aşağıdaki ders sayfalarından $adet adet Türkçe, 4 şıklı, $zor düzeyinde soru yaz. Yalnızca sayfalardaki bilgiyi kullan, hesap sorusunda sonucu iki kez denetle. JSON: {\"sorular\":[{\"q\":soru,\"o\":[4 şık],\"c\":doğru şıkkın sırası (0-3),\"w\":tek cümle açıklama,\"p\":sayfa numarası}]}\n\n" + baglam(s, sec, 30_000))
            sorular(o, doc.id) }.shuffled().take(n).ifEmpty { throw Hata("Soru üretilemedi, bir daha dene") }
    }
    fun sorular(o: JSONObject, doc: String): List<Soru> { val a = o.optJSONArray("sorular") ?: return emptyList(); return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { Ek.soru(it, doc) }.map { it.copy(sayfa = it.sayfa - 1) }.filter { it.soru.isNotBlank() && it.sik.size == 4 && it.dogru in 0..3 && it.sik.none(String::isBlank) } }
    suspend fun formulOku(jpg: ByteArray): List<Pair<String, String>> { val o = iste("Bu ders tahtasındaki formülleri oku. JSON: {\"f\":[{\"a\":formülün Türkçe adı,\"y\":formül, düz yazı ve Unicode simgelerle}]}. Emin olmadığını yazma.", jpg); val a = o.optJSONArray("f") ?: return emptyList(); return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { it.optString("a") to it.optString("y") }.filter { it.second.isNotBlank() } }
}
