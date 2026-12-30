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

val Sekmeler: List<Screen> = listOf(Screen.Panel, Screen.Sor(), Screen.ReviewHub, Screen.Exams)

/** Dört yazılı sekme. */
@Composable
fun AltCubuk(nav: Nav, modifier: Modifier = Modifier) =
    Column(modifier) { Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Transparent, .35f to Mv.zemin)).navigationBarsPadding().padding(16.dp, 8.dp, 16.dp, 12.dp).clip(RoundedCornerShape(24.dp)).background(Mv.panel).padding(6.dp)) {
        val kok = nav.stack.first()
        listOf("Masa", "Sor", "Tekrar", "Sınav").forEachIndexed { i, ad -> val s = Sekmeler[i]; val sec = if (s is Screen.Sor) kok is Screen.Sor else kok == s
            Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(18.dp)).background(if (sec) Mv.nav else Color.Transparent).clickable(role = Role.Tab) { nav.tab(s) }.semantics { selected = sec }, contentAlignment = Alignment.Center) { Yazi(ad, 15, if (sec) Mv.murekkep else Mv.panelSoluk, sec, satir = 1) } }
    } }

private fun sureYaz(sn: Long): String { val d = sn / 60; return if (d >= 60) "${d / 60} sa ${d % 60} dk" else "$d dk" }

/** Bugün sorulacak kartlar: akıllı tekrar kapalıysa en uzun süredir görülmeyenler. */
fun bugunkuKartlar(s: LibraryState, a: AppSettings): List<FlashCard> = (if (a.akilliTekrar) Study.dueCards(s, newLimit = a.dailyNew) else s.cards.sortedBy { it.lastReview }.take(20)).filter { it.docId !in Ek.cop || it.back.isNotBlank() }
fun kartDersi(s: LibraryState, c: FlashCard): String = s.docs[c.docId]?.let { d -> s.folders.firstOrNull { it.id == d.folderId }?.name ?: "Klasörsüz" } ?: "Formül"

@Composable
fun MasaEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val ayar by App.settings.flow.collectAsState()
    var ekle by remember { mutableStateOf(false) }; var ders by remember { mutableStateOf(false) }; var sinav by remember { mutableStateOf(false) }
    val pdf = rememberAddPdf(null)
    LaunchedEffect(Unit) { Okul.yenile() }
    val son = remember(lib) { lib.libraryDocs().filter { lib.state(it.id).lastOpened > 0 }.maxByOrNull { lib.state(it.id).lastOpened } }
    val gruplar = remember(lib, ayar) { bugunkuKartlar(lib, ayar).groupBy { kartDersi(lib, it) }.entries.sortedByDescending { it.value.size } }
    Sayfa("Masa", boy = 38, sag = { Box { IkonDugme(Icons.Rounded.Add, "Ekle", boy = 50) { ekle = true }
        DropdownMenu(ekle, { ekle = false }) { listOf("PDF ekle" to { pdf() }, "Soru çöz" to { nav.push(Screen.Cozum) }, "Ses kaydı" to { nav.push(Screen.Recordings) }, "Tahtayı çek" to { nav.push(Screen.Tahta) }, "Yeni ders" to { ders = true }, "Sınav ekle" to { sinav = true }).forEach { (a, f) -> DropdownMenuItem({ Yazi(a, 17) }, { ekle = false; f() }) } } } }) {
        val n = gruplar.sumOf { it.value.size }
        if (son == null && lib.cards.isEmpty()) { BuyukBilgi("Boş", "İlk belgeni ekle", ", notların ve kartların burada birikir", Modifier.gir()); Spacer(Modifier.height(18.dp)); Dugme("PDF seç", Modifier.fillMaxWidth(), tikla = pdf) }
        else if (n > 0) { BuyukBilgi("$n kart", "Bugün", " tekrar bekliyor", Modifier.fillMaxWidth().gir().clip(RoundedCornerShape(24.dp)).clickable { nav.tab(Screen.ReviewHub) }); Spacer(Modifier.height(10.dp)); Dugme("Tekrara başla", Modifier.fillMaxWidth()) { nav.push(Screen.Session(gruplar.flatMap { it.value }.map { it.id }, "Bugünkü tekrar")) } }
        else BuyukBilgi("0 kart", if (lib.cards.isEmpty()) "Henüz kartın yok" else "Bugünlük tekrar bitti", if (lib.cards.isEmpty()) ", okurken bir formülü karta çevir" else ", yarın yenileri gelir", Modifier.gir())
        Spacer(Modifier.height(10.dp))
        Liste { if (son != null) { val st = lib.state(son.id); CizgiSatir(son.title, "%${(progressOf(lib, son) * 100).toInt()}", alt = "Kaldığın yer, sayfa ${st.page + 1}", vurgu = true) { openDoc(nav, son) } }
        gruplar.take(4).forEach { (ad, l) -> CizgiSatir(ad, "${l.size} kart") { nav.push(Screen.Session(l.map { it.id }, ad)) } }
        CizgiSatir("Kitaplık", "${lib.libraryDocs().size} belge") { nav.push(Screen.Home) } }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Tahtayı çek", Modifier.weight(1f), Mv.nav, Mv.murekkep, 52) { nav.push(Screen.Tahta) }; Dugme("Formüller", Modifier.weight(1f), Mv.nav, Mv.murekkep, 52) { nav.push(Screen.Formul) } }
        Spacer(Modifier.height(10.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Soru çöz", Modifier.weight(1f), Mv.nav, Mv.murekkep, 52) { nav.push(Screen.Cozum) }; Dugme("Ses kaydı", Modifier.weight(1f), Mv.nav, Mv.murekkep, 52) { nav.push(Screen.Recordings) } }
        Spacer(Modifier.height(12.dp)); Pomodoro()
    }
    if (ders) TextInputDialog("Yeni ders", label = "Ders adı", confirm = "Oluştur", onDismiss = { ders = false }) { App.store.addFolder(it); ders = false }
    if (sinav) ExamDialog(null) { sinav = false }
}
fun kisaDers(ad: String) = Okul.kisa(ad).replace("Mekaniği", "").replace("Elemanları", "Elem.").trim().ifBlank { ad }

@Composable
private fun Pomodoro() {
    val p by App.pomodoro.state.collectAsState(); val calis = p.phase != com.nusha.okuyucu.util.PomoPhase.IDLE
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Mv.nav).padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Yazi(if (calis) "Çalışma, ${com.nusha.okuyucu.util.formatMs(p.remainingMs)}" else "Çalışma saati, ${App.settings.value.pomodoroWork} dk", 17, kalin = true, modifier = Modifier.weight(1f)); Dugme(if (calis) "Bitir" else "Başlat", boy = 48) { if (calis) App.pomodoro.stop() else App.pomodoro.startWork() } }
}

