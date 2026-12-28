@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.nusha.okuyucu.ui.studio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.*
import com.nusha.okuyucu.eco.Eco
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.Screen
import com.nusha.okuyucu.ui.common.Card
import com.nusha.okuyucu.ui.common.Chip
import com.nusha.okuyucu.ui.common.EmptyState
import com.nusha.okuyucu.ui.common.IconBubble
import com.nusha.okuyucu.ui.common.ProgressLine
import com.nusha.okuyucu.ui.common.SectionTitle
import com.nusha.okuyucu.ui.common.pressable
import com.nusha.okuyucu.ui.common.rememberHaptic
import com.nusha.okuyucu.ui.common.toColor
import com.nusha.okuyucu.ui.library.openDoc
import com.nusha.okuyucu.ui.study.DocPool
import com.nusha.okuyucu.ui.theme.Gelasio
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.NC
import com.nusha.okuyucu.ui.theme.TabularNums
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val TR = Locale("tr")

// =====================================================================
// Alt sekme çubuğu: Panel · Kitaplık · Tekrar · Sınav · Profil
// =====================================================================


// =====================================================================
// 01 Ders paneli
// =====================================================================

/** Günlük çalışma dakikaları 12 haftalık ızgarada. */
@Composable
fun StudyHeatMap(lib: LibraryState, weeks: Int = 12) {
    val grid = remember(lib.days, lib.reviewDays) { Study.heat(lib, weeks) }
    val base = MaterialTheme.colorScheme.primary
    val empty = LocalExtra.current.subtle
    val mx = grid.flatten().maxOrNull()?.coerceAtLeast(30) ?: 30
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.padding(end = 6.dp), verticalArrangement = Arrangement.SpaceBetween) {
            listOf("Pzt", "", "Çar", "", "Cum", "", "Paz").forEach { Text(it, fontSize = 9.sp, color = LocalExtra.current.muted, modifier = Modifier.height(15.dp)) }
        }
        Canvas(Modifier.weight(1f).height(108.dp)) {
            val gap = 3.dp.toPx()
            val cell = minOf((size.width - gap * (weeks - 1)) / weeks, (size.height - gap * 6) / 7)
            grid.forEachIndexed { w, col -> col.forEachIndexed { d, v ->
                if (v < 0) return@forEachIndexed
                val c = if (v == 0) empty else base.copy(alpha = 0.22f + 0.78f * (v.toFloat() / mx).coerceAtMost(1f))
                drawRoundRect(c, Offset(w * (cell + gap), d * (cell + gap)), Size(cell, cell), CornerRadius(cell / 4))
            } }
        }
    }
}

// =====================================================================
// Tekrar sekmesi
// =====================================================================

@Composable
private fun Stat(v: String, l: String, modifier: Modifier) {
    Card(modifier, corner = 18.dp) {
        Column(Modifier.padding(14.dp)) {
            Text(v, style = MaterialTheme.typography.headlineSmall.merge(TabularNums))
            Text(l, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
    }
}

@Composable
fun LinkRow(icon: ImageVector, title: String, sub: String, tint: Color = MaterialTheme.colorScheme.primary, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp)) }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = LocalExtra.current.muted)
    }
}

// =====================================================================
// Sınav sekmesi
// =====================================================================

@Composable
private fun BigTile(icon: ImageVector, title: String, sub: String, col: Color, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.height(120.dp).pressable(onClick), corner = 20.dp) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(col.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = col) }
            Spacer(Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MockChart(ms: List<MockResult>) {
    val col = MaterialTheme.colorScheme.primary; val line = LocalExtra.current.subtle
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
        val n = ms.size.coerceAtLeast(1)
        val bw = size.width / n
        ms.forEachIndexed { i, m ->
            val f = if (m.results.isEmpty()) 0f else m.results.count { it }.toFloat() / m.results.size
            drawRoundRect(line, Offset(i * bw + bw * 0.2f, 0f), Size(bw * 0.6f, size.height), CornerRadius(8f))
            drawRoundRect(if (f >= 0.7f) NC.Good else if (f >= 0.4f) col else NC.Bad, Offset(i * bw + bw * 0.2f, size.height * (1 - f)), Size(bw * 0.6f, size.height * f), CornerRadius(8f))
        }
    }
}

