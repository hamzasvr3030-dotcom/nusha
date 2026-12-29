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
    Row(modifier.fillMaxWidth().background(Mv.nav).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
        val kok = nav.stack.first()
        listOf("Masa", "Sor", "Tekrar", "Sınav").forEachIndexed { i, ad -> val s = Sekmeler[i]; val sec = if (s is Screen.Sor) kok is Screen.Sor else kok == s
            Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Tab) { nav.tab(s) }.semantics { selected = sec }, contentAlignment = Alignment.Center) { Yazi(ad, 16, if (sec) Mv.sari else Mv.buz, sec, satir = 1) } }
    }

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
    Sayfa("Masam", sag = { Box { IkonDugme(Icons.Rounded.Add, "Ekle", Mv.sari, Mv.murekkep, 50, 12) { ekle = true }
        DropdownMenu(ekle, { ekle = false }) { listOf("PDF ekle" to { pdf() }, "Soru çöz" to { nav.push(Screen.Cozum) }, "Ses kaydı" to { nav.push(Screen.Recordings) }, "Tahtayı çek" to { nav.push(Screen.Tahta) }, "Yeni ders" to { ders = true }, "Sınav ekle" to { sinav = true }).forEach { (a, f) -> DropdownMenuItem({ Yazi(a, 17) }, { ekle = false; f() }) } } } }) {
        Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 26.dp).gir()) {
            Box(Modifier.matchParentSize().padding(start = 22.dp, end = 10.dp).rotate(4f).background(Mv.buz)); Box(Modifier.matchParentSize().padding(end = 14.dp).rotate(-3f).background(Mv.buzAcik))
            if (son == null) Kagit(Modifier.padding(horizontal = 12.dp).heightIn(min = 300.dp), ic = 24, tikla = pdf) { Yazi("Masan boş", 16, Mv.soluk, true); Baslik("İlk belgeni ekle", boy = 29, renk = Mv.murekkep); Spacer(Modifier.height(14.dp)); KagitYigini(Modifier.width(120.dp)); Spacer(Modifier.height(14.dp)); Yazi("Dokun, bir PDF seç. Notların, kartların ve çizimlerin burada birikir.", 17, Mv.murekkep) }
            else { val st = lib.state(son.id); val dersAdi = lib.folders.firstOrNull { it.id == son.folderId }?.name; val vurgu = lib.dataOf(son.id).highlights.filter { it.text.isNotBlank() }.minByOrNull { kotlin.math.abs(it.page - st.page) }
                Kagit(Modifier.padding(horizontal = 12.dp).heightIn(min = 318.dp), ic = 24, tikla = { openDoc(nav, son) }) {
                    Yazi("Kaldığın yer, sayfa ${st.page + 1}", 16, Mv.soluk, true); Spacer(Modifier.height(8.dp))
                    Baslik(son.title, boy = 29, renk = Mv.murekkep, satir = 3); Spacer(Modifier.height(12.dp))
                    DersCizimi("${dersAdi ?: ""} ${son.title}", Modifier.width(190.dp)); Spacer(Modifier.height(12.dp))
                    if (vurgu != null) Fosforlu(vurgu.text.replace(Regex("\\s+"), " ").trim(), 17, satir = 2) else if (dersAdi != null && dersAdi != son.title) Yazi(dersAdi, 17, Mv.murekkep)
                    Spacer(Modifier.height(18.dp)); val a = acilis(1100); val p = progressOf(lib, son)
                    Canvas(Modifier.fillMaxWidth().height(8.dp).semantics { contentDescription = "Yüzde ${(p * 100).toInt()} okundu" }) { drawRect(Mv.cizgi); drawRect(Mv.zemin, size = Size(size.width * p * a.value, size.height)) }; Spacer(Modifier.height(16.dp)) } }
            if (son != null) Dugme("Okumaya dön", Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 26.dp), boy = 54) { openDoc(nav, son) }
        }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { Baslik("Bugün tekrar", Modifier.weight(1f), 26); Box(Modifier.heightIn(min = 48.dp).clickable { nav.push(Screen.Home) }.padding(start = 16.dp), contentAlignment = Alignment.Center) { Yazi("Kitaplık", 17, Mv.sari, true) } }
        Spacer(Modifier.height(8.dp))
        if (gruplar.isEmpty()) Kagit(Modifier.rotate(-1f), tikla = { nav.tab(Screen.ReviewHub) }) { Baslik(if (lib.cards.isEmpty()) "Henüz kartın yok" else "Bugün bekleyen kart yok", boy = 23, renk = Mv.murekkep); Yazi(if (lib.cards.isEmpty()) "Okurken bir formülü karta çevir, burada sorulsun." else "Yarın yenileri gelir.", 16, Mv.murekkep) }
        else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { gruplar.take(3).forEachIndexed { i, (ad, l) ->
            Column(Modifier.weight(1f).gir(i + 1).rotate(listOf(-2f, 1f, 2f)[i]).heightIn(min = 172.dp).clip(RoundedCornerShape(6.dp)).background(if (i == 1) Mv.sari else Color.White).clickable(role = Role.Button) { nav.push(Screen.Session(l.map { it.id }, ad)) }.padding(horizontal = 10.dp, vertical = 14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Yazi(kisaDers(ad), 15, Mv.murekkep, true, satir = 3); Column { Baslik("${l.size}", boy = 40, renk = Mv.murekkep); Yazi("kart", 15, Mv.murekkep) } } }
            repeat((3 - gruplar.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) } }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Dugme("Tahtayı çek", Modifier.weight(1f), Mv.nav, Color.White) { nav.push(Screen.Tahta) }; Dugme("Formüller", Modifier.weight(1f), Mv.nav, Color.White) { nav.push(Screen.Formul) } }
        Spacer(Modifier.height(10.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Soru çöz", Modifier.weight(1f), Mv.nav, Color.White) { nav.push(Screen.Cozum) }; Dugme("Ses kaydı", Modifier.weight(1f), Mv.nav, Color.White) { nav.push(Screen.Recordings) } }
        Spacer(Modifier.height(12.dp)); Pomodoro()
    }
    if (ders) TextInputDialog("Yeni ders", label = "Ders adı", confirm = "Oluştur", onDismiss = { ders = false }) { App.store.addFolder(it); ders = false }
    if (sinav) ExamDialog(null) { sinav = false }
}
fun kisaDers(ad: String) = Okul.kisa(ad).replace("Mekaniği", "").replace("Elemanları", "Elem.").trim().ifBlank { ad }

