package com.nusha.okuyucu.ui.yeni

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.*
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.Screen
import com.nusha.okuyucu.ui.common.*
import com.nusha.okuyucu.ui.library.*
import com.nusha.okuyucu.ui.study.*
import com.nusha.okuyucu.ui.studio.*
import com.nusha.okuyucu.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.nusha.okuyucu.ui.reader.AudioNotes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private fun an(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime().let { "${it.dayOfMonth} ${Study.months[it.monthValue - 1]}, ${saat(it)}" }
private fun hataYazi(t: Throwable) = (t as? Yapay.Hata)?.message ?: "Bir şey ters gitti, yine dene"

/** (kamera, galeri): fotoğrafı küçültüp JPEG olarak verir. */
@Composable
private fun rememberFoto(geldi: (Bitmap, ByteArray) -> Unit): Pair<() -> Unit, () -> Unit> {
    val ctx = LocalContext.current; val kapsam = rememberCoroutineScope(); val son by rememberUpdatedState(geldi); val f = remember { File(ctx.cacheDir, "soru-cekim.jpg") }
    fun isle() { kapsam.launch { val r = withContext(Dispatchers.IO) { runCatching { val b = TahtaIs.oku(f, 1800); val o = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 85, o); b to o.toByteArray() }.getOrNull() }; if (r == null) App.toast("Fotoğraf okunamadı") else son(r.first, r.second) } }
    val cek = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { if (it) isle() }
    fun ac() { runCatching { f.delete(); cek.launch(FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)) }.onFailure { App.toast("Kamera açılamadı, galeriden seçebilirsin") } }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) ac() else App.toast("Kamera izni verilmedi") }
    val gal = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) kapsam.launch { val ok = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(u)!!.use { i -> f.outputStream().use { i.copyTo(it) } } }.isSuccess }; if (ok) isle() else App.toast("Fotoğraf açılamadı") } }
    return Pair({ if (ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) == 0) ac() else izin.launch(android.Manifest.permission.CAMERA) }, { gal.launch("image/*") })
}
@Composable private fun Kapat(nav: Nav) = IkonDugme(Icons.Rounded.Close, "Kapat") { nav.pop() }
@Composable private fun Bekle(t: String) { val n = dongu(900, true); Kagit(ic = 22) { Yazi(t, 17, Mv.murekkep, true); Spacer(Modifier.height(10.dp)); Cizim(160f, 14f, Modifier.width(160.dp)) { drawRect(Mv.cizgi, size = Size(160f, 8f)); drawRect(Mv.sari, Offset(n.value * 110, 0f), Size(50f, 8f)) } } }
@Composable private fun AnahtarGerek(nav: Nav, ne: String) = Kagit(ic = 22) { Baslik("Önce Gemini anahtarı", boy = 25, renk = Mv.murekkep); Yazi("$ne yapay zekâ gerekiyor. aistudio.google.com adresinden ücretsiz anahtar alıp Ayarlar'a yapıştır.", 17, Mv.murekkep); Spacer(Modifier.height(12.dp)); Cerceveli("Anahtar ekle") { nav.push(Screen.Settings) } }
@Composable private fun KagitAlan(v: String, d: (String) -> Unit, ipucu: String, az: Int = 56) = Box(Modifier.fillMaxWidth().heightIn(min = az.dp).clip(RoundedCornerShape(12.dp)).background(Mv.buzAcik).padding(16.dp, 14.dp)) { if (v.isEmpty()) Yazi(ipucu, 17, Mv.soluk); BasicTextField(v, d, Modifier.fillMaxWidth().semantics { contentDescription = ipucu }, textStyle = TextStyle(Mv.murekkep, 17.sp, fontFamily = Plex), cursorBrush = SolidColor(Mv.zemin)) }
@Composable private fun Madde(t: String, renk: Color = Mv.sari) = Row(Modifier.padding(vertical = 4.dp)) { Box(Modifier.padding(top = 9.dp).size(8.dp).background(renk)); Spacer(Modifier.width(12.dp)); Yazi(t, 17, Mv.murekkep) }

