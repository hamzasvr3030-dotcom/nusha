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

// ============================ Tekrar ============================
private sealed interface Soruluk { data class K(val id: String) : Soruluk; data class F(val f: Formul) : Soruluk }

/** Sınava kadar her gün aynı üç formül; ders en yakın sınavın dersi. */
fun gununFormulleri(s: LibraryState, gun: LocalDate = LocalDate.now()): List<Formul> {
    val ders = Okul.sinavlar(s, gun.atStartOfDay()).firstNotNullOfOrNull { Formuller.dersBul(it.ders) } ?: return emptyList()
    val l = Formuller.hepsi(ders); if (l.isEmpty()) return emptyList(); val b = ((gun.toEpochDay() * 3) % l.size).toInt()
    return (0 until minOf(3, l.size)).map { l[(b + it) % l.size] }
}

@Composable
fun TekrarEkrani(nav: Nav) {
    val lib0 = remember { App.store.state.value }; val kart = remember { bugunkuKartlar(lib0, App.settings.value) }
    val formul = remember { if (Ek.formulGun == LocalDate.now().toString()) emptyList() else gununFormulleri(lib0) }
    Oturum(nav, kart, formul, null)
}
@Composable
fun OturumEkrani(nav: Nav, ids: List<String>, ad: String) { val l = remember { val s = App.store.state.value; ids.mapNotNull { id -> s.cards.firstOrNull { it.id == id } } }; Oturum(nav, l, emptyList(), ad) }