/** Sınav ekle / düzenle: ders, tür, tarih. */
@Composable
fun ExamDialog(e: Exam?, onDismiss: () -> Unit) {
    val lib = App.store.state.value
    var folder by remember { mutableStateOf(e?.folderId ?: lib.folders.firstOrNull()?.id) }
    var kind by remember { mutableStateOf(e?.kind ?: "Vize") }
    var title by remember { mutableStateOf(e?.title ?: "") }
    var pick by remember { mutableStateOf(false) }
    var day by remember { mutableLongStateOf(e?.day ?: (Study.today() + 7)) }
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text(if (e == null) "Sınav ekle" else "Sınavı düzenle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Ders", style = MaterialTheme.typography.labelMedium, color = LocalExtra.current.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    lib.folders.forEach { f -> Chip(f.name, folder == f.id, leadingDot = FolderColors[f.colorIndex % FolderColors.size].toColor()) { folder = f.id } }
                    Chip("Klasörsüz", folder == null) { folder = null }
                }
                Text("Tür", style = MaterialTheme.typography.labelMedium, color = LocalExtra.current.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    listOf("Vize", "Final", "Quiz", "Bütünleme", "Ödev").forEach { k -> Chip(k, kind == k) { kind = k } }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Not (isteğe bağlı)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { pick = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.CalendarMonth, null); Text("  ${Study.dayLabel(day)}") }
            }
        },
        confirmButton = { TextButton(onClick = {
            val ne = Exam(e?.id ?: Store.newId(), folder, title.trim(), day, kind, e?.createdAt ?: System.currentTimeMillis())
            App.store.update { s -> s.copy(exams = s.exams.filterNot { it.id == ne.id } + ne) }
            App.toast("${Study.folderName(App.store.state.value, folder)} $kind: ${Study.dayLabel(day)}"); onDismiss()
        }) { Text("Kaydet") } },
        dismissButton = {
            Row {
                if (e != null) TextButton(onClick = { App.store.update { s -> s.copy(exams = s.exams.filterNot { it.id == e.id }) }; onDismiss() }) { Text("Sil", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Vazgeç") }
            }
        },
    )
    if (pick) {
        val st = rememberDatePickerState(initialSelectedDateMillis = day * 86_400_000L)
        DatePickerDialog(onDismissRequest = { pick = false }, confirmButton = { TextButton(onClick = { st.selectedDateMillis?.let { day = it / 86_400_000L }; pick = false }) { Text("Tamam") } }) { DatePicker(st) }
    }
}

/** Sınava kalan güne göre gün gün plan; Rota'ya görev olarak aktarılabilir. */
@Composable
fun ExamPlanScreen(nav: Nav, examId: String) {
    val lib by App.store.state.collectAsState()
    val e = com.nusha.okuyucu.ui.yeni.planSinavi(examId, lib) ?: run { LaunchedEffect(Unit) { nav.pop() }; return }
    val ctx = LocalContext.current
    val extra = LocalExtra.current
    val plan = remember(lib, e) { Study.plan(lib, e) }
    val p = Study.prep(lib, e.folderId)
    val col = Study.folderColor(lib, e.folderId).toColor()
    var editing by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp)) {
                Row { IconBubble(Icons.AutoMirrored.Outlined.ArrowBack, "Geri") { nav.pop() }; Spacer(Modifier.weight(1f)); if (lib.exams.any { it.id == e.id }) TextButton(onClick = { editing = true }) { Text("Düzenle") } }
                Spacer(Modifier.height(16.dp))
                Text("DERS HAZIRLIK PLANI", style = MaterialTheme.typography.labelSmall, color = col)
                Text("${Study.folderName(lib, e.folderId)} · ${e.kind}", style = MaterialTheme.typography.displaySmall)
                Text("${Study.dayLabel(e.day)} · ${(e.day - Study.today()).coerceAtLeast(0)} gün kaldı · hazırlık %${p.percent}", style = MaterialTheme.typography.bodyMedium, color = extra.muted)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        when (val n = Eco.sendPlan(ctx, e)) { -1 -> App.toast("Rota 2.0 yüklü değil"); 0 -> App.toast("Plan zaten Rota'da"); else -> App.toast("$n görev Rota'ya eklendi") }
                    }, modifier = Modifier.weight(1f)) { Icon(Icons.Outlined.TaskAlt, null); Text("  Rota'ya aktar") }
                    OutlinedButton(onClick = {
                        val ids = Study.courseDocs(lib, e.folderId).map { it.id }
                        val qs = Study.pastQuestions(lib, ids).map { "${it.first}:${it.second}" }
                        if (qs.isEmpty()) App.toast("Bu derste \"Çıkmış soru\" etiketli sayfa yok") else nav.push(Screen.Mock(qs.shuffled().take(10), 20, "${Study.folderName(lib, e.folderId)} denemesi", false))
                    }, modifier = Modifier.weight(1f)) { Text("Deneme çöz") }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
        if (plan.isEmpty()) item { EmptyState(Icons.Outlined.TaskAlt, "Plan yok", "Sınav günü geldi ya da derste okunmamış sayfa kalmadı. Bol şans!") }
        plan.groupBy { it.day }.forEach { (day, its) ->
            item(key = day) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Text(Study.dayLabel(day), style = MaterialTheme.typography.titleSmall, color = if (day == Study.today()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                    its.forEach { it ->
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
                            .clickable {
                                when (it.kind) {
                                    "okuma" -> nav.openReader(it.docId, it.from - 1)
                                    "tekrar" -> { val ids = Study.courseDocs(lib, e.folderId).map { d -> d.id }; val d = Study.dueCards(lib, ids); if (d.isEmpty()) App.toast("Bu ders için bugün kart yok") else nav.push(Screen.Session(d.map { c -> c.id }, "Aralıklı tekrar")) }
                                    else -> nav.tab(Screen.Exams)
                                }
                            }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(when (it.kind) { "okuma" -> Icons.AutoMirrored.Outlined.MenuBook; "tekrar" -> Icons.Outlined.Style; else -> Icons.Outlined.Quiz }, null, tint = col, modifier = Modifier.size(20.dp))
                            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                                Text(if (it.kind == "okuma") it.title else it.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (it.kind == "okuma") Text("s. ${it.from}–${it.to}", style = MaterialTheme.typography.labelSmall, color = extra.muted)
                            }
                            Text("${it.minutes} dk", style = MaterialTheme.typography.labelMedium.merge(TabularNums), color = extra.muted)
                        }
                    }
                }
            }
        }
    }
    if (editing) ExamDialog(e, onDismiss = { editing = false })
}