// ============================ Adım adım çözüm ============================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CozumEkrani(nav: Nav) {
    val kapsam = rememberCoroutineScope(); var foto by remember { mutableStateOf<Pair<Bitmap, ByteArray>?>(null) }; var yazi by rememberSaveable { mutableStateOf("") }; var is_ by remember { mutableStateOf(false) }; var hata by remember { mutableStateOf("") }; val sec = remember { mutableStateListOf<String>() }; var geri by remember { mutableStateOf<(() -> Unit)?>(null) }
    val (kamera, galeri) = rememberFoto { b, j -> foto = b to j; hata = "" }; BackHandler(sec.isNotEmpty()) { sec.clear() }
    LaunchedEffect(geri) { if (geri != null) { delay(6000); geri = null } }
    fun coz() { is_ = true; hata = ""; kapsam.launch { runCatching { Ogretmen.coz(foto?.second, yazi.trim()) }.onSuccess { Ek.cozumEkle(it); foto = null; yazi = ""; nav.push(Screen.CozumGor(it.id)) }.onFailure { hata = hataYazi(it) }; is_ = false } }
    Sayfa(if (sec.isEmpty()) "Soru çöz" else "${sec.size} seçili", if (sec.isEmpty()) "Fotoğrafını çek, işlem işlem çözülsün" else null, 40, cubuk = false, sag = { if (sec.isEmpty()) Kapat(nav) else { IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { sec.clear(); sec.addAll(Ek.cozumler.map { it.id }) }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Delete, "Sil", Mv.sari, Mv.zemin) { geri = Ek.cozumSil(sec.toSet()); sec.clear() } } }) {
        if (!Yapay.acik) AnahtarGerek(nav, "Soru çözmek için") else if (is_) Bekle("Soru okunuyor ve çözülüyor") else Kagit(Modifier.gir(), ic = 20) {
            val f = foto; if (f != null) Box { Image(f.first.asImageBitmap(), "Çekilen soru", Modifier.fillMaxWidth().heightIn(max = 300.dp).background(Mv.buzAcik), contentScale = androidx.compose.ui.layout.ContentScale.Fit); Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { IkonDugme(Icons.Rounded.Close, "Fotoğrafı kaldır") { foto = null } } }
            else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Fotoğraf çek", Modifier.weight(1f), boy = 64, tikla = kamera); Dugme("Galeriden", Modifier.weight(1f), Mv.cizgi, Mv.murekkep, 64, tikla = galeri) }
            Spacer(Modifier.height(12.dp)); KagitAlan(yazi, { yazi = it }, if (f == null) "Ya da soruyu buraya yaz" else "Hangi soru? Örnek: 3. soru", if (f == null) 110 else 56)
            Spacer(Modifier.height(12.dp)); Dugme("Çöz", Modifier.fillMaxWidth(), acik = f != null || yazi.trim().length > 10) { coz() } }
        if (hata.isNotEmpty()) Yazi(hata, 17, Mv.seftali, true, Modifier.padding(top = 12.dp))
        if (geri != null) Row(Modifier.fillMaxWidth().padding(top = 12.dp).background(Mv.nav).padding(16.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) { Yazi("Silindi", modifier = Modifier.weight(1f)); Rozet("Geri al") { geri?.invoke(); geri = null } }
        if (Ek.cozumler.isNotEmpty()) { Spacer(Modifier.height(24.dp)); Baslik("Çözülenler", boy = 26); Spacer(Modifier.height(10.dp)); Ek.cozumler.forEach { c -> val s = c.id in sec
            Column(Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (s) Mv.vurguZemin else Mv.nav).combinedClickable(onLongClick = { if (s) sec.remove(c.id) else sec.add(c.id) }) { if (sec.isEmpty()) nav.push(Screen.CozumGor(c.id)) else if (s) sec.remove(c.id) else sec.add(c.id) }.semantics { selected = s }.padding(18.dp, 14.dp)) { Yazi(c.soru, 17, Mv.murekkep, true, satir = 2); Yazi("${c.adimlar.size} adım, ${an(c.at)}", 15, Mv.soluk) } } }
    }
}