@Composable
private fun Oturum(nav: Nav, kartlar: List<FlashCard>, formuller: List<Formul>, ad: String?) {
    val lib by App.store.state.collectAsState(); val pool = remember { DocPool() }; DisposableEffect(Unit) { onDispose { pool.close() } }
    val sira = remember { mutableStateListOf<Soruluk>().apply { addAll(kartlar.map { Soruluk.K(it.id) }); addAll(formuller.map { Soruluk.F(it) }) } }
    val toplam = remember { sira.size }; var biten by remember { mutableIntStateOf(0) }; var acik by remember { mutableStateOf(false) }; var adim by remember { mutableIntStateOf(0) }; val titre = rememberHaptic()
    val x = sira.firstOrNull(); val k = (x as? Soruluk.K)?.let { a -> lib.cards.firstOrNull { it.id == a.id } }; val f = (x as? Soruluk.F)?.f
    if (x is Soruluk.K && k == null) LaunchedEffect(x) { sira.removeAt(0); biten++ }
    fun puan(p: Int) { titre(); acik = false; adim++
        if (k != null) { val y = Fsrs.review(k, p); App.store.update { Study.rate(it, k.id, p) }; sira.removeAt(0); if (y.due <= Study.endOfToday() && y.due - System.currentTimeMillis() < 30 * 60_000L) sira.add(Soruluk.K(k.id)) else biten++ }
        else if (f != null) { sira.removeAt(0); if (p == 1) sira.add(Soruluk.F(f)) else { biten++; if (sira.none { it is Soruluk.F }) Ek.formulSoruldu() } } }
    Sayfa(ad?.let(::kisaDers) ?: "Tekrar", boy = if (ad == null) 42 else 34, cubuk = ad == null, sag = { if (toplam > 0) Yazi("${(biten + 1).coerceAtMost(toplam)} / $toplam", 18, kalin = true); if (ad != null) { Spacer(Modifier.width(10.dp)); IkonDugme(Icons.Rounded.Close, "Kapat") { nav.pop() } } }) {
        val ders = k?.let { kartDersi(lib, it) } ?: f?.ders ?: ""
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Box(Modifier.matchParentSize().padding(start = 12.dp).rotate(4f).background(Mv.buz))
            Column(Modifier.fillMaxWidth().gir(0, adim).heightIn(min = 410.dp).background(Color.White).clickable(enabled = x != null) { acik = !acik }.padding(28.dp), verticalArrangement = Arrangement.SpaceBetween) {
                if (x == null) { KagitYigini(Modifier.width(150.dp)); Spacer(Modifier.height(20.dp)); Column { Baslik(if (toplam > 0) "Bugünlük bitti" else if (lib.cards.isEmpty()) "Henüz kartın yok" else "Bugün kart yok", boy = 30, renk = Mv.murekkep); Yazi(if (lib.cards.isEmpty()) "Okuyucuda alttaki kart simgesine bas, formülün çevresini çiz." else lib.cards.filter { it.state != 0 && it.due > System.currentTimeMillis() }.minOfOrNull { it.due }?.let { "Sıradaki kart ${Fsrs.span(it - System.currentTimeMillis())} sonra." } ?: "Yenileri yarın gelir.", 18, Mv.murekkep) } }
                else { DersCizimi(ders, Modifier.fillMaxWidth(if (acik) .5f else .92f)); Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Yazi(kisaDers(ders), 15, Mv.soluk, true); Baslik(k?.title ?: f!!.ad, boy = 28, renk = Mv.murekkep)
                        if (acik) { if (k != null && k.back.isBlank()) CardImage(pool, k, 900, Modifier.fillMaxWidth().border(3.dp, Mv.fosfor)) else Fosforlu(k?.back ?: f!!.yazi, 21, true); if (f != null && f.not.isNotBlank()) Yazi(f.not, 16, Mv.murekkep) } } } }
        }
        Spacer(Modifier.height(26.dp))
        if (x != null) { if (!acik) Dugme("Cevabı aç", Modifier.fillMaxWidth(), boy = 60) { acik = true }
            else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Dugme("Unuttum", Modifier.weight(1f), Mv.nav, Color.White, 60) { puan(1) }; Dugme("Bildim", Modifier.weight(1f), Color.White, boy = 60) { puan(3) }; Dugme("Kolay", Modifier.weight(1f), boy = 60) { puan(4) } }
            Spacer(Modifier.height(10.dp)); Yazi(if (k == null) "Finale kadar her gün üç formül sorulur" else if (acik) "Bildim dersen ${Fsrs.preview(k, 3)} sonra yine sorulur" else "Aklından söyle, sonra aç", 16, Mv.buzYazi)
            if (k != null && k.docId in lib.docs && acik) Box(Modifier.heightIn(min = 48.dp).clickable { nav.openReader(k.docId, k.page) }, contentAlignment = Alignment.CenterStart) { Yazi("Sayfa ${k.page + 1}'de gör", 17, Mv.sari, true) } }
        else if (ad != null) Dugme("Bitir", Modifier.fillMaxWidth()) { nav.pop() }
        if (ad == null) { Spacer(Modifier.height(24.dp)); val y = Study.dueWrongs(lib)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SatirKart("Bana anlat", "Konuyu sesli anlat, eksiğini söylesin") { nav.push(Screen.Anlat()) }
                SatirKart("Formüller", "Derslerin temel bağıntıları") { nav.push(Screen.Formul) }
                SatirKart("Tüm kartlar", "Düzenle, seç, sil", sag = "${lib.cards.size}") { nav.push(Screen.Cards(emptyList(), "Tüm kartlar")) }
                val ys = y.size + Yanlislar.bugunku(Ek.yanlis).size; SatirKart("Yanlış defteri", if (ys == 0) "Bugün soru yok" else "Bugün $ys soru", sag = "${lib.wrongs.size + Ek.yanlis.size}") { nav.push(Screen.WrongBook) }
                SatirKart("İşaretli sayfalar", "Çıkmış soru, önemli, formül") { nav.push(Screen.Review(lib.libraryDocs().map { it.id }, "Tüm belgeler", setOf("cikmis", "sinav", "onemli", "formul"))) }
                SatirKart("Kelimelerim", "Çevirilerden kaydettiklerin", sag = "${lib.words.size}") { nav.push(Screen.Words) } } }
    }
}

// ============================ Formüller ============================
@Composable
fun FormulCizimi(f: Formul, modifier: Modifier = Modifier) { val t = dongu(3000); val s = dongu(2400, true); val k = Stroke(3f, cap = StrokeCap.Round); val e = PathEffect.dashPathEffect(floatArrayOf(9f, 8f), -t.value * 68)
    when (f.ad) { "Reynolds sayısı" -> Cizim(110f, 70f, modifier) { drawPath(yol("M0 12H110M0 58H110"), Mv.murekkep, style = k); drawPath(yol("M4 26H106M4 44H106"), Mv.zemin, style = Stroke(3f, pathEffect = e)) }
        "Bernoulli" -> Cizim(110f, 70f, modifier) { val y = yol("M0 58C40 58 50 14 110 14"); drawPath(y, Mv.murekkep, style = k); val o = PathMeasure().apply { setPath(y, false) }; drawCircle(Mv.kiremit, 7f, o.getPosition(o.length * (.25f + .4f * s.value)) - Offset(0f, 9f)) }
        else -> DersCizimi(f.ders, modifier) } }