/** Deneme sınavı: ders, soru sayısı ve süre seçimi. */
@Composable
fun MockSetupDialog(onDismiss: () -> Unit, onStart: (List<String>, Int, String) -> Unit) {
    val lib = App.store.state.value
    val folders = lib.folders.filter { f -> Study.pastQuestions(lib, Study.courseDocs(lib, f.id).map { it.id }).isNotEmpty() }
    val sel = remember { mutableStateListOf<String?>().apply { addAll(folders.map { it.id }) } }
    var count by remember { mutableIntStateOf(10) }
    var minutes by remember { mutableIntStateOf(20) }
    val loose = Study.pastQuestions(lib, lib.libraryDocs().filter { it.folderId == null || it.category == Category.BOOK }.map { it.id })
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text("Deneme sınavı") },
        text = {
            Column {
                Text("\"Çıkmış soru\" etiketli sayfalardan rastgele, süreli deneme.", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    folders.forEach { f -> Chip(f.name, f.id in sel, leadingDot = FolderColors[f.colorIndex % FolderColors.size].toColor()) { if (f.id in sel) sel.remove(f.id) else sel.add(f.id) } }
                    if (loose.isNotEmpty()) Chip("Diğer", null in sel) { if (null in sel) sel.remove(null) else sel.add(null) }
                }
                if (folders.isEmpty() && loose.isEmpty()) Text("Henüz soru yok. Okurken bir sayfayı \"Çıkmış soru\" ile etiketle.", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(12.dp))
                Text("Soru sayısı", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) { listOf(5, 10, 20, 40).forEach { n -> Chip("$n", count == n) { count = n } } }
                Text("Süre", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) { listOf(0 to "Süresiz", 10 to "10 dk", 20 to "20 dk", 45 to "45 dk").forEach { (m, l) -> Chip(l, minutes == m) { minutes = m } } }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val ids = lib.libraryDocs().filter { d -> (d.folderId in sel && d.category == Category.COURSE) || (null in sel && (d.folderId == null || d.category == Category.BOOK)) }.map { it.id }
                val qs = Study.pastQuestions(lib, ids).shuffled().take(count).map { "${it.first}:${it.second}" }
                if (qs.isEmpty()) App.toast("Seçili derslerde soru yok")
                else onStart(qs, minutes, sel.filterNotNull().mapNotNull { id -> lib.folders.firstOrNull { it.id == id }?.name }.joinToString(", ").ifBlank { "Karma" } + " denemesi")
            }) { Text("Başla") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}