@Composable
fun CozumGorEkrani(nav: Nav, id: String) {
    val c = Ek.cozumler.firstOrNull { it.id == id } ?: run { LaunchedEffect(Unit) { nav.pop() }; return }; var acik by rememberSaveable { mutableIntStateOf(1) }; val n = c.adimlar.size; val titre = rememberHaptic(); var kart by remember { mutableStateOf(false) }
    Sayfa("Çözüm", "$n adım", 40, cubuk = false, sag = { Kapat(nav) }) {
        Kagit(Modifier.gir(), ic = 20) { Yazi("Soru", 15, Mv.soluk, true); Yazi(c.soru, 18, Mv.murekkep, true); if (c.verilen.isNotEmpty()) { Spacer(Modifier.height(12.dp)); Yazi("Verilenler", 15, Mv.soluk, true); c.verilen.forEach { Madde(it) } }; if (c.istenen.isNotBlank()) { Spacer(Modifier.height(10.dp)); Yazi("İstenen", 15, Mv.soluk, true); Fosforlu(c.istenen, 18, true) } }
        if (c.uyari.isNotBlank()) { Spacer(Modifier.height(12.dp)); Kagit(renk = Mv.seftali, ic = 16) { Yazi(c.uyari, 16, Mv.murekkep, true) } }
        c.adimlar.take(acik).forEachIndexed { i, a -> Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(IntrinsicSize.Min).gir(0, i)) {
            Column(Modifier.width(44.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(36.dp).background(Mv.sari), contentAlignment = Alignment.Center) { Yazi("${i + 1}", 18, Mv.murekkep, true) }; if (i < acik - 1) Box(Modifier.width(3.dp).weight(1f).background(Mv.buz)) }
            Column(Modifier.weight(1f).background(Mv.nav).padding(18.dp, 14.dp)) { Yazi(a.baslik, 16, Mv.soluk, true); a.islem.replace("\\n", "\n").lines().filter { it.isNotBlank() }.forEach { Baslik(it.trim(), Modifier.padding(top = 4.dp), if (it.length > 26) 19 else 23, Mv.murekkep) }; if (a.neden.isNotBlank()) Yazi(a.neden, 16, Mv.murekkep, modifier = Modifier.padding(top = 8.dp)) } } }
        Spacer(Modifier.height(16.dp))
        if (acik < n) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Sonraki adım", Modifier.weight(1.4f)) { titre(); acik++ }; Dugme("Hepsini aç", Modifier.weight(1f), Mv.nav, Mv.murekkep) { acik = n } }
        else { Kagit(Modifier.gir(0, "s"), renk = Mv.vurguZemin, ic = 20) { Yazi("Sonuç", 15, Mv.murekkep, true); Baslik(c.sonuc, boy = if (c.sonuc.length > 24) 23 else 32, renk = Mv.murekkep) }; Spacer(Modifier.height(12.dp)); Dugme("Karta çevir", Modifier.fillMaxWidth(), Mv.nav, Mv.murekkep, 52) { kart = true }
            Yazi("Yapay zekâ yanılabilir. Sonucu kitabınla ya da notunla karşılaştır.", 15, Mv.buzYazi, modifier = Modifier.padding(top = 12.dp)) }
    }
    if (kart) KartDialog(c.soru, c.adimlar.joinToString("\n") { it.islem.replace("\\n", "\n") } + "\n= " + c.sonuc, { kart = false }) { a, b -> App.store.update { it.copy(cards = it.cards + FlashCard(Store.newId(), "", 0, FloatArray(0), a, System.currentTimeMillis(), back = b)) }; kart = false; App.toast("Kart eklendi") }
}

