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

/** Seçim başlığı: tümünü seç, sil. */
@Composable
private fun RowScope.SecimDugmeleri(sec: MutableList<String>, hepsi: List<String>, ek: @Composable () -> Unit = {}, sil: () -> Unit) { IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { if (sec.size == hepsi.size) sec.clear() else { sec.clear(); sec.addAll(hepsi) } }; Spacer(Modifier.width(8.dp)); ek(); IkonDugme(Icons.Rounded.Delete, "Sil", Mv.sari, Mv.zemin) { sil() } }
private fun MutableList<String>.degis(id: String) { if (id in this) remove(id) else add(id) }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Liste(ad: String, alt: String, sec: MutableList<String>, geri: () -> Unit, sag: @Composable RowScope.() -> Unit, ust: @Composable ColumnScope.() -> Unit = {}, ic: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    BackHandler(sec.isNotEmpty()) { sec.clear() }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().masa(), contentPadding = PaddingValues(24.dp, 0.dp, 24.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Column(Modifier.statusBarsPadding().padding(top = 14.dp)) { Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) { Baslik(if (sec.isEmpty()) ad else "${sec.size} seçili", Modifier.weight(1f), 36, satir = 2); if (sec.isEmpty()) IkonDugme(Icons.Rounded.Close, "Kapat", tikla = geri) else sag() }; Yazi(alt, 16, Mv.buzYazi); Spacer(Modifier.height(12.dp)); ust() } }
        ic(); item { Spacer(Modifier.navigationBarsPadding()) } }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Satir(id: String, sec: MutableList<String>, tikla: () -> Unit, ic: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (id in sec) Mv.vurguZemin else Mv.nav).combinedClickable(onLongClick = { sec.degis(id) }) { if (sec.isNotEmpty()) sec.degis(id) else tikla() }.semantics { selected = id in sec }.padding(18.dp, 14.dp), content = ic)

@Composable
fun KartlarEkrani(nav: Nav, docIds: List<String>, ad: String) {
    val lib by App.store.state.collectAsState(); val l = lib.cards.filter { docIds.isEmpty() || it.docId in docIds }.sortedByDescending { it.createdAt }; val sec = remember { mutableStateListOf<String>() }; val pool = remember { DocPool() }; DisposableEffect(Unit) { onDispose { pool.close() } }; var duz by remember { mutableStateOf<FlashCard?>(null) }
    Liste(ad, "${l.size} kart, uzun basınca seçilir", sec, { nav.pop() }, { SecimDugmeleri(sec, l.map { it.id }, { if (sec.size == 1) { IkonDugme(Icons.Rounded.Edit, "Düzenle") { duz = l.firstOrNull { it.id == sec[0] } }; Spacer(Modifier.width(8.dp)) } }) { val n = sec.size; App.store.kartSil(sec.toSet()); sec.clear(); App.toast("$n kart çöp kutusunda") } },
        { if (l.isNotEmpty()) { val b = Study.dueCards(lib, docIds.ifEmpty { null }, App.settings.value.dailyNew); val zor = l.filter { it.lapses > 0 || it.unknown > it.known }; Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme(if (b.isNotEmpty()) "Bugünkü ${b.size} kart" else "Karışık çalış", Modifier.weight(1f)) { nav.push(Screen.Session(b.ifEmpty { l.shuffled().take(20) }.map { it.id }, ad)) }; if (zor.isNotEmpty()) Dugme("Zorlananlar, ${zor.size}", Modifier.weight(1f), Mv.nav, Mv.murekkep) { nav.push(Screen.Session(zor.shuffled().map { it.id }, "Zorlananlar")) } } } }) {
        if (l.isEmpty()) item { Kagit { Baslik("Henüz kart yok", boy = 26, renk = Mv.murekkep); Yazi("Okuyucuda alttaki kart simgesine bas, formülün çevresini çiz.", 17, Mv.murekkep) } }
        items(l.size, { l[it].id }) { i -> val c = l[i]; Satir(c.id, sec, { if (c.docId in lib.docs) nav.openReader(c.docId, c.page) else duz = c }) { Yazi(kisaDers(kartDersi(lib, c)) + when { c.state == 0 -> ", yeni"; c.due <= System.currentTimeMillis() -> ", tekrar zamanı"; else -> ", ${Fsrs.span(c.due - System.currentTimeMillis())} sonra" }, 15, Mv.soluk, true); Baslik(c.title, boy = 22, renk = Mv.murekkep); Spacer(Modifier.height(8.dp)); if (c.back.isNotBlank()) Fosforlu(c.back, 17, satir = 3) else CardImage(pool, c, 800, Modifier.fillMaxWidth().heightIn(max = 160.dp)) } } }
    duz?.let { c -> if (c.back.isNotBlank()) KartDialog(c.title, c.back, { duz = null }) { a, b -> App.store.update { s -> s.copy(cards = s.cards.map { if (it.id == c.id) it.copy(title = a, back = b) else it }) }; duz = null; sec.clear() } else TextInputDialog("Kartın sorusu", c.title, onDismiss = { duz = null }) { t -> App.store.update { s -> s.copy(cards = s.cards.map { if (it.id == c.id) it.copy(title = t.trim()) else it }) }; duz = null; sec.clear() } }
}