// =====================================================================
// 04 Deneme sınavı ve yanlış defteri
// =====================================================================
@Composable
fun MockScreen(nav: Nav, items: List<String>, minutes: Int, title: String, wrongMode: Boolean) {
    val lib by App.store.state.collectAsState()
    val extra = LocalExtra.current
    val haptic = rememberHaptic()
    val qs = remember { items.mapNotNull { s -> s.substringBeforeLast(':').let { d -> s.substringAfterLast(':').toIntOrNull()?.let { d to it } } } }
    val pool = remember { DocPool() }
    DisposableEffect(Unit) { onDispose { pool.close() } }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    val results = remember { mutableStateListOf<Boolean?>().apply { repeat(qs.size) { add(null) } } }
    val startedAt = remember { System.currentTimeMillis() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var finished by remember { mutableStateOf(false) }
    LaunchedEffect(finished) { while (!finished) { delay(1000); now = System.currentTimeMillis(); if (minutes > 0 && now - startedAt >= minutes * 60_000L) finished = true } }
    fun finish() {
        if (finished && !wrongMode && results.any { it != null }) Unit
        finished = true
    }
    LaunchedEffect(finished) {
        if (finished && !wrongMode && results.any { it != null }) {
            App.store.update { it.copy(mocks = it.mocks + MockResult(Store.newId(), System.currentTimeMillis(), title, results.filterNotNull(), (System.currentTimeMillis() - startedAt) / 1000)) }
        }
    }
    BackHandler { if (finished) nav.pop() else finish() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Outlined.Close, "Kapat") { if (finished) nav.pop() else finish() }
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(if (wrongMode) "YANLIŞ DEFTERİ" else "DENEME SINAVI", style = MaterialTheme.typography.labelSmall, color = if (wrongMode) NC.Bad else MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val el = (now - startedAt) / 1000
            val shown = if (minutes > 0) (minutes * 60 - el).coerceAtLeast(0) else el
            Text("%02d:%02d".format(shown / 60, shown % 60), style = MaterialTheme.typography.titleMedium.merge(TabularNums), color = if (minutes > 0 && shown < 60) NC.Bad else MaterialTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.height(10.dp))
        // soru soru sonuç segmentleri
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            results.forEachIndexed { i, r ->
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(when (r) { true -> NC.Good; false -> NC.Bad; null -> if (i == index && !finished) MaterialTheme.colorScheme.primary else extra.subtle }))
            }
        }
        Spacer(Modifier.height(12.dp))
        if (finished || qs.isEmpty()) {
            val ok = results.count { it == true }; val answered = results.count { it != null }
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("$ok / ${qs.size}", fontFamily = Gelasio, fontSize = 54.sp, fontWeight = FontWeight.SemiBold)
                Text(if (wrongMode) "doğru · yanlışlar 1, 3 ve 7 gün sonra yeniden sorulur" else "doğru · $answered soru cevaplandı · ${(now - startedAt) / 60000} dk", color = extra.muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                if (results.any { it == false }) Text("${results.count { it == false }} soru yanlış defterine eklendi", color = NC.Bad)
                Spacer(Modifier.height(22.dp))
                Button(onClick = { nav.pop() }) { Text("Bitir") }
            }
            return@Column
        }
        val (docId, page) = qs[index]
        val doc = lib.docs[docId]
        val label = lib.dataOf(docId).notes.firstOrNull { it.page == page }?.text?.lineSequence()?.firstOrNull()?.take(60)
        Text("S${index + 1} / ${qs.size} · s. ${page + 1}" + (label?.let { " · $it" } ?: "") + " · ${doc?.title ?: ""}", style = MaterialTheme.typography.labelLarge, color = extra.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).border(1.dp, extra.cardBorder, RoundedCornerShape(18.dp)).clickable { revealed = true }) {
            QuestionPage(pool, docId, page, lib.dataOf(docId), covered = !revealed)
            if (!revealed) Text("Cevabı görmek için dokun", style = MaterialTheme.typography.labelMedium, color = Color.White,
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).clip(CircleShape).background(NC.Ink.copy(alpha = 0.8f)).padding(horizontal = 14.dp, vertical = 7.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            fun answer(ok: Boolean) {
                haptic()
                results[index] = ok
                val w = App.store.state.value.wrongs.firstOrNull { it.docId == docId && it.page == page }
                App.store.update { s ->
                    when {
                        w != null -> Study.answerWrong(s, w.id, ok)
                        !ok -> Study.addWrong(s, docId, page, label ?: "${doc?.title ?: ""} s. ${page + 1}")
                        else -> s
                    }
                }
                revealed = false
                if (index < qs.size - 1) index++ else finished = true
            }
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(NC.Bad.copy(alpha = 0.14f)).border(1.dp, NC.Bad.copy(alpha = 0.4f), RoundedCornerShape(18.dp)).clickable { answer(false) }, contentAlignment = Alignment.Center) {
                Text("Yanlış", style = MaterialTheme.typography.titleMedium, color = NC.Bad)
            }
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(NC.Good.copy(alpha = 0.14f)).border(1.dp, NC.Good.copy(alpha = 0.4f), RoundedCornerShape(18.dp)).clickable { answer(true) }, contentAlignment = Alignment.Center) {
                Text("Doğru", style = MaterialTheme.typography.titleMedium, color = NC.Good)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Bu deneme: ${results.count { it == true }}/${results.count { it != null }} doğru · Yanlış defteri ${lib.wrongs.size}", style = MaterialTheme.typography.labelSmall, color = extra.muted, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

/** Soru sayfası: "Kendini test et" bantları cevabı kapatır (dokununca açılır). */
@Composable
private fun QuestionPage(pool: DocPool, docId: String, page: Int, data: DocData, covered: Boolean) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(200)
        val st by produceState<Pair<ImageBitmap, com.nusha.okuyucu.pdf.PageGeom>?>(null, docId, page, wPx) {
            val d = pool.get(docId) ?: return@produceState
            if (page >= d.pageCount) return@produceState
            val g = d.geom(page, data.rotationOf(page), true)
            value = d.renderFit(page, g, wPx)?.asImageBitmap()?.let { it to g }
        }
        val v = st
        if (v == null) CircularProgressIndicator(Modifier.align(Alignment.Center).size(26.dp), strokeWidth = 2.dp)
        else {
            val (img, g) = v
            val scrollH = with(density) { (img.height).toDp() }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().height(scrollH)) {
                    Image(img, null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxSize())
                    if (covered) Canvas(Modifier.fillMaxSize()) {
                        val tr = g.toUnit.then(com.nusha.okuyucu.pdf.Affine.scale(size.width / g.dw))
                        data.masks.filter { it.page == page }.forEach { m ->
                            val a = tr.map(m.rect[0], m.rect[1]); val b = tr.map(m.rect[2], m.rect[3])
                            val tl = Offset(minOf(a.x, b.x), minOf(a.y, b.y)); val sz = Size(kotlin.math.abs(b.x - a.x), kotlin.math.abs(b.y - a.y))
                            drawRoundRect(Color(0xFFE2E4F0), tl, sz, CornerRadius(10f))
                            var y = tl.y + 8f
                            while (y < tl.y + sz.height - 4f) { drawLine(Color(0xFFC3C7DE), Offset(tl.x + 8f, y), Offset(tl.x + sz.width - 8f, y), 2f); y += 12f }
                        }
                    }
                }
            }
        }
    }
}