// ============================ Ses kaydı ============================
/** Mikrofon izni varsa hemen, yoksa izinden sonra çalışır. */
@Composable
private fun rememberMikrofon(yap: () -> Unit): () -> Unit { val ctx = LocalContext.current; val son by rememberUpdatedState(yap); val l = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) son() else App.toast("Mikrofon izni verilmedi") }; return { if (ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == 0) son() else l.launch(android.Manifest.permission.RECORD_AUDIO) } }
@Composable private fun Dalga(acik: Boolean, modifier: Modifier = Modifier) { val t = dongu(1400); Cizim(300f, 70f, modifier.fillMaxWidth()) { for (i in 0 until 30) { val h = if (acik) 8f + 26f * kotlin.math.abs(kotlin.math.sin(i * .7f + t.value * 6.2832f)) * (.5f + .5f * kotlin.math.abs(kotlin.math.sin(i * 1.9f))) else 4f; drawLine(if (acik) Mv.kiremit else Mv.buz, Offset(5f + i * 10, 35 - h), Offset(5f + i * 10, 35 + h), 5f, StrokeCap.Round) } } }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SesEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val ctx = LocalContext.current; val sec = remember { mutableStateListOf<String>() }; var sil by remember { mutableStateOf(false) }; val kayitta = AudioNotes.recId != null; var t by remember { mutableLongStateOf(0L) }
    val ders = remember { Okul.suAnkiDers()?.first }; val basla = rememberMikrofon { if (!AudioNotes.start(ctx, "", ders?.let { Okul.kisa(it) } ?: "Ses notu")) App.toast("Kayıt başlatılamadı") }
    LaunchedEffect(kayitta) { while (kayitta) { t = System.currentTimeMillis() - AudioNotes.startedAt; delay(500) } }; BackHandler(sec.isNotEmpty()) { sec.clear() }
    val l = lib.recordings.sortedByDescending { it.startedAt }
    Sayfa(if (sec.isEmpty()) "Ses kaydı" else "${sec.size} seçili", if (sec.isEmpty()) "Dersi kaydet, yazıya çevrilsin" else null, 40, cubuk = false, sag = { if (sec.isEmpty()) Kapat(nav) else { IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { sec.clear(); sec.addAll(l.map { it.id }) }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Delete, "Sil", Mv.sari, Mv.zemin) { sil = true } } }) {
        Kagit(Modifier.gir(), ic = 22) { Yazi(if (kayitta) "Kaydediliyor" else ders ?: "Yeni kayıt", 17, if (kayitta) Mv.kiremit else Mv.murekkep, true); Baslik(AudioNotes.fmt(if (kayitta) t else 0), boy = 64, renk = Mv.murekkep); Dalga(kayitta); Spacer(Modifier.height(12.dp))
            Dugme(if (kayitta) "Bitir ve kaydet" else "Kaydı başlat", Modifier.fillMaxWidth(), if (kayitta) Mv.kiremit else Mv.sari, if (kayitta) Mv.zemin else Mv.zemin, 60) { if (kayitta) AudioNotes.stop(ctx) else basla() }
            Yazi("Ekran kapansa da kayıt sürer. Hocadan izin almayı unutma.", 15, Mv.soluk, modifier = Modifier.padding(top = 10.dp)) }
        if (l.isNotEmpty()) { Spacer(Modifier.height(24.dp)); Baslik("Kayıtlar", boy = 26); Spacer(Modifier.height(10.dp)) }
        l.forEach { r -> val n = Ek.sesNot[r.id]; val s = r.id in sec
            Row(Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (s) Mv.vurguZemin else Mv.nav).combinedClickable(onLongClick = { if (s) sec.remove(r.id) else sec.add(r.id) }) { if (sec.isEmpty()) nav.push(Screen.SesNotu(r.id)) else if (s) sec.remove(r.id) else sec.add(r.id) }.semantics { selected = s }.padding(18.dp, 14.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Yazi(n?.ad?.ifBlank { null } ?: r.title, 18, Mv.murekkep, true, satir = 2); Yazi("${AudioNotes.fmt(r.durationMs)}, ${an(r.startedAt)}", 15, Mv.soluk) }; if (n != null) Rozet("Yazıldı", Mv.nane) } }
    }
    if (sil) ConfirmDialog("${sec.size} kayıt silinsin mi?", "Ses dosyaları ve yazıya dökülmüş hâlleri kalıcı olarak silinir.", "Sil", true, onDismiss = { sil = false }) { sec.toList().forEach { AudioNotes.delete(ctx, it) }; sec.clear(); sil = false }
}

/** Uygulama geneli işler: ekrandan çıkınca yarıda kalmaz. */
object SesIs { val suren = mutableStateMapOf<String, Boolean>(); val hata = mutableStateMapOf<String, String>(); private val kapsam = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)
    fun yaziya(ctx: android.content.Context, id: String) { if (suren[id] == true) return; suren[id] = true; hata.remove(id); val f = AudioNotes.file(ctx.applicationContext, id); kapsam.launch { runCatching { if (!f.exists()) throw Yapay.Hata("Ses dosyası bulunamadı"); Ogretmen.ses(id, f) }.onSuccess { Ek.sesYaz(id, it); App.toast("Kayıt yazıya çevrildi") }.onFailure { hata[id] = hataYazi(it) }; suren.remove(id) } } }

