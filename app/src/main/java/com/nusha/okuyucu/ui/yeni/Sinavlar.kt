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

private fun tarih(d: LocalDate) = "${d.dayOfMonth} ${Study.months[d.monthValue - 1]}"
fun saat(t: LocalDateTime) = "%02d.%02d".format(t.hour, t.minute)
/** Okul takvimindeki sınavın plan ekranı kimliği. */
fun planId(s: Sinav, lib: LibraryState): String = lib.exams.firstOrNull { it.folderId == s.folderId && it.day == s.at.toLocalDate().toEpochDay() }?.id ?: "okul:${s.ders}:${s.tur}"
fun planSinavi(id: String, lib: LibraryState): Exam? = lib.exams.firstOrNull { it.id == id } ?: Okul.sinavlar(lib).firstOrNull { "okul:${it.ders}:${it.tur}" == id }?.let { Exam(id, it.folderId, it.ders, it.at.toLocalDate().toEpochDay(), it.tur) }
/** Derste okunmamış sayfa sayısı. */
fun kalanSayfa(lib: LibraryState, f: String?): Int = if (f == null) 0 else Study.courseDocs(lib, f).sumOf { d -> val st = lib.state(d.id); if (st.finished) 0 else (d.pageCount - if (st.lastOpened > 0) st.page + 1 else 0).coerceAtLeast(0) }
/** Son iki gün deneme ve yanlışlara ayrılır. */
fun gunlukPay(kalan: Int, gun: Int): Int { val g = (gun - 2).coerceAtLeast(1); return (kalan + g - 1) / g }