// =====================================================================
// Profil sekmesi
// =====================================================================
@Composable
fun ProfileScreen(nav: Nav) {
    val lib by App.store.state.collectAsState()
    val extra = LocalExtra.current
    val ctx = LocalContext.current
    val total = lib.days.values.sumOf { it.seconds } / 3600
    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 14.dp)) {
                Text("NÜSHA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("Profil", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat("$total sa", "toplam çalışma", Modifier.weight(1f))
                    Stat("${lib.cards.size}", "kart", Modifier.weight(1f))
                    Stat("${lib.mocks.size}", "deneme", Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("Çalışma ısı haritası", style = MaterialTheme.typography.titleSmall); Spacer(Modifier.height(8.dp)); StudyHeatMap(lib, 16) } }
                Spacer(Modifier.height(18.dp))
                SectionTitle("Çalışma")
                LinkRow(Icons.Outlined.BarChart, "İstatistikler", "Okuma süresi, sayfalar, hedefler") { nav.push(Screen.Stats) }
                LinkRow(Icons.AutoMirrored.Outlined.MenuBook, "Kelimelerim", "${lib.words.size} kelime · Kadraj ve Çevir Bak ile ortak") { nav.push(Screen.Words) }
                LinkRow(Icons.Outlined.Mic, "Ders kayıtları", "${lib.recordings.size} kayıt · notlara dokununca o an çalar") { nav.push(Screen.Recordings) }
                Spacer(Modifier.height(10.dp))
                SectionTitle("Ekosistem")
                LinkRow(Icons.Outlined.TaskAlt, "Rota", if (Eco.rotaReady(ctx)) "Bağlı · hazırlık planı ve Pomodoro odakları gider" else "Rota 2.0 yüklü değil", NC.Warn) { App.toast(if (Eco.rotaReady(ctx)) "Rota bağlı" else "Rota 2.0 yüklenince otomatik bağlanır") }
                LinkRow(Icons.Outlined.Translate, "Çevir Bak", if (Eco.installed(ctx, Eco.CEVIR)) "Seçili metni çevir açık" else "Yüklü değil · seçili metin cihaz içi çevrilir", NC.Sky) { }
                LinkRow(Icons.Outlined.Lock, "Kasa", if (kasa.sdk.KasaSdk.kasaInstalled(ctx)) "Notlar, çizimler ve kartlar şifreli yedekleniyor" else "Kasa yüklü değil", NC.Good) { }
                Spacer(Modifier.height(10.dp))
                SectionTitle("Uygulama")
                LinkRow(Icons.Outlined.Settings, "Ayarlar", "Tema, okuma, kalem, Pomodoro, yedek", extra.muted) { nav.push(Screen.Settings) }
            }
        }
    }
}