@Composable
fun SesNotuEkrani(nav: Nav, id: String) {
    val lib by App.store.state.collectAsState(); val ctx = LocalContext.current; val r = lib.recordings.firstOrNull { it.id == id } ?: run { LaunchedEffect(Unit) { nav.pop() }; return }; val n = Ek.sesNot[id]; val cal = AudioNotes.playing == id; var tam by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { AudioNotes.stopPlay() } }
    Sayfa(n?.ad?.ifBlank { null } ?: r.title.substringBefore(" ·"), "${AudioNotes.fmt(r.durationMs)}, ${an(r.startedAt)}", 32, cubuk = false, sag = { Kapat(nav) }) {
        Kagit(ic = 18) { Row(verticalAlignment = Alignment.CenterVertically) { IkonDugme(if (cal) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, if (cal) "Durdur" else "Çal", Mv.cizgi, boy = 56, kose = 28) { if (cal) AudioNotes.stopPlay() else AudioNotes.play(ctx, id, 0) }; Dalga(cal, Modifier.weight(1f).padding(start = 14.dp)) } }
        val notlar = lib.dataOf(r.docId).notes.filter { it.recId == id }.sortedBy { it.recMs }; if (notlar.isNotEmpty()) { Spacer(Modifier.height(12.dp)); Kagit { Yazi("Kayıt sırasında aldığın notlar", 15, Mv.soluk, true); notlar.forEach { x -> Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { AudioNotes.play(ctx, id, x.recMs) }, verticalAlignment = Alignment.CenterVertically) { Yazi(AudioNotes.fmt(x.recMs), 16, Mv.kiremit, true, Modifier.width(64.dp)); Yazi(x.text.lineSequence().first(), 16, Mv.murekkep, satir = 2) } } } }
        Spacer(Modifier.height(14.dp))
        when { SesIs.suren[id] == true -> Bekle("Yazıya çevriliyor, uzun kayıtta birkaç dakika sürer"); n == null && !Yapay.acik -> AnahtarGerek(nav, "Yazıya çevirmek için")
            n == null -> { Dugme("Yazıya çevir ve özetle", Modifier.fillMaxWidth()) { SesIs.yaziya(ctx, id) }; Yazi("Ses kaydı çevrilmek üzere Google'a gider, iş bitince oradan silinir. ${(AudioNotes.file(ctx, id).length() / 1_000_000).coerceAtLeast(1)} MB internet harcar.", 15, Mv.buzYazi, modifier = Modifier.padding(top = 10.dp)) }
            else -> { if (n.ozet.isNotEmpty()) Kagit(Modifier.gir()) { Baslik("Özet", boy = 25, renk = Mv.murekkep); n.ozet.forEach { Madde(it) } }
                if (n.sinav.isNotEmpty()) { Spacer(Modifier.height(12.dp)); Kagit(Modifier.gir(1), renk = Mv.vurguZemin) { Baslik("Hoca bunu vurguladı", boy = 25, renk = Mv.murekkep); n.sinav.forEach { Madde(it, Mv.kiremit) } } }
                Spacer(Modifier.height(12.dp)); Kagit(Modifier.gir(2)) { Baslik("Tam metin", boy = 25, renk = Mv.murekkep); Spacer(Modifier.height(6.dp)); androidx.compose.foundation.text.selection.SelectionContainer { Yazi(n.metin, 17, Mv.murekkep, satir = if (tam) Int.MAX_VALUE else 8) }; if (!tam && n.metin.length > 350) { Spacer(Modifier.height(10.dp)); Cerceveli("Devamını oku") { tam = true } } }
                Spacer(Modifier.height(14.dp)); Dugme("Bu nottan soru yap", Modifier.fillMaxWidth()) { nav.push(Screen.SoruYap("ses:$id", n.ad)) }
                Spacer(Modifier.height(10.dp)); Dugme("Baştan çevir", Modifier.fillMaxWidth(), Mv.nav, Mv.murekkep, 50) { SesIs.yaziya(ctx, id) } } }
        SesIs.hata[id]?.let { Yazi(it, 17, Mv.seftali, true, Modifier.padding(top = 12.dp)) }
        if (r.docId in lib.docs) { Spacer(Modifier.height(10.dp)); Dugme("Belgeyi aç", Modifier.fillMaxWidth(), Mv.nav, Mv.murekkep, 50) { nav.openReader(r.docId) } }
    }
}