@Composable
fun SinavEkrani(nav: Nav) {
    val lib by App.store.state.collectAsState(); val l = remember(lib) { Okul.sinavlar(lib) }; var i by rememberSaveable { mutableIntStateOf(0) }; var ekle by remember { mutableStateOf(false) }; var deneme by remember { mutableStateOf(false) }; var duz by remember { mutableStateOf<Exam?>(null) }
    LaunchedEffect(Unit) { Okul.yenile() }
    val x = l.getOrNull(i.coerceIn(0, (l.size - 1).coerceAtLeast(0))); val gun = x?.gun()?.toInt() ?: 0
    Sayfa("Sınav modu", x?.ders, 40, sag = { if (x != null) Rozet(when (gun) { 0 -> "Bugün"; 1 -> "Yarın"; else -> "$gun gün" }) else IkonDugme(Icons.Rounded.Add, "Sınav ekle", Mv.sari, Mv.murekkep, 50, 12) { ekle = true } }) {
        if (x == null) Kagit(tikla = { ekle = true }) { Baslik("Yaklaşan sınav yok", boy = 28, renk = Mv.murekkep); Yazi("Dokun, sınavını ekle. Kalan sayfayı günlere böler.", 17, Mv.murekkep) }
        else {
            val kalan0 = kalanSayfa(lib, x.folderId); var kalan by rememberSaveable(x.ders, x.tur) { mutableFloatStateOf((if (kalan0 > 0) kalan0 else 120).toFloat()) }; val cok = maxOf(400, kalan0)
            Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) { Box(Modifier.matchParentSize().padding(start = 12.dp).rotate(3f).background(Mv.buz))
                Column(Modifier.fillMaxWidth().gir(0, x.ders).background(Color.White).padding(24.dp, 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Yazi("Günde", 18, Mv.murekkep, true); Baslik("${gunlukPay(kalan.toInt(), gun)}", boy = 82, renk = Mv.murekkep); Yazi("sayfa oku", 18, Mv.murekkep, true) }
                        val s = dongu(2500, true); Cizim(130f, 130f, Modifier.width(120.dp)) { translate(top = -7 * s.value) { drawRect(Mv.sari, Offset(24f, 8f), Size(82f, 22f)) }; listOf(18f to Mv.zemin, 24f to Mv.buz, 18f to Mv.kiremit, 24f to Mv.murekkep, 18f to Mv.nane).forEachIndexed { n, (a, r) -> drawRect(r, Offset(a, 34f + 18 * n), Size(88f, 14f)) } } }
                    Spacer(Modifier.height(12.dp)); Row { Yazi("Kalan sayfa", 17, Mv.murekkep, true, Modifier.weight(1f)); Yazi("${kalan.toInt()}", 17, Mv.murekkep, true) }
                    Slider(kalan, { kalan = it }, valueRange = 0f..cok.toFloat(), colors = SliderDefaults.colors(thumbColor = Mv.zemin, activeTrackColor = Mv.zemin, inactiveTrackColor = Mv.cizgi), modifier = Modifier.semantics { contentDescription = "Kalan sayfa" })
                    if (kalan0 == 0) Yazi(if (x.folderId == null) "Bu ders için kitaplıkta klasör yok, sayfayı sen ayarla" else "Bu dersin belgeleri bitti", 15, Mv.soluk) } }
            Spacer(Modifier.height(26.dp)); val g = x.at.toLocalDate(); val ids = Study.courseDocs(lib, x.folderId).map { it.id }.toSet(); val kart = if (x.folderId == null) 0 else Study.dueCards(lib, ids, App.settings.value.dailyNew).size
            val adim = listOfNotNull(Triple("Bugün", if (gun == 0) "Sınav günü" else listOfNotNull(if (kart > 0) "Kart $kart" else null, "${gunlukPay(kalan.toInt(), gun)} sayfa").joinToString(", "), Mv.sari), if (gun > 2) Triple(tarih(g.minusDays(2)), "Deneme sınavı", Color.White) else null, if (gun > 1) Triple(tarih(g.minusDays(1)), "Yalnız yanlışların", Color.White) else null, Triple(if (x.at.hour == 9 && x.salon.isBlank()) tarih(g) else "${tarih(g)} ${saat(x.at)}", x.tur + if (x.salon.isNotBlank()) ", salon ${x.salon}" else "", Mv.turuncu))
            Column(Modifier.padding(horizontal = 4.dp)) { adim.forEachIndexed { n, (a, b, r) -> Row(Modifier.fillMaxWidth().gir(n, x.ders).height(IntrinsicSize.Min).heightIn(min = 60.dp).clickable { when (n) { 0 -> if (kart > 0) nav.push(Screen.Session(Study.dueCards(lib, ids, App.settings.value.dailyNew).map { it.id }, x.ders)) else nav.push(Screen.ExamPlan(planId(x, lib))); adim.lastIndex -> nav.push(Screen.ExamPlan(planId(x, lib))); else -> if (b == "Deneme sınavı") deneme = true else nav.push(Screen.WrongBook) } }) {
                Canvas(Modifier.width(24.dp).fillMaxHeight()) { val c = Offset(size.width / 2, 20.dp.toPx()); if (n < adim.lastIndex) drawLine(Mv.buz, c, Offset(c.x, size.height), 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))); if (n > 0) drawLine(Mv.buz, Offset(c.x, 0f), c, 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))); drawCircle(r, 12.dp.toPx(), c) }
                Column(Modifier.padding(start = 18.dp, top = 6.dp, bottom = 6.dp)) { Yazi(a, 19, kalin = true); Yazi(b, 16, Mv.buzYazi) } } } }
            Spacer(Modifier.height(14.dp)) }
        Dugme("Şimdi deneme çöz", Modifier.fillMaxWidth(), if (x == null) Mv.nav else Mv.sari, if (x == null) Color.White else Mv.murekkep) { deneme = true }
        if (l.isNotEmpty()) { Spacer(Modifier.height(26.dp)); Row(verticalAlignment = Alignment.CenterVertically) { Baslik("Sınavlarım", Modifier.weight(1f), 26); IkonDugme(Icons.Rounded.Add, "Sınav ekle") { ekle = true } }; Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { l.forEachIndexed { n, s -> val e = lib.exams.firstOrNull { it.day == s.at.toLocalDate().toEpochDay() && it.folderId == s.folderId && it.kind == s.tur }
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).background(if (s === x) Mv.sari else Mv.nav).clickable { i = n }.padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) { val r = if (s === x) Mv.murekkep else Color.White; Column(Modifier.weight(1f)) { Yazi(s.ders, 17, r, true, satir = 1); Yazi("${tarih(s.at.toLocalDate())}, ${s.tur}", 15, if (s === x) Mv.murekkep else Mv.buz) }; Yazi("${s.gun()} gün", 17, r, true); if (e != null) { Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Edit, "Düzenle", Color.Transparent, r) { duz = e } } } } }
            Spacer(Modifier.height(16.dp)); Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { SatirKart("Gün gün plan", "Hangi gün hangi sayfalar, Rota'ya aktar") { x?.let { nav.push(Screen.ExamPlan(planId(it, lib))) } }; Ek.testler.firstOrNull { it.puan >= 0 }?.let { t -> SatirKart("Son deneme", t.ad, sag = "${t.puan} / ${t.sorular.size}") { nav.push(Screen.Deneme(t.id)) } }; SatirKart("Yanlış defteri", "1, 3 ve 7 gün sonra yine sorar", sag = "${lib.wrongs.size + Ek.yanlis.size}") { nav.push(Screen.WrongBook) } } }
    }
    if (ekle) ExamDialog(null) { ekle = false }; duz?.let { ExamDialog(it) { duz = null } }
    if (deneme) DenemeHazirla(nav, x) { deneme = false }
}