fun sayi(x: Double): String = java.text.NumberFormat.getNumberInstance(TRL).apply { maximumFractionDigits = if (x < 100) 3 else if (x < 10_000) 1 else 0 }.format(x)
/** Çevirici: ad, taban birim, en az, en çok, adım, sonuçlar. */
private class Cevirici(val ad: String, val birim: String, val az: Float, val cok: Float, val adim: Float, val ilk: Float, val s: List<Pair<String, (Double) -> Double>>)
private val ceviriciler = listOf(
    Cevirici("Basınç", "bar", .5f, 20f, .5f, 1f, listOf("Pa" to { b -> b * 100_000 }, "psi" to { b -> b * 14.503774 }, "mSS" to { b -> b * 10.197162 })),
    Cevirici("Sıcaklık", "°C", -40f, 400f, 5f, 20f, listOf("K" to { b -> b + 273.15 }, "°F" to { b -> b * 1.8 + 32 }, "°R" to { b -> (b + 273.15) * 1.8 })),
    Cevirici("Güç", "kW", 1f, 200f, 1f, 24f, listOf("kcal/h" to { b -> b * 859.8452 }, "BG" to { b -> b * 1.3596216 }, "BTU/h" to { b -> b * 3412.142 })),
    Cevirici("Tork", "Nm", 1f, 200f, 1f, 10f, listOf("kgf·cm" to { b -> b * 10.197162 }, "lbf·ft" to { b -> b * .7375621 }, "N·mm" to { b -> b * 1000 })))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FormulEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val dersler = Formuller.dersler
    var ders by rememberSaveable { mutableStateOf(Okul.sinavlar(lib).firstNotNullOfOrNull { Formuller.dersBul(it.ders) } ?: dersler.first()) }; val sec = remember { mutableStateListOf<String>() }; var ekle by remember { mutableStateOf<Formul?>(null) }; var geri by remember { mutableStateOf<(() -> Unit)?>(null) }
    BackHandler(sec.isNotEmpty()) { sec.clear() }; val l = Formuller.hepsi(ders)
    LaunchedEffect(geri) { if (geri != null) { delay(6000); geri = null } }
    fun degis(id: String) { if (id in sec) sec.remove(id) else sec.add(id) }
    Sayfa(if (sec.isEmpty()) "Formüller" else "${sec.size} seçili", ders, 40, cubuk = false, sag = {
        if (sec.isEmpty()) IkonDugme(Icons.Rounded.Add, "Formül ekle", Mv.sari, Mv.murekkep, 50, 12) { ekle = Formul("", ders, "", "") }
        else { IkonDugme(Icons.Rounded.DoneAll, "Tümünü seç") { sec.clear(); sec.addAll(l.map { it.id }) }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Style, "Karta çevir") { val n = App.store.state.value; val y = l.filter { it.id in sec }.filter { f -> n.cards.none { it.title == f.ad && it.back == f.yazi } }.map { FlashCard(Store.newId(), "", 0, FloatArray(0), it.ad, System.currentTimeMillis(), back = it.yazi) }; App.store.update { it.copy(cards = it.cards + y) }; App.toast("${y.size} kart eklendi"); sec.clear() }; Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Delete, "Sil", Mv.sari, Mv.murekkep) { geri = Ek.formulSil(sec.toSet()); sec.clear() } } }) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { dersler.forEach { d -> Rozet(d, if (d == ders) Mv.sari else Mv.nav, if (d == ders) Mv.murekkep else Color.White) { ders = d; sec.clear() } } }
        if (geri != null) Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).background(Mv.nav).padding(16.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) { Yazi("Silindi", modifier = Modifier.weight(1f)); Rozet("Geri al") { geri?.invoke(); geri = null } }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            l.forEachIndexed { i, f -> val s = f.id in sec
                Row(Modifier.fillMaxWidth().gir(i.coerceAtMost(6), ders).heightIn(min = 118.dp).background(if (s) Mv.sari else Color.White).combinedClickable(onLongClick = { degis(f.id) }) { if (sec.isNotEmpty()) degis(f.id) else if (!f.hazir) ekle = f }.padding(18.dp, 14.dp).semantics { selected = s }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) { Yazi(f.ad, 16, Mv.soluk, true); Baslik(f.yazi, boy = if (f.yazi.length > 24) 21 else 25, renk = Mv.murekkep); if (f.not.isNotBlank()) Yazi(f.not, 15, Mv.murekkep) }
                    if (i < 3) FormulCizimi(f, Modifier.padding(start = 8.dp).width(96.dp)) } }
            if (l.isEmpty()) Kagit(tikla = { ekle = Formul("", ders, "", "") }) { Baslik("Formül yok", boy = 26, renk = Mv.murekkep); Yazi("Dokun, ilkini ekle.", 17, Mv.murekkep) }
            var cv by rememberSaveable { mutableIntStateOf(0) }; val c = ceviriciler[cv]; var b by rememberSaveable(cv) { mutableFloatStateOf(c.ilk) }
            Kagit(renk = Mv.sari) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f).heightIn(min = 48.dp).clickable { cv = (cv + 1) % ceviriciler.size }, contentAlignment = Alignment.CenterStart) { Yazi("${c.ad} çevirici", 18, Mv.murekkep, true) }; Yazi("${sayi(b.toDouble())} ${c.birim}", 20, Mv.murekkep, true) }
                Slider(b, { b = Math.round(it / c.adim) * c.adim }, valueRange = c.az..c.cok, colors = SliderDefaults.colors(thumbColor = Mv.murekkep, activeTrackColor = Mv.murekkep, inactiveTrackColor = Mv.murekkep.copy(alpha = .25f)), modifier = Modifier.semantics { contentDescription = c.birim })
                Row { c.s.forEach { (ad, h) -> Column(Modifier.weight(1f)) { Yazi(sayi(h(b.toDouble())), 19, Mv.murekkep, true, satir = 1); Yazi(ad, 15, Mv.murekkep) } } }
                Yazi("Başka birim için ada dokun", 15, Color(0xFF6B5200), modifier = Modifier.padding(top = 6.dp)) }
            Yazi("Finale kadar her gün 3 formül sorar", 16, Mv.buzYazi) }
    }
    ekle?.let { f -> FormulDialog(f, { ekle = null }) { Ek.formulEkle(it); ders = it.ders; ekle = null } }
}