@Composable
fun KelimeEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val sec = remember { mutableStateListOf<String>() }; var q by remember { mutableStateOf("") }; var ac by remember { mutableStateOf<SavedWord?>(null) }; var ara by remember { mutableStateOf<String?>(null) }; val l = lib.words.filter { q.isBlank() || sade(it.word).contains(sade(q.trim())) || sade(it.meaning).contains(sade(q.trim())) }
    Liste("Kelimelerim", "${lib.words.size} kelime", sec, { nav.pop() }, { SecimDugmeleri(sec, l.map { it.word }) { val n = sec.size; App.store.kelimeSil(sec.toSet()); sec.clear(); App.toast("$n kelime çöp kutusunda") } }, { OutlinedTextField(q, { q = it }, singleLine = true, label = { Text("Ara ya da yeni kelime yaz") }, trailingIcon = { if (q.isNotBlank()) TextButton({ ara = q }) { Text("Sözlük") } }, modifier = Modifier.fillMaxWidth()) }) {
        if (lib.words.isEmpty()) item { Kagit { Baslik("Listen boş", boy = 26, renk = Mv.murekkep); Yazi("Okurken bir kelimeye uzun bas, Sözlük'e dokun, yıldızla kaydet.", 17, Mv.murekkep) } }
        items(l.size, { l[it].word }) { i -> val w = l[i]; Satir(w.word, sec, { ac = w }) { Baslik(w.word, boy = 24, renk = Mv.murekkep); Yazi(w.meaning, 16, Mv.murekkep, satir = 3); w.docId?.let { lib.docs[it]?.title }?.let { Yazi(it, 14, Mv.soluk, satir = 1) } } } }
    ac?.let { w -> com.nusha.okuyucu.ui.reader.DictSheet(w.word, w.docId ?: "") { ac = null } }; ara?.let { w -> com.nusha.okuyucu.ui.reader.DictSheet(w, "") { ara = null } }
}