// ============================ Kitaplık ============================
private data class Sirt(val id: String, val ad: String, val klasor: Boolean, val doc: DocEntry?)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KitapEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val sec = remember { mutableStateListOf<String>() }; var sil by remember { mutableStateOf(false) }; var ad by remember { mutableStateOf(false) }; var ders by remember { mutableStateOf(false) }
    val dersler = lib.folders.map { Sirt(it.id, it.name, true, null) } + if (lib.libraryDocs().any { it.category == Category.COURSE && lib.folders.none { f -> f.id == it.folderId } }) listOf(Sirt("", "Klasörsüz", true, null)) else emptyList()
    val kitaplar = lib.libraryDocs().filter { it.category == Category.BOOK }.sortedByDescending { lib.state(it.id).lastOpened }.map { Sirt(it.id, it.title, false, it) }
    BackHandler(sec.isNotEmpty()) { sec.clear() }
    Sayfa(if (sec.isEmpty()) "Kitaplık" else "${sec.size} seçili", sag = {
        if (sec.isEmpty()) { IkonDugme(Icons.Rounded.Search, "Ara ve tüm belgeler") { nav.push(Screen.Tumu) }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Add, "Yeni ders") { ders = true }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Tune, "Ayarlar") { nav.push(Screen.Settings) } }
        else { if (sec.size == 1) { IkonDugme(Icons.Rounded.Edit, "Adını değiştir") { ad = true }; Spacer(Modifier.width(8.dp)) }; IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { sec.clear(); sec.addAll((dersler + kitaplar).filter { it.id.isNotEmpty() }.map { it.id }) }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Delete, "Sil", Mv.sari, Mv.zemin) { sil = true } } }) {
        val hepsi = dersler + kitaplar
        if (hepsi.isEmpty()) Kagit(tikla = { ders = true }) { Baslik("Rafın boş", boy = 28, renk = Mv.murekkep); Yazi("Dokun, ilk dersini ekle.", 17, Mv.murekkep) }
        if (hepsi.isNotEmpty()) Liste { hepsi.forEach { b -> val s = b.id in sec; val bel = if (b.klasor) lib.libraryDocs().count { (it.folderId ?: "") == b.id } else 0
            Column(Modifier.fillMaxWidth().background(if (s) Mv.vurguZemin else Color.Transparent).combinedClickable(onLongClickLabel = "Seç", onLongClick = { if (b.id.isNotEmpty()) { if (s) sec.remove(b.id) else sec.add(b.id) } }) { if (sec.isNotEmpty()) { if (b.id.isNotEmpty()) { if (s) sec.remove(b.id) else sec.add(b.id) } } else if (b.klasor) nav.push(Screen.Folder(b.id.ifEmpty { null })) else b.doc?.let { openDoc(nav, it) } }.semantics { contentDescription = b.ad; selected = s }) { CizgiSatir(b.ad, if (b.klasor) "$bel belge" else "Kitap", vurgu = s) } } }
        Spacer(Modifier.height(18.dp))
        val gunler = (6 downTo 0).map { lib.days[LocalDate.now().minusDays(it.toLong()).toString()]?.seconds ?: 0L }; val enCok = gunler.max().coerceAtLeast(1)
        Kagit(Modifier.gir(4), tikla = { nav.push(Screen.Stats) }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Yazi("Son 7 gün", 16, Mv.soluk, true); Baslik(sureYaz(gunler.sum()), boy = 32, renk = Mv.murekkep); Yazi("okudun", 16, Mv.murekkep) }
            val a = acilis(900); Cizim(134f, 90f, Modifier.width(134.dp), "Günlük okuma") { gunler.forEachIndexed { i, g -> val h = (4 + 82f * g / enCok) * a.value; drawRoundRect(if (g == enCok && g > 1) Mv.sari else Mv.bos, Offset(i * 20f, 90 - h), Size(13f, h), androidx.compose.ui.geometry.CornerRadius(4f)) } } } }
        Spacer(Modifier.height(12.dp)); if (Ek.copSayi > 0) SatirKart("Çöp kutusu", "Silinenler 30 gün bekler", sag = "${Ek.copSayi}") { nav.push(Screen.Cop) }
    }
    if (ders) TextInputDialog("Yeni ders", label = "Ders adı", confirm = "Oluştur", onDismiss = { ders = false }) { App.store.addFolder(it); ders = false }
    if (ad) { val id = sec.firstOrNull(); val f = lib.folders.firstOrNull { it.id == id }; TextInputDialog("Adını değiştir", f?.name ?: lib.docs[id]?.title ?: "", onDismiss = { ad = false }) { y -> if (f != null) App.store.renameFolder(f.id, y) else if (id != null) App.store.updateDoc(id) { it.copy(title = y) }; ad = false; sec.clear() } }
    if (sil) { val kl = sec.filter { id -> lib.folders.any { it.id == id } }
        ConfirmDialog("${sec.size} öğe silinsin mi?", listOfNotNull(if (kl.isNotEmpty()) "Ders klasörü silinir, içindeki PDF'ler Klasörsüz'e taşınır." else null, if (kl.size < sec.size) "Kitaplar 30 gün çöp kutusunda bekler. Notların ve kartların durur." else null).joinToString(" "), "Sil", true, onDismiss = { sil = false }) { sec.toList().forEach { id -> if (id in kl) App.store.deleteFolder(id) else App.store.removeFromLibrary(id, false) }; sec.clear(); sil = false; App.toast("Silindi") } }
}