@Composable
fun FormulDialog(f: Formul, kapat: () -> Unit, kaydet: (Formul) -> Unit) {
    var a by remember { mutableStateOf(f.ad) }; var y by remember { mutableStateOf(f.yazi) }; var n by remember { mutableStateOf(f.not) }
    AlertDialog(kapat, title = { Baslik(if (f.id.isEmpty()) "Formül ekle" else "Formülü düzenle", boy = 26) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(a, { a = it }, label = { Text("Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth()); OutlinedTextField(y, { y = it }, label = { Text("Formül") }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) { "ρμσετηλπθωαΔΣ√∫²³₁₂·∞≤≥°".forEach { c -> Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Mv.zemin).clickable { y += c }, contentAlignment = Alignment.Center) { Yazi("$c", 19) } } }
        OutlinedTextField(n, { n = it }, label = { Text("Not") }, singleLine = true, modifier = Modifier.fillMaxWidth()) } },
        confirmButton = { TextButton({ kaydet(f.copy(id = f.id.ifEmpty { Store.newId() }, ad = a.trim(), yazi = y.trim(), not = n.trim())) }, enabled = a.isNotBlank() && y.isNotBlank()) { Text("Kaydet") } }, dismissButton = { TextButton(kapat) { Text("Vazgeç") } })
}

// ============================ Belgeye sor ============================
data class Konusma(val soru: String, val cevap: Yapay.Cevap?, val hata: String? = null)
object Sohbet { val l = mutableStateMapOf<String, List<Konusma>>() }

@Composable
fun SorEkrani(nav: Nav, docId: String?) {
    val lib by App.store.state.collectAsState(); val kapsam = rememberCoroutineScope(); val kok = nav.stack.size == 1
    var secili by rememberSaveable { mutableStateOf(docId ?: lib.libraryDocs().filter { lib.state(it.id).lastOpened > 0 }.maxByOrNull { lib.state(it.id).lastOpened }?.id) }
    var secim by remember { mutableStateOf(false) }; var s by rememberSaveable { mutableStateOf("") }; var is_ by remember { mutableStateOf<String?>(null) }; var kart by remember { mutableStateOf<Konusma?>(null) }
    val d = lib.docs[secili]; val l = Sohbet.l[secili].orEmpty(); val kay = rememberScrollState()
    LaunchedEffect(l.size, is_) { delay(60); kay.animateScrollTo(kay.maxValue) }
    fun yap(ad: String, soru: String, f: suspend (String) -> Yapay.Cevap) { val id = secili ?: return; if (is_ != null) return; is_ = ad; kapsam.launch { val c = runCatching { f(id) }; Sohbet.l[id] = Sohbet.l[id].orEmpty() + Konusma(soru, c.getOrNull(), c.exceptionOrNull()?.let { (it as? Yapay.Hata)?.message ?: "Bir şey ters gitti, yine dene" }); is_ = null } }
    fun gonder() { val q = s.trim(); if (q.length < 3) return; s = ""; yap("Belgeye bakılıyor", q) { Yapay.sor(it, q) } }
    Column(Modifier.fillMaxSize().masa().statusBarsPadding().navigationBarsPadding().imePadding().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = if (kok && !WindowInsets.isImeAcik()) 84.dp else 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Baslik("Belgeye sor", boy = 34); Row(Modifier.heightIn(min = 40.dp).clickable { secim = true }, verticalAlignment = Alignment.CenterVertically) { Yazi(d?.title ?: "Belge seç", 16, Mv.buzYazi, satir = 1, modifier = Modifier.weight(1f, false)); Icon(Icons.Rounded.ExpandMore, "Belge değiştir", tint = Mv.sari) } }
            if (!kok) IkonDugme(Icons.Rounded.Close, "Kapat") { nav.pop() } }
        Column(Modifier.weight(1f).verticalScroll(kay).padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (l.isEmpty() && is_ == null) Kagit(Modifier.fillMaxWidth(.92f).gir(), ic = 22) { DersCizimi("${lib.folders.firstOrNull { it.id == d?.folderId }?.name ?: ""} ${d?.title ?: ""}", Modifier.width(190.dp)); Spacer(Modifier.height(14.dp)); Baslik(if (d == null) "Önce bir belge seç" else "Bu belgeye ne sormak istersin?", boy = 25, renk = Mv.murekkep)
                Yazi(if (Yapay.acik) "Yanıt yalnızca belgeden gelir, sayfasını da gösterir." else "Yapay zekâ kapalı. Şimdilik sorunun geçtiği yeri belgede bulur. Açmak için Ayarlar'a Gemini anahtarı ekle.", 17, Mv.murekkep); if (!Yapay.anahtarVar) { Spacer(Modifier.height(12.dp)); Cerceveli("Anahtar ekle") { nav.push(Screen.Settings) } } }
            l.forEach { k -> Box(Modifier.align(Alignment.End).widthIn(max = 280.dp).clip(RoundedCornerShape(14.dp, 14.dp, 2.dp, 14.dp)).background(Mv.sari).padding(18.dp, 14.dp)) { Yazi(k.soru, 18, Mv.murekkep) }
                Kagit(Modifier.fillMaxWidth(.93f).gir(0, k), ic = 22) { val c = k.cevap
                    if (c == null) Yazi(k.hata ?: "", 18, Mv.murekkep) else { if (!c.yapay) Yazi("Belgede geçen yer", 15, Mv.soluk, true); if (c.yapay) Yazi(c.metin, 18, Mv.murekkep) else Fosforlu(c.metin, 18); if (c.formul.isNotBlank()) { Spacer(Modifier.height(12.dp)); Baslik(c.formul, boy = if (c.formul.length > 20) 24 else 32, renk = Mv.murekkep) }
                        if (c.sayfa >= 0 && d != null) { Spacer(Modifier.height(14.dp)); Cerceveli("Sayfa ${c.sayfa + 1}'de gör") { nav.openReader(d.id, c.sayfa.coerceAtMost((d.pageCount - 1).coerceAtLeast(0))) } } } } }
            is_?.let { t -> val n = dongu(900, true); Kagit(Modifier.fillMaxWidth(.7f), ic = 22) { Yazi(t, 17, Mv.murekkep, true); Spacer(Modifier.height(10.dp)); Cizim(160f, 14f, Modifier.width(160.dp)) { drawRect(Mv.cizgi, size = Size(160f, 8f)); drawRect(Mv.zemin, Offset(n.value * 110, 0f), Size(50f, 8f)) } } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { val son = l.lastOrNull { it.cevap != null }
            Dugme("Karta çevir", Modifier.weight(1f), Mv.nav, Color.White, 52) { if (son == null) App.toast("Önce bir soru sor") else kart = son }
            Dugme("Test yap", Modifier.weight(1f), Mv.nav, Color.White, 52) { val b = d ?: return@Dugme; if (is_ == null) { is_ = "10 soru yazılıyor"; kapsam.launch { runCatching { if (Yapay.acik) Yapay.test(listOf(b), 10) else boslukTesti(listOf(b), 10) }.onSuccess { q -> val t = Test(Store.newId(), b.title, System.currentTimeMillis(), q); Ek.testEkle(t); nav.push(Screen.Deneme(t.id)) }.onFailure { App.toast((it as? Yapay.Hata)?.message ?: "Test hazırlanamadı") }; is_ = null } } }
            Dugme("Özetle", Modifier.weight(1f), Mv.nav, Color.White, 52) { if (!Yapay.acik) App.toast("Özet için Gemini anahtarı gerekir") else yap("Özetleniyor", "Kaldığım yeri özetle") { Yapay.ozet(it) } } }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(vertical = 14.dp)) { if (s.isEmpty()) Yazi("Sorunu yaz", 18, Mv.soluk); BasicTextField(s, { s = it }, Modifier.fillMaxWidth().semantics { contentDescription = "Sorunu yaz" }, textStyle = TextStyle(Mv.murekkep, 18.sp, fontFamily = Plex), maxLines = 4, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { gonder() }), cursorBrush = SolidColor(Mv.zemin)) }
            IkonDugme(Icons.Rounded.ArrowUpward, "Gönder", Mv.sari, Mv.murekkep, 48, 12) { gonder() } }
    }
    if (secim) BelgeSec(lib, { secim = false }) { secili = it; secim = false }
    kart?.let { k -> KartDialog(k.soru, k.cevap!!.let { c -> if (c.formul.isNotBlank()) "${c.formul}\n${c.metin}" else c.metin }, { kart = null }) { a, b -> val c = FlashCard(Store.newId(), secili ?: "", k.cevap.sayfa.coerceAtLeast(0), FloatArray(0), a, System.currentTimeMillis(), back = b); App.store.update { it.copy(cards = it.cards + c) }; kart = null; App.toast("Kart eklendi") } }
}
@Composable private fun WindowInsets.Companion.isImeAcik() = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
@Composable fun Cerceveli(t: String, tikla: () -> Unit) = Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).border(2.dp, Mv.zemin, RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = tikla).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { Yazi(t, 16, Mv.zemin, true) }
@Composable fun KartDialog(on: String, arka: String, kapat: () -> Unit, kaydet: (String, String) -> Unit) { var a by remember { mutableStateOf(on) }; var b by remember { mutableStateOf(arka) }
    AlertDialog(kapat, title = { Baslik("Karta çevir", boy = 26) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(a, { a = it }, label = { Text("Soru") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(b, { b = it }, label = { Text("Cevap") }, maxLines = 6, modifier = Modifier.fillMaxWidth()) } }, confirmButton = { TextButton({ kaydet(a.trim(), b.trim()) }, enabled = a.isNotBlank() && b.isNotBlank()) { Text("Kaydet") } }, dismissButton = { TextButton(kapat) { Text("Vazgeç") } }) }
@Composable fun BelgeSec(lib: LibraryState, kapat: () -> Unit, sec: (String) -> Unit) { var q by remember { mutableStateOf("") }; val l = lib.libraryDocs().filter { sade(it.title).contains(sade(q)) }.sortedByDescending { lib.state(it.id).lastOpened }
    AlertDialog(kapat, title = { Baslik("Belge seç", boy = 26) }, text = { Column { OutlinedTextField(q, { q = it }, label = { Text("Ara") }, singleLine = true, modifier = Modifier.fillMaxWidth()); androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 360.dp)) { items(l.size) { i -> Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { sec(l[i].id) }.padding(vertical = 8.dp)) { Yazi(l[i].title, 17, satir = 2); lib.folders.firstOrNull { it.id == l[i].folderId }?.let { Yazi(it.name, 14, Mv.buz) } } } }; if (l.isEmpty()) Yazi("Belge yok", modifier = Modifier.padding(top = 12.dp)) } }, confirmButton = { TextButton(kapat) { Text("Kapat") } }) }