@Composable
fun YanlisEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val sec = remember { mutableStateListOf<String>() }; val l = lib.wrongs.sortedBy { it.due }; val b = Study.dueWrongs(lib); val sl = Ek.yanlis.sortedBy { it.due }; val sb = Yanlislar.bugunku(sl)
    Liste("Yanlış defteri", "1, 3 ve 7 gün sonra yine sorulur. Üçünde de bilirsen düşer.", sec, { nav.pop() }, { SecimDugmeleri(sec, sl.map { it.id } + l.map { it.id }) { val n = sec.size; Ek.yanlisSil(sec.toSet()); App.store.yanlisSil(sec.toSet()); sec.clear(); App.toast("$n soru çöp kutusunda") } }, { if (sl.isNotEmpty()) { Dugme(if (sb.isEmpty()) "Bugün soru yok, hepsini sor" else "Bugünkü ${sb.size} soruyu sor", Modifier.fillMaxWidth()) { val t = Test("y-" + Store.newId(), "Yanlışların", System.currentTimeMillis(), sb.ifEmpty { sl }.take(20).map { it.soru }.map { q -> val s = q.sik.shuffled(); q.copy(sik = s, dogru = s.indexOf(q.sik[q.dogru])) }); Ek.testEkle(t); nav.push(Screen.Deneme(t.id)) }; if (l.isNotEmpty()) Spacer(Modifier.height(10.dp)) }
        if (l.isNotEmpty()) { Dugme(if (b.isEmpty()) "Sayfa soruları, ${l.size}" else "Bugünkü ${b.size} sayfa sorusu", Modifier.fillMaxWidth(), if (sl.isEmpty()) Mv.sari else Mv.nav, if (sl.isEmpty()) Mv.zemin else Mv.murekkep) { nav.push(Screen.Mock(b.ifEmpty { l }.map { "${it.docId}:${it.page}" }, 0, "Yanlış defteri", true)) } } }) {
        if (l.isEmpty() && sl.isEmpty()) item { Kagit { Baslik("Defter boş", boy = 26, renk = Mv.murekkep); Yazi("Denemede bilemediklerin burada birikir.", 17, Mv.murekkep) } }
        items(sl.size, { "s" + sl[it].id }) { i -> val w = sl[i]; var ac by remember(w.id) { mutableStateOf(false) }; Satir(w.id, sec, { ac = !ac }) { Yazi(w.soru.soru, 18, Mv.murekkep, true, satir = if (ac) 20 else 3); if (ac) { Spacer(Modifier.height(6.dp)); Fosforlu(w.soru.sik.getOrElse(w.soru.dogru) { "" }, 17); if (w.soru.neden.isNotBlank()) Yazi(w.soru.neden, 16, Mv.murekkep) }; Yazi("${w.ders.ifBlank { "Karma" }}, ${w.kez} kez yanlış", 15, Mv.soluk, satir = 1); Yazi(if (w.due <= Study.today()) "Bugün sorulacak" else Study.dayLabel(w.due), 15, if (w.due <= Study.today()) Mv.kiremit else Mv.murekkep, true) } }
        items(l.size, { l[it].id }) { i -> val w = l[i]; Satir(w.id, sec, { nav.openReader(w.docId, w.page) }) { Yazi(w.label, 18, Mv.murekkep, true, satir = 3); Yazi("${lib.docs[w.docId]?.title ?: ""}, sayfa ${w.page + 1}", 15, Mv.soluk, satir = 1); Yazi(if (w.due <= Study.today()) "Bugün sorulacak" else Study.dayLabel(w.due), 15, if (w.due <= Study.today()) Mv.kiremit else Mv.murekkep, true) } } }
}

/** Belge listelerinde altta çıkan seçim çubuğu. */
@Composable
fun BelgeSecimi(sec: MutableList<String>, hepsi: List<String>, ayrinti: (String) -> Unit) {
    BackHandler(sec.isNotEmpty()) { sec.clear() }; val lib by App.store.state.collectAsState(); var sil by remember { mutableStateOf(false) }; var tasi by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { if (sec.isNotEmpty()) Row(Modifier.fillMaxWidth().background(Mv.koyu).navigationBarsPadding().padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Yazi("${sec.size} seçili", 18, kalin = true, modifier = Modifier.weight(1f)); IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { sec.clear(); sec.addAll(hepsi) }; IkonDugme(Icons.Rounded.DriveFileMove, "Derse taşı") { tasi = true }; if (sec.size == 1) IkonDugme(Icons.Rounded.MoreHoriz, "Diğer işlemler") { val id = sec[0]; sec.clear(); ayrinti(id) }; IkonDugme(Icons.Rounded.Delete, "Sil", Mv.sari, Mv.zemin) { sil = true } } }
    if (sil) ConfirmDialog("${sec.size} belge silinsin mi?", "30 gün çöp kutusunda bekler. Notların, çizimlerin ve kartların durur.", "Sil", true, onDismiss = { sil = false }) { sec.toList().forEach { App.store.removeFromLibrary(it, false) }; sec.clear(); sil = false }
    if (tasi) AlertDialog({ tasi = false }, title = { Baslik("Hangi derse?", boy = 26) }, text = { Column(Modifier.verticalScroll(rememberScrollState())) { (lib.folders.map { it.id as String? to it.name } + (null to "Klasörsüz")).forEach { (id, ad) -> Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { sec.toList().forEach { d -> App.store.updateDoc(d) { it.copy(folderId = id, category = Category.COURSE) } }; sec.clear(); tasi = false }, contentAlignment = Alignment.CenterStart) { Yazi(ad, 18) } } } }, confirmButton = { TextButton({ tasi = false }) { Text("Vazgeç") } })
}
