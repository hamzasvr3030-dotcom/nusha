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

val Sekmeler: List<Screen> = listOf(Screen.Panel, Screen.Home, Screen.ReviewHub, Screen.Exams)

/** Dört sekme: simge ve ad. */
@Composable
fun AltCubuk(nav: Nav, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth().background(Brush.verticalGradient(0f to Color.Transparent, .24f to Mv.zemin.copy(alpha = .97f), 1f to Mv.zemin)).navigationBarsPadding().padding(20.dp, 18.dp, 20.dp, 8.dp), Arrangement.SpaceBetween) { val kok = nav.stack.first()
    listOf("Masa" to Icons.Rounded.Home, "Oku" to Icons.Rounded.MenuBook, "Tekrar" to Icons.Rounded.Style, "Sınav" to Icons.Rounded.Check).forEachIndexed { i, (ad, ik) -> val s = Sekmeler[i]; val sec = kok == s
        Column(Modifier.widthIn(min = 72.dp).clip(RoundedCornerShape(22.dp)).clickable(role = Role.Tab) { nav.tab(s) }.semantics { selected = sec }.padding(8.dp, 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(ik, null, Modifier.size(25.dp), tint = if (sec) Mv.sari else Mv.soluk); Yazi(ad, 14, if (sec) Mv.murekkep else Mv.soluk, sec, Modifier.padding(top = 3.dp), 1) } } }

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
    val son = remember(lib) { lib.libraryDocs().filter { lib.state(it.id).lastOpened > 0 }.sortedByDescending { lib.state(it.id).lastOpened }.take(6) }
    val kartlar = remember(lib, ayar) { bugunkuKartlar(lib, ayar) }; val yanlis = Study.dueWrongs(lib).size + Yanlislar.bugunku(Ek.yanlis).size
    Sayfa("Masa", sag = { Box { IkonDugme(Icons.Rounded.Add, "Ekle", boy = 50) { ekle = true }
        DropdownMenu(ekle, { ekle = false }) { listOf("PDF ekle" to { pdf() }, "Soru çöz" to { nav.push(Screen.Cozum) }, "Ses kaydı" to { nav.push(Screen.Recordings) }, "Tahtayı çek" to { nav.push(Screen.Tahta) }, "Yeni ders" to { ders = true }, "Sınav ekle" to { sinav = true }).forEach { (a, f) -> DropdownMenuItem({ Yazi(a, 17) }, { ekle = false; f() }) } } } }) {
        if (son.isEmpty()) Column(Modifier.fillMaxWidth().gir(), horizontalAlignment = Alignment.CenterHorizontally) { Kapak(if (lib.libraryDocs().isEmpty()) "İlk belgen" else "Kitaplığın", 176.dp, 246.dp, sira = 0); Spacer(Modifier.height(22.dp)); Baslik(if (lib.libraryDocs().isEmpty()) "Masan boş" else "Bir belge aç", boy = 32); Yazi(if (lib.libraryDocs().isEmpty()) "Ders notunu ekle, kartların burada birikir" else "Kaldığın yer burada durur", 16, Mv.soluk); Spacer(Modifier.height(18.dp)); Dugme(if (lib.libraryDocs().isEmpty()) "PDF seç" else "Kitaplığı aç", renk = Mv.murekkep) { if (lib.libraryDocs().isEmpty()) pdf() else nav.tab(Screen.Home) } }
        else { val sayfa = androidx.compose.foundation.pager.rememberPagerState { son.size }
            BoxWithConstraints(Modifier.layout { m, c -> val e = 36.dp.roundToPx(); val p = m.measure(c.copy(maxWidth = c.maxWidth + e, minWidth = c.maxWidth + e)); layout(c.maxWidth, p.height) { p.place(-e / 2, 0) } }) { androidx.compose.foundation.pager.HorizontalPager(sayfa, Modifier.fillMaxWidth().height(300.dp), contentPadding = PaddingValues(horizontal = (maxWidth - 190.dp) / 2), pageSpacing = 34.dp, pageSize = androidx.compose.foundation.pager.PageSize.Fixed(190.dp)) { i -> val d = son[i]
                Box(Modifier.fillMaxSize().graphicsLayer { val f = ((sayfa.currentPage - i) + sayfa.currentPageOffsetFraction).coerceIn(-1f, 1f); alpha = 1 - .45f * kotlin.math.abs(f); val o = 1 - .2f * kotlin.math.abs(f); scaleX = o; scaleY = o; rotationZ = -3f * f }.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = "Aç") { openDoc(nav, d) }, contentAlignment = Alignment.Center) { Kapak(d.title, 190.dp, 268.dp, yazi = if (d.title.length > 34) 21 else 27) } } }
            val d = son[sayfa.currentPage.coerceIn(son.indices)]; val st = lib.state(d.id); val o = progressOf(lib, d)
            Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Baslik(d.title, boy = 30, satir = 1); Yazi(if (st.finished) "Bitirdin, ${d.pageCount} sayfa" else "Sayfa ${st.page + 1}, ${(d.pageCount - st.page - 1).coerceAtLeast(0)} sayfa kaldı", 16, Mv.soluk)
                Box(Modifier.padding(top = 14.dp, bottom = 18.dp).width(262.dp).height(5.dp).clip(CircleShape).background(Mv.cizgi)) { Box(Modifier.fillMaxWidth(o.coerceIn(.01f, 1f)).fillMaxHeight().clip(CircleShape).background(Mv.sari)) }; Dugme("Okumaya devam et", renk = Mv.murekkep, boy = 54) { openDoc(nav, d) } } }
        Spacer(Modifier.height(26.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf(Triple(kartlar.size, "kart bugün", Icons.Rounded.Style), Triple(yanlis, "yanlış soru", Icons.Rounded.Edit), Triple(lib.recordings.size, "ses kaydı", Icons.Rounded.Mic)).forEachIndexed { i, (n, ad, ik) ->
            Column(Modifier.weight(1f).cam(RoundedCornerShape(26.dp)).clickable(role = Role.Button) { when (i) { 0 -> if (n > 0) nav.push(Screen.Session(kartlar.map { it.id }, "Bugünkü tekrar")) else nav.tab(Screen.ReviewHub); 1 -> nav.push(Screen.WrongBook); else -> nav.push(Screen.Recordings) } }.padding(16.dp, 14.dp)) { Icon(ik, null, Modifier.size(24.dp), tint = Mv.sari); Baslik("$n", Modifier.padding(top = 8.dp), 38); Yazi(ad, 15, Mv.soluk, satir = 1) } } }
        Spacer(Modifier.height(12.dp)); Liste { Satirlik("Belgeye sor", "Cevabı notundan, sayfasıyla gelir", Icons.Rounded.AutoAwesome) { nav.push(Screen.Sor()) }; Satirlik("Soru çöz", "Fotoğrafını çek, işlem işlem çözülsün", Icons.Rounded.Calculate) { nav.push(Screen.Cozum) }; Satirlik("Tahtayı çek", "Düzeltir, ders klasörüne koyar", Icons.Rounded.CameraAlt) { nav.push(Screen.Tahta) }; Satirlik("Formüller", "Derslerin temel bağıntıları", Icons.Rounded.Functions) { nav.push(Screen.Formul) } }
        Spacer(Modifier.height(12.dp)); Pomodoro()
    }
    if (ders) TextInputDialog("Yeni ders", label = "Ders adı", confirm = "Oluştur", onDismiss = { ders = false }) { App.store.addFolder(it); ders = false }
    if (sinav) ExamDialog(null) { sinav = false }
}
fun kisaDers(ad: String) = Okul.kisa(ad).replace("Mekaniği", "").replace("Elemanları", "Elem.").trim().ifBlank { ad }