/** Formüllerden çevrimdışı deneme: ad → formül ya da formül → ad. */
fun formulTesti(l: List<Formul>, n: Int, r: kotlin.random.Random = kotlin.random.Random.Default): List<Soru> { val u = l.distinctBy { it.yazi }.distinctBy { it.ad }; if (u.size < 4) return emptyList()
    return u.shuffled(r).take(n).mapIndexed { i, f -> val y = u.filter { it !== f }.shuffled(r).take(3); val s = (y + f).shuffled(r); if (i % 2 == 0) Soru("${f.ad} hangisidir?", s.map { it.yazi }, s.indexOf(f), f.not.ifBlank { f.yazi }) else Soru("${f.yazi} neyin formülüdür?", s.map { it.ad }, s.indexOf(f), "${f.ad}. ${f.not}".trim()) } }

/** Yapay zekâ kapalıyken belgelerden boşluk doldurma. */
suspend fun boslukTesti(docs: List<DocEntry>, n: Int): List<Soru> { val s = docs.shuffled().take(6).map { it.id to Yapay.sayfalar(it.id) }; return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { Bosluk.uret(s, n) }.ifEmpty { throw Yapay.Hata("Belgede soru çıkacak kadar okunabilir yazı yok") } }

@Composable
private fun DenemeHazirla(nav: Nav, x: Sinav?, kapat: () -> Unit) {
    val lib by App.store.state.collectAsState(); val kapsam = rememberCoroutineScope(); var is_ by remember { mutableStateOf(false) }; var hata by remember { mutableStateOf("") }; var eski by remember { mutableStateOf(false) }
    val docs = Study.courseDocs(lib, x?.folderId).ifEmpty { lib.libraryDocs() }; val fd = x?.let { Formuller.dersBul(it.ders) }
    if (eski) { MockSetupDialog({ eski = false; kapat() }) { q, m, t -> kapat(); nav.push(Screen.Mock(q, m, t, false)) }; return }
    AlertDialog({ if (!is_) kapat() }, title = { Baslik("Deneme çöz", boy = 28) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { x?.let { Yazi(it.ders, 17, Mv.buzYazi) }
        if (is_) { Yazi("10 soru yazılıyor, yarım dakika sürebilir", 17); LinearProgressIndicator(Modifier.fillMaxWidth()) } else {
            SatirKart("Kendi notundan", "Yazı, fotoğraf ya da belge seç", renk = Mv.zemin) { kapat(); nav.push(Screen.SoruYap(ad = x?.ders ?: "")) }
            SatirKart("Ders notlarından", if (Yapay.acik) "Yapay zekâ 10 soru yazar" else "Boşluk doldurma, internetsiz", renk = Mv.zemin) { if (docs.isEmpty()) hata = "Bu derste belge yok." else { is_ = true; hata = ""; kapsam.launch { runCatching { if (Yapay.acik) Yapay.test(docs, 10) else boslukTesti(docs, 10) }.onSuccess { q -> val t = Test(Store.newId(), x?.ders ?: "Karma", System.currentTimeMillis(), q); Ek.testEkle(t); kapat(); nav.push(Screen.Deneme(t.id)) }.onFailure { hata = (it as? Yapay.Hata)?.message ?: "Test hazırlanamadı" }; is_ = false } } }
            SatirKart("Formüllerden", fd?.let { "$it, internetsiz" } ?: "Karışık dersler, internetsiz", renk = Mv.zemin) { val q = formulTesti(Formuller.hepsi(fd), 10).ifEmpty { formulTesti(Formuller.hepsi(), 10) }; val t = Test(Store.newId(), "${fd ?: "Karışık"} formülleri", System.currentTimeMillis(), q); Ek.testEkle(t); kapat(); nav.push(Screen.Deneme(t.id)) }
            SatirKart("Çıkmış sorulardan", "Etiketlediğin sayfalar", renk = Mv.zemin) { eski = true } }
        if (hata.isNotEmpty()) Yazi(hata, 16, Mv.seftali) } }, confirmButton = { TextButton(kapat, enabled = !is_) { Text("Kapat") } })
}