// ============================ Bana anlat ============================
@Composable
fun AnlatEkrani(nav: Nav, ilk: String?) {
    val lib by App.store.state.collectAsState(); val ctx = LocalContext.current; val kapsam = rememberCoroutineScope(); var konu by rememberSaveable { mutableStateOf("") }; var doc by rememberSaveable { mutableStateOf(ilk) }; var secim by remember { mutableStateOf(false) }
    val f = remember { File(ctx.cacheDir, "anlat.m4a") }; var kay by remember { mutableStateOf<android.media.MediaRecorder?>(null) }; var bas by remember { mutableLongStateOf(0L) }; var t by remember { mutableLongStateOf(0L) }; var is_ by remember { mutableStateOf(false) }; var hata by remember { mutableStateOf("") }; var sonuc by remember { mutableStateOf<Anlatim?>(null) }
    fun dur() { runCatching { kay?.stop() }; kay?.release(); kay = null }
    fun bitir() { val sure = System.currentTimeMillis() - bas; dur(); if (sure < 5000) { hata = "Çok kısa oldu, en az birkaç cümle anlat"; return }; is_ = true; hata = ""; kapsam.launch { runCatching { Ogretmen.anlat(konu.trim(), f, doc) }.onSuccess { Ek.anlatimEkle(it); sonuc = it }.onFailure { hata = hataYazi(it) }; is_ = false; f.delete() } }
    val basla = rememberMikrofon { if (AudioNotes.recId != null) App.toast("Önce ders kaydını bitir") else runCatching { val r = if (android.os.Build.VERSION.SDK_INT >= 31) android.media.MediaRecorder(ctx) else @Suppress("DEPRECATION") android.media.MediaRecorder(); r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC); r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4); r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC); r.setAudioEncodingBitRate(32_000); r.setAudioSamplingRate(16_000); r.setOutputFile(f.path); r.prepare(); r.start(); kay = r; bas = System.currentTimeMillis(); t = 0; sonuc = null; hata = "" }.onFailure { App.toast("Mikrofon açılamadı") } }
    DisposableEffect(Unit) { onDispose { dur() } }; LaunchedEffect(kay) { while (kay != null) { t = System.currentTimeMillis() - bas; if (t > 10 * 60_000) { bitir(); break }; delay(300) } }
    if (kay != null) { val v = androidx.compose.ui.platform.LocalView.current; DisposableEffect(Unit) { v.keepScreenOn = true; onDispose { v.keepScreenOn = false } } }
    Sayfa("Bana anlat", "Anlatabiliyorsan öğrenmişsindir", 40, cubuk = false, sag = { Kapat(nav) }) { val a = sonuc
        if (!Yapay.acik) AnahtarGerek(nav, "Anlattığını dinlemek için")
        else if (is_) Bekle("Dinliyorum ve notlarınla karşılaştırıyorum")
        else if (a != null) { Kagit(Modifier.gir(0, a.id), ic = 22) { Yazi(a.konu, 17, Mv.soluk, true); val y = acilis(1200, anahtar = a.id); Row(verticalAlignment = Alignment.Bottom) { Baslik("${a.puan}", boy = 82, renk = if (a.puan >= 70) Mv.murekkep else Mv.kiremit); Yazi("/ 100", 20, Mv.soluk, true, Modifier.padding(start = 8.dp, bottom = 16.dp)) }; Canvas(Modifier.fillMaxWidth().height(14.dp)) { drawRect(Mv.cizgi); drawRect(if (a.puan >= 70) Mv.zemin else Mv.kiremit, size = Size(size.width * a.puan / 100 * y.value, size.height)) } }
            listOf(Triple("Yanlış anlattıkların", a.yanlis.map { (d, g) -> if (d.isBlank()) g else "“$d” değil: $g" }, Mv.seftali), Triple("Atladıkların", a.eksik, Mv.sari), Triple("Doğru anlattıkların", a.dogru, Mv.nane)).forEachIndexed { i, (b, l, r) -> if (l.isNotEmpty()) { Spacer(Modifier.height(12.dp)); Kagit(Modifier.gir(i + 1, a.id), renk = r) { Baslik(b, boy = 24, renk = Mv.murekkep); l.forEach { Madde(it, Mv.murekkep) } } } }
            if (a.soru.isNotBlank()) { Spacer(Modifier.height(12.dp)); Kagit(Modifier.gir(4, a.id)) { Yazi("Şimdi bunu cevapla", 15, Mv.soluk, true); Baslik(a.soru, boy = 23, renk = Mv.murekkep) } }
            Spacer(Modifier.height(16.dp)); Dugme("Bir daha anlat", Modifier.fillMaxWidth(), boy = 60) { sonuc = null; basla() }; Spacer(Modifier.height(10.dp)); Dugme("Başka konu", Modifier.fillMaxWidth(), Mv.nav, Mv.murekkep, 52) { sonuc = null; konu = "" } }
        else Kagit(Modifier.gir(), ic = 22) { if (kay == null) { Yazi("Hangi konu?", 17, Mv.murekkep, true); Spacer(Modifier.height(8.dp)); KagitAlan(konu, { konu = it.take(120) }, "Örnek: Bernoulli denklemi"); Spacer(Modifier.height(10.dp)); Cerceveli(doc?.let { lib.docs[it]?.title }?.let { "Karşılaştır: ${it.take(28)}" } ?: "Bir belgemle karşılaştır") { secim = true }; Spacer(Modifier.height(16.dp)); Dugme("Anlatmaya başla", Modifier.fillMaxWidth(), boy = 60, acik = konu.trim().length > 2, tikla = basla) }
            else { Yazi(konu, 17, Mv.soluk, true); Baslik(AudioNotes.fmt(t), boy = 64, renk = Mv.murekkep); Dalga(true); Yazi("Arkadaşına anlatır gibi: ne, neden, nasıl, nerede kullanılır.", 17, Mv.murekkep); Spacer(Modifier.height(14.dp)); Dugme("Bitirdim", Modifier.fillMaxWidth(), Mv.kiremit, Mv.zemin, 60) { bitir() } } }
        if (hata.isNotEmpty()) Yazi(hata, 17, Mv.seftali, true, Modifier.padding(top = 12.dp))
        if (kay == null && a == null && Ek.anlatimlar.isNotEmpty()) { Spacer(Modifier.height(24.dp)); Baslik("Önceki anlatımların", boy = 26); Spacer(Modifier.height(10.dp)); Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Ek.anlatimlar.take(20).forEach { x -> SatirKart(x.konu, an(x.at), sag = "${x.puan}") { sonuc = x; konu = x.konu } } } }
    }
    if (secim) BelgeSec(lib, { secim = false }) { doc = it; secim = false }
}