// ============================ Çöp kutusu ============================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CopEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val sec = remember { mutableStateListOf<String>() }; var sil by remember { mutableStateOf(false) }; val l = (Ek.cop.map { Triple(it.key, lib.docs[it.key]?.title ?: "Belge", it.value.first) } + Ek.parca.map { Triple(it.id, it.ad, it.at) }).sortedByDescending { it.third }
    BackHandler(sec.isNotEmpty()) { sec.clear() }
    Sayfa(if (sec.isEmpty()) "Çöp kutusu" else "${sec.size} seçili", "Silinenler 30 gün bekler, sonra tümüyle gider.", 36, cubuk = false, sag = { if (l.isNotEmpty()) IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { if (sec.size == l.size) sec.clear() else { sec.clear(); sec.addAll(l.map { it.first }) } } }) {
        if (l.isEmpty()) Kagit { Baslik("Boş", boy = 28, renk = Mv.murekkep); Yazi("Silinen bir şey yok.", 17, Mv.murekkep) }
        l.forEach { (id, ad, at) -> val s = id in sec; val kalan = 30 - (System.currentTimeMillis() - at) / 86_400_000
            Kagit(Modifier.padding(bottom = 10.dp), if (s) Mv.vurguZemin else Mv.nav, 18, { if (s) sec.remove(id) else sec.add(id) }) { Yazi(ad, 18, Mv.murekkep, true, satir = 2); Yazi("$kalan gün kaldı", 15, Mv.soluk) } }
        if (sec.isNotEmpty()) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Geri getir", Modifier.weight(1f)) { sec.toList().forEach { if (it in Ek.cop) App.store.coptenAl(it) else App.store.parcaGeri(it) }; sec.clear(); App.toast("Geri geldi") }; Dugme("Tümüyle sil", Modifier.weight(1f), Mv.kiremit, Mv.zemin) { sil = true } }
    }
    if (sil) ConfirmDialog("Tümüyle silinsin mi?", "Bu işlem geri alınamaz.", "Sil", true, onDismiss = { sil = false }) { App.store.coptenSil(sec.toSet()); sec.clear(); sil = false }
}