@Composable
private fun Pomodoro() {
    val p by App.pomodoro.state.collectAsState(); val calis = p.phase != com.nusha.okuyucu.util.PomoPhase.IDLE
    Liste { Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Hale(Icons.Rounded.Timer); Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Yazi(if (calis) com.nusha.okuyucu.util.formatMs(p.remainingMs) else "Çalışma saati", 17, kalin = true); Yazi(if (calis) "çalışıyorsun" else "${App.settings.value.pomodoroWork} dakika", 15, Mv.soluk) }; Dugme(if (calis) "Bitir" else "Başlat", renk = Mv.cizgi, yazi = Mv.murekkep, boy = 48) { if (calis) App.pomodoro.stop() else App.pomodoro.startWork() } } }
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
    Sayfa(if (sec.isEmpty()) "Kitaplık" else "${sec.size} seçili", if (sec.isEmpty()) "${lib.folders.size} ders, ${lib.libraryDocs().size} belge" else null, sag = {
        if (sec.isEmpty()) { IkonDugme(Icons.Rounded.Search, "Ara ve tüm belgeler") { nav.push(Screen.Tumu) }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Add, "Yeni ders") { ders = true }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Tune, "Ayarlar") { nav.push(Screen.Settings) } }
        else { if (sec.size == 1) { IkonDugme(Icons.Rounded.Edit, "Adını değiştir") { ad = true }; Spacer(Modifier.width(8.dp)) }; IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { sec.clear(); sec.addAll((dersler + kitaplar).filter { it.id.isNotEmpty() }.map { it.id }) }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Delete, "Sil", Mv.sari, Mv.zemin) { sil = true } } }) {
        val hepsi = dersler + kitaplar
        if (hepsi.isEmpty()) Kagit(tikla = { ders = true }) { Baslik("Rafın boş", boy = 28, renk = Mv.murekkep); Yazi("Dokun, ilk dersini ekle.", 17, Mv.murekkep) }
        BoxWithConstraints { val en = (maxWidth - 32.dp) / 3; Column(verticalArrangement = Arrangement.spacedBy(20.dp)) { hepsi.chunked(3).forEachIndexed { r, l -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { l.forEachIndexed { k, b -> val s = b.id in sec; val bel = if (b.klasor) lib.libraryDocs().filter { (it.folderId ?: "") == b.id } else listOfNotNull(b.doc)
            Column(Modifier.width(en).gir(r).clip(RoundedCornerShape(14.dp)).combinedClickable(onLongClickLabel = "Seç", onLongClick = { if (b.id.isNotEmpty()) { if (s) sec.remove(b.id) else sec.add(b.id) } }) { if (sec.isNotEmpty()) { if (b.id.isNotEmpty()) { if (s) sec.remove(b.id) else sec.add(b.id) } } else if (b.klasor) nav.push(Screen.Folder(b.id.ifEmpty { null })) else b.doc?.let { openDoc(nav, it) } }.semantics { contentDescription = b.ad; selected = s }) {
                Box { Kapak(b.ad, en, en * 1.4f, yazi = if (b.ad.split(' ').maxOf { it.length } > 9) 15 else 18, sira = r * 3 + k); if (s) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).clip(CircleShape).background(MaviIsik), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Check, null, Modifier.size(17.dp), tint = Mv.zemin) } }
                Yazi(if (b.klasor) (if (bel.isEmpty()) "Boş" else "${bel.size} belge") else "%${(progressOf(lib, b.doc!!) * 100).toInt()}", 15, Mv.soluk, modifier = Modifier.padding(top = 8.dp), satir = 1) } } } } } }
        Spacer(Modifier.height(18.dp))
        val gunler = (6 downTo 0).map { lib.days[LocalDate.now().minusDays(it.toLong()).toString()]?.seconds ?: 0L }; val enCok = gunler.max().coerceAtLeast(1)
        lib.libraryDocs().filter { lib.state(it.id).lastOpened > 0 }.maxByOrNull { lib.state(it.id).lastOpened }?.let { d -> Liste { Satirlik("Son açılan", d.title, Icons.Rounded.History) { openDoc(nav, d) } }; Spacer(Modifier.height(12.dp)) }
        Kagit(Modifier.gir(4), tikla = { nav.push(Screen.Stats) }) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Yazi("Son 7 gün", 16, Mv.soluk, true); Baslik(sureYaz(gunler.sum()), boy = 32, renk = Mv.murekkep); Yazi("okudun", 16, Mv.murekkep) }
            val a = acilis(900); Cizim(134f, 90f, Modifier.width(134.dp), "Günlük okuma") { gunler.forEachIndexed { i, g -> val h = (4 + 82f * g / enCok) * a.value; drawRoundRect(if (i == 6) Mv.sari else Mv.bos, Offset(i * 20f, 90 - h), Size(14f, h), androidx.compose.ui.geometry.CornerRadius(7f)) } } } }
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