// =====================================================================
// Ders kayıtları
// =====================================================================
@Composable
fun RecordingsScreen(nav: Nav) {
    val lib by App.store.state.collectAsState()
    val ctx = LocalContext.current
    val extra = LocalExtra.current
    var del by remember { mutableStateOf<Recording?>(null) }
    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp)) {
                IconBubble(Icons.AutoMirrored.Outlined.ArrowBack, "Geri") { com.nusha.okuyucu.ui.reader.AudioNotes.stopPlay(); nav.pop() }
                Spacer(Modifier.height(16.dp))
                Text("SES KAYDIYLA SENKRON NOT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text("Ders kayıtları", style = MaterialTheme.typography.displaySmall)
                Text("Okuyucuda ••• → \"Ders kaydı başlat\". Kayıt sürerken yazdığın notlara dokununca kaydın o anı çalar.", style = MaterialTheme.typography.bodyMedium, color = extra.muted)
                Spacer(Modifier.height(14.dp))
            }
        }
        if (lib.recordings.isEmpty()) item { EmptyState(Icons.Outlined.Mic, "Kayıt yok", "Derste PDF'i açıp kaydı başlat; not ve çizimler zamana bağlanır.") }
        items(lib.recordings.sortedByDescending { it.startedAt }, key = { it.id }) { r ->
            val notes = lib.dataOf(r.docId).notes.filter { it.recId == r.id }.sortedBy { it.recMs }
            Card(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(), corner = 18.dp) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val on = com.nusha.okuyucu.ui.reader.AudioNotes.playing == r.id
                        IconBubble(if (on) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, "Çal", tint = MaterialTheme.colorScheme.secondary) {
                            if (on) com.nusha.okuyucu.ui.reader.AudioNotes.stopPlay() else com.nusha.okuyucu.ui.reader.AudioNotes.play(ctx, r.id, 0)
                        }
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${com.nusha.okuyucu.ui.reader.AudioNotes.fmt(r.durationMs)} · ${notes.size} not", style = MaterialTheme.typography.bodySmall, color = extra.muted)
                        }
                        IconButton(onClick = { del = r }) { Icon(Icons.Outlined.DeleteOutline, "Sil", tint = extra.muted) }
                    }
                    notes.forEach { n ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { com.nusha.okuyucu.ui.reader.AudioNotes.play(ctx, r.id, n.recMs) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(com.nusha.okuyucu.ui.reader.AudioNotes.fmt(n.recMs), style = MaterialTheme.typography.labelMedium.merge(TabularNums), color = MaterialTheme.colorScheme.secondary, modifier = Modifier.width(56.dp))
                            Text("s. ${n.page + 1} · ${n.text.lineSequence().first().take(70)}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                    TextButton(onClick = { nav.openReader(r.docId) }) { Text("Belgeyi aç") }
                }
            }
        }
    }
    del?.let { r ->
        AlertDialog(onDismissRequest = { del = null }, shape = RoundedCornerShape(28.dp), title = { Text("Kayıt silinsin mi?") }, text = { Text("Ses dosyası silinir; notlar kalır.") },
            confirmButton = { TextButton(onClick = { com.nusha.okuyucu.ui.reader.AudioNotes.delete(ctx, r.id); del = null }) { Text("Sil", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { del = null }) { Text("Vazgeç") } })
    }
}