// ============================ Kendi notundan soru ============================
@Composable
fun SoruYapEkrani(nav: Nav, ilk: String, ad: String) {
    val lib by App.store.state.collectAsState(); val kapsam = rememberCoroutineScope(); var yazi by remember { mutableStateOf(if (ilk.startsWith("ses:")) Ek.sesNot[ilk.drop(4)]?.metin ?: "" else ilk) }; var foto by remember { mutableStateOf<Pair<Bitmap, ByteArray>?>(null) }; var doc by rememberSaveable { mutableStateOf<String?>(null) }; var n by rememberSaveable { mutableIntStateOf(10) }; var zor by rememberSaveable { mutableIntStateOf(1) }; var is_ by remember { mutableStateOf(false) }; var hata by remember { mutableStateOf("") }; var secim by remember { mutableStateOf(false) }
    val (kamera, galeri) = rememberFoto { b, j -> foto = b to j; doc = null; hata = "" }; val zorluk = listOf("Kolay" to "temel kavram", "Vize–final" to "üniversite vize ve final", "Zor" to "zor, çok adımlı üniversite sınavı")
    fun yap() { is_ = true; hata = ""; kapsam.launch { runCatching { val d = doc?.let { lib.docs[it] }; when { !Yapay.acik && d != null -> boslukTesti(listOf(d), n); !Yapay.acik -> withContext(Dispatchers.Default) { Bosluk.uret(listOf("" to listOf(yazi)), n) }.ifEmpty { throw Yapay.Hata("Anahtarsız soru için daha uzun bir metin gerekir") }; d != null -> Yapay.test(listOf(d), n, zorluk[zor].second); else -> Ogretmen.sorular(yazi, foto?.second, n, zorluk[zor].second) } }
        .onSuccess { q -> val t = Test(Store.newId(), ad.ifBlank { doc?.let { lib.docs[it]?.title } ?: "Kendi notun" }, System.currentTimeMillis(), q.map { if (it.docId.isEmpty()) it.copy(sayfa = -1) else it }); Ek.testEkle(t); nav.pop(); nav.push(Screen.Deneme(t.id)) }.onFailure { hata = hataYazi(it) }; is_ = false } }
    Sayfa("Notlardan soru", ad.ifBlank { null }, 38, cubuk = false, sag = { Kapat(nav) }) {
        if (is_) Bekle("$n soru yazılıyor") else { Kagit(Modifier.gir(), ic = 20) { val f = foto
                if (f != null) Box { Image(f.first.asImageBitmap(), "Not fotoğrafı", Modifier.fillMaxWidth().heightIn(max = 260.dp).background(Mv.buzAcik), contentScale = androidx.compose.ui.layout.ContentScale.Fit); Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { IkonDugme(Icons.Rounded.Close, "Fotoğrafı kaldır") { foto = null } } }
                else if (doc != null) Row(verticalAlignment = Alignment.CenterVertically) { Yazi(lib.docs[doc]?.title ?: "", 18, Mv.murekkep, true, Modifier.weight(1f), 2); IkonDugme(Icons.Rounded.Close, "Belgeyi kaldır") { doc = null } }
                else { KagitAlan(yazi, { yazi = it }, "Notunu buraya yapıştır", 130); Spacer(Modifier.height(10.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Dugme("Çek", Modifier.weight(1f), Mv.cizgi, Mv.murekkep, 50) { if (Yapay.acik) kamera() else hata = "Fotoğraftan soru için Gemini anahtarı gerekir" }; Dugme("Galeri", Modifier.weight(1f), Mv.cizgi, Mv.murekkep, 50) { if (Yapay.acik) galeri() else hata = "Fotoğraftan soru için Gemini anahtarı gerekir" }; Dugme("Belge", Modifier.weight(1f), Mv.cizgi, Mv.murekkep, 50) { secim = true } } } }
            Spacer(Modifier.height(18.dp)); Yazi("Kaç soru", 17, kalin = true); Spacer(Modifier.height(8.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(5, 10, 15, 20).forEach { x -> Dugme("$x", Modifier.weight(1f), if (x == n) Mv.sari else Mv.nav, if (x == n) Mv.zemin else Mv.murekkep, 50) { n = x } } }
            if (Yapay.acik) { Spacer(Modifier.height(16.dp)); Yazi("Zorluk", 17, kalin = true); Spacer(Modifier.height(8.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { zorluk.forEachIndexed { i, (x, _) -> Dugme(x, Modifier.weight(1f), if (i == zor) Mv.sari else Mv.nav, if (i == zor) Mv.zemin else Mv.murekkep, 50) { zor = i } } } } else Yazi("Gemini anahtarı yokken internetsiz boşluk doldurma soruları yapılır.", 16, Mv.buzYazi, modifier = Modifier.padding(top = 14.dp))
            Spacer(Modifier.height(20.dp)); Dugme("Soruları yaz", Modifier.fillMaxWidth(), boy = 60, acik = foto != null || doc != null || yazi.trim().length > 80) { yap() } }
        if (hata.isNotEmpty()) Yazi(hata, 17, Mv.seftali, true, Modifier.padding(top = 12.dp))
    }
    if (secim) BelgeSec(lib, { secim = false }) { doc = it; secim = false }
}