@Composable
fun DenemeEkrani(nav: Nav, id: String) {
    val t = Ek.testler.firstOrNull { it.id == id } ?: run { LaunchedEffect(Unit) { nav.pop() }; return }; val n = t.sorular.size; val titre = rememberHaptic(); val lib by App.store.state.collectAsState()
    val cevap = rememberSaveable(saver = androidx.compose.runtime.saveable.listSaver({ it.toList() }, { mutableStateListOf<Int>().apply { addAll(it) } })) { mutableStateListOf<Int>().apply { repeat(n) { add(-1) } } }
    var i by rememberSaveable { mutableIntStateOf(0) }; var bitti by rememberSaveable { mutableStateOf(false) }; val bas = rememberSaveable { System.currentTimeMillis() }; var simdi by remember { mutableLongStateOf(System.currentTimeMillis()) }; val sure = n * 120L; val kalan = (sure - (simdi - bas) / 1000).coerceAtLeast(0)
    fun bitir() { if (bitti) return; bitti = true; val s = cevap.indices.map { cevap[it] == t.sorular[it].dogru }; Ek.testEkle(t.copy(puan = s.count { it }))
        val tekrar = t.id.startsWith("y-"); val ders = t.ad.removeSuffix(" formülleri"); Ek.yanlisYaz { l0 -> var l1 = l0; t.sorular.forEachIndexed { k, q -> if (cevap[k] >= 0) l1 = if (tekrar) Yanlislar.cevap(l1, q.soru, s[k]) else if (!s[k]) Yanlislar.ekle(l1, q, ders) else l1 }; l1 }
        if (!tekrar) App.store.update { st -> st.copy(mocks = st.mocks + MockResult(Store.newId(), System.currentTimeMillis(), t.ad, s, (System.currentTimeMillis() - bas) / 1000)) } }
    LaunchedEffect(bitti) { while (!bitti) { delay(1000); simdi = System.currentTimeMillis(); if ((simdi - bas) / 1000 >= sure) bitir() } }
    var cik by remember { mutableStateOf(false) }; BackHandler { if (bitti || cevap.all { it < 0 }) nav.pop() else cik = true }
    Sayfa(if (bitti) "Sonuç" else "Deneme", cubuk = false, sag = { if (!bitti) Rozet("%d.%02d".format(kalan / 60, kalan % 60), Mv.nav, Color.White); Spacer(Modifier.width(8.dp)); IkonDugme(Icons.Rounded.Close, "Kapat") { if (bitti || cevap.all { it < 0 }) nav.pop() else cik = true } }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) { repeat(n) { k -> Box(Modifier.weight(1f).height(8.dp).background(if (k <= i || bitti) (if (bitti && cevap[k] != t.sorular[k].dogru) Mv.seftali else Mv.sari) else Mv.bos)) } }
        Spacer(Modifier.height(20.dp))
        if (bitti) { val d = cevap.indices.count { cevap[it] == t.sorular[it].dogru }
            Kagit(Modifier.gir()) { Baslik("$d / $n", boy = 72, renk = Mv.murekkep); Yazi(t.ad, 18, Mv.murekkep, true); Yazi(if (d == n) "Hepsi doğru." else "Yanlışların deftere yazıldı, yarın yine sorulacak.", 17, Mv.murekkep) }; Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { t.sorular.forEachIndexed { k, q -> if (cevap[k] != q.dogru) Kagit(ic = 18) { Yazi(q.soru, 17, Mv.murekkep, true); Spacer(Modifier.height(6.dp)); Fosforlu(q.sik[q.dogru], 17); if (q.neden.isNotBlank()) Yazi(q.neden, 16, Mv.murekkep, modifier = Modifier.padding(top = 6.dp)); if (q.sayfa >= 0 && q.docId in lib.docs) { Spacer(Modifier.height(10.dp)); Cerceveli("Sayfa ${q.sayfa + 1}'de gör") { nav.openReader(q.docId, q.sayfa) } } } } }
            Spacer(Modifier.height(16.dp)); Dugme("Bitir", Modifier.fillMaxWidth()) { nav.pop() }
        } else { val q = t.sorular[i]; val c = cevap[i]
            Kagit(Modifier.gir(0, i), ic = 22) { Yazi("Soru ${i + 1}", 16, Mv.soluk, true); Spacer(Modifier.height(8.dp)); Yazi(q.soru, 22, Mv.murekkep, true); Spacer(Modifier.height(12.dp)); DersCizimi(t.ad, Modifier.fillMaxWidth(.8f)) }
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { q.sik.forEachIndexed { k, s -> Row(Modifier.fillMaxWidth().gir(k + 1, i).heightIn(min = 58.dp).clip(RoundedCornerShape(12.dp)).background(if (c < 0) Color.White else if (k == q.dogru) Mv.sari else if (k == c) Mv.buz else Color.White).clickable(enabled = c < 0, role = Role.RadioButton) { titre(); cevap[i] = k }.padding(18.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) { Yazi("ABCD"[k].toString(), 19, Mv.zemin, true); Spacer(Modifier.width(16.dp)); Yazi(s, 19, Mv.murekkep) } } }
            Spacer(Modifier.height(16.dp)); Yazi(if (c < 0) "Bir şık seç" else (if (c == q.dogru) "Doğru. " else "Yanlış. ") + q.neden, 18, Mv.sari, true)
            if (c >= 0) { Spacer(Modifier.height(14.dp)); Dugme(if (i < n - 1) "Sonraki soru" else "Sonucu gör", Modifier.fillMaxWidth(), Mv.nav, Color.White) { if (i < n - 1) i++ else bitir() } } }
    }
    if (cik) ConfirmDialog("Denemeden çıkılsın mı?", "Cevapların kaydedilmez.", "Çık", true, onDismiss = { cik = false }) { cik = false; nav.pop() }
}