@Composable
private fun Pomodoro() {
    val p by App.pomodoro.state.collectAsState(); val calis = p.phase != com.nusha.okuyucu.util.PomoPhase.IDLE
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Mv.nav).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Yazi(if (calis) "Çalışma, ${com.nusha.okuyucu.util.formatMs(p.remainingMs)}" else "Çalışma saati, ${App.settings.value.pomodoroWork} dk", 17, kalin = true, modifier = Modifier.weight(1f)); Dugme(if (calis) "Bitir" else "Başlat", boy = 48) { if (calis) App.pomodoro.stop() else App.pomodoro.startWork() } }
}

// ============================ Kitaplık ============================
private val sirt = listOf(Mv.sari to Mv.murekkep, Mv.turuncu to Color.White, Color.White to Mv.murekkep, Mv.nav to Color.White, Mv.nane to Mv.murekkep, Mv.buz to Mv.murekkep, Mv.seftali to Mv.murekkep, Color.White to Mv.murekkep)
private val boylar = listOf(190, 170, 200, 180, 160, 195, 172, 186)
private fun Modifier.dikey() = layout { m, c -> val p = m.measure(Constraints(maxWidth = c.maxHeight)); layout(p.height, p.width) { p.place(-(p.width - p.height) / 2, (p.width - p.height) / 2) } }.rotate(-90f)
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
        else { if (sec.size == 1) { IkonDugme(Icons.Rounded.Edit, "Adını değiştir") { ad = true }; Spacer(Modifier.width(8.dp)) }; IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { sec.clear(); sec.addAll((dersler + kitaplar).filter { it.id.isNotEmpty() }.map { it.id }) }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Delete, "Sil", Mv.sari, Mv.murekkep) { sil = true } } }) {
        val hepsi = dersler + kitaplar
        if (hepsi.isEmpty()) Kagit(tikla = { ders = true }) { Baslik("Rafın boş", boy = 28, renk = Mv.murekkep); Yazi("Dokun, ilk dersini ekle.", 17, Mv.murekkep) }
        hepsi.chunked(4).forEachIndexed { r, raf -> Column(Modifier.padding(bottom = 22.dp)) {
            Row(Modifier.fillMaxWidth().height(204.dp).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                raf.forEachIndexed { i, b -> val n = r * 4 + i; val (z, y) = sirt[n % 8]; val s = b.id in sec
                    Box(Modifier.weight(1f).gir(n).height(boylar[n % 8].dp).background(z).then(if (s) Modifier.border(5.dp, Mv.kiremit) else Modifier)
                        .combinedClickable(onLongClick = { if (b.id.isNotEmpty()) { if (s) sec.remove(b.id) else sec.add(b.id) } }) { if (sec.isNotEmpty()) { if (b.id.isNotEmpty()) { if (s) sec.remove(b.id) else sec.add(b.id) } } else if (b.klasor) nav.push(Screen.Folder(b.id.ifEmpty { null })) else b.doc?.let { openDoc(nav, it) } }.semantics { contentDescription = b.ad; selected = s }, contentAlignment = Alignment.Center) {
                        Text(if (b.klasor) kisaDers(b.ad) else b.ad, Modifier.dikey().padding(horizontal = 10.dp), color = y, fontFamily = Zilla, fontWeight = FontWeight.Bold, fontSize = 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
                repeat(4 - raf.size) { Spacer(Modifier.weight(1f)) } }
            Box(Modifier.fillMaxWidth().height(12.dp).background(Mv.nav)) } }
        val gunler = (6 downTo 0).map { lib.days[LocalDate.now().minusDays(it.toLong()).toString()]?.seconds ?: 0L }; val enCok = gunler.max().coerceAtLeast(1)
        Kagit(Modifier.gir(4), tikla = { nav.push(Screen.Stats) }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Yazi("Son 7 gün", 16, Mv.soluk, true); Baslik(sureYaz(gunler.sum()), boy = 32, renk = Mv.murekkep); Yazi("okudun", 16, Mv.murekkep) }
            val a = acilis(900); Cizim(134f, 90f, Modifier.width(134.dp), "Günlük okuma") { gunler.forEachIndexed { i, g -> val h = (4 + 82f * g / enCok) * a.value; drawRect(if (g == enCok && g > 1) Mv.kiremit else Mv.zemin, Offset(i * 20f, 90 - h), Size(13f, h)) } } } }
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
            Kagit(Modifier.padding(bottom = 10.dp), if (s) Mv.sari else Color.White, 18, { if (s) sec.remove(id) else sec.add(id) }) { Yazi(ad, 18, Mv.murekkep, true, satir = 2); Yazi("$kalan gün kaldı", 15, Mv.murekkep) } }
        if (sec.isNotEmpty()) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Geri getir", Modifier.weight(1f)) { sec.toList().forEach { if (it in Ek.cop) App.store.coptenAl(it) else App.store.parcaGeri(it) }; sec.clear(); App.toast("Geri geldi") }; Dugme("Tümüyle sil", Modifier.weight(1f), Mv.kiremit, Color.White) { sil = true } }
    }
    if (sil) ConfirmDialog("Tümüyle silinsin mi?", "Bu işlem geri alınamaz.", "Sil", true, onDismiss = { sil = false }) { App.store.coptenSil(sec.toSet()); sec.clear(); sil = false }
}
