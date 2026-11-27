package com.nusha.okuyucu.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.Category
import com.nusha.okuyucu.data.DayStat
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.common.Card
import com.nusha.okuyucu.ui.common.CoverImage
import com.nusha.okuyucu.ui.common.IconBubble
import com.nusha.okuyucu.ui.common.ProgressLine
import com.nusha.okuyucu.ui.common.SectionTitle
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.TabularNums
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil

private val TR = Locale("tr")

fun fmtDuration(sec: Long): String {
    val m = sec / 60
    return if (m < 60) "$m dk" else "${m / 60} sa ${m % 60} dk"
}

@Composable
fun StatsScreen(nav: Nav) {
    val lib by App.store.state.collectAsState()
    val today = LocalDate.now()
    val todayStat = lib.days[today.toString()] ?: DayStat()
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }.map { it to (lib.days[it.toString()] ?: DayStat()) }
    val weekSecs = week.sumOf { it.second.seconds }
    val weekPages = week.sumOf { it.second.pages }
    val totalSecs = lib.days.values.sumOf { it.seconds }
    var streak = 0
    run {
        var d = if ((lib.days[today.toString()]?.seconds ?: 0) >= 60) today else today.minusDays(1)
        while ((lib.days[d.toString()]?.seconds ?: 0) >= 60) { streak++; d = d.minusDays(1) }
    }
    val settings by App.settings.flow.collectAsState()
    val goal = settings.goalMinutes * 60L
    var goalsDialog by remember { mutableStateOf(false) }
    val extra = LocalExtra.current

    // kitap bitirme tahminleri
    val estimates = lib.libraryDocs().mapNotNull { d ->
        val st = lib.state(d.id)
        if (st.finished || st.lastOpened == 0L || d.pageCount <= 0) return@mapNotNull null
        val log = lib.docDays[d.id].orEmpty().filterKeys { runCatching { LocalDate.parse(it) }.getOrNull()?.isAfter(today.minusDays(15)) == true }
        if (log.isEmpty()) return@mapNotNull null
        val avg = log.values.sum().toFloat() / log.size
        val remaining = d.pageCount - (st.page + 1)
        if (avg <= 0f || remaining <= 0) return@mapNotNull null
        Triple(d, ceil(remaining / avg).toInt(), avg)
    }.sortedBy { it.second }

    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp)) {
                IconBubble(Icons.AutoMirrored.Outlined.ArrowBack, "Geri") { nav.pop() }
                Spacer(Modifier.height(22.dp))
                Text("İstatistikler", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(20.dp))
            }
        }
        item {
            Card(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Row(Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    val prog = (todayStat.seconds.toFloat() / goal).coerceIn(0f, 1f)
                    val primary = MaterialTheme.colorScheme.primary
                    val track = extra.subtle
                    Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val sw = 12.dp.toPx()
                            drawArc(track, 0f, 360f, false, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw))
                            drawArc(primary, -90f, 360f * prog, false, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw, cap = StrokeCap.Round))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${todayStat.seconds / 60}", style = MaterialTheme.typography.headlineLarge.merge(TabularNums))
                            Text("dakika", style = MaterialTheme.typography.labelSmall, color = extra.muted)
                        }
                    }
                    Spacer(Modifier.width(22.dp))
                    Column {
                        Text("Bugün", style = MaterialTheme.typography.titleLarge)
                        Text("${todayStat.pages} sayfa okundu", style = MaterialTheme.typography.bodyMedium, color = extra.muted)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (todayStat.seconds >= goal) "Günlük ${settings.goalMinutes} dk hedefi tamam 🎉" else "Günlük hedef: ${settings.goalMinutes} dk",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary,
                        )
                        if (streak > 0) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Icon(Icons.Outlined.LocalFireDepartment, null, tint = extra.book, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$streak günlük seri", style = MaterialTheme.typography.labelLarge, color = extra.book)
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Card(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Column(Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Hedefler", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        androidx.compose.material3.TextButton(onClick = { goalsDialog = true }) { Text("Düzenle") }
                    }
                    Spacer(Modifier.height(10.dp))
                    com.nusha.okuyucu.ui.reader.GoalLine("Sayfa", todayStat.pages, settings.goalPages)
                    Spacer(Modifier.height(10.dp))
                    com.nusha.okuyucu.ui.reader.GoalLine("Dakika", (todayStat.seconds / 60).toInt(), settings.goalMinutes)
                    Spacer(Modifier.height(10.dp))
                    com.nusha.okuyucu.ui.reader.GoalLine("Bu ay", com.nusha.okuyucu.ui.library.booksFinishedThisMonth(lib), settings.goalBooksMonth)
                    Text("Bu ay bitirilen kitap", style = MaterialTheme.typography.bodySmall, color = extra.muted, modifier = Modifier.padding(start = 64.dp))
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Card(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                Column(Modifier.padding(22.dp)) {
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text("Son 7 gün", style = MaterialTheme.typography.titleLarge)
                            Text("${fmtDuration(weekSecs)} · $weekPages sayfa", style = MaterialTheme.typography.bodySmall, color = extra.muted)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    val max = (week.maxOf { it.second.seconds }).coerceAtLeast(60L).toFloat()
                    val primary = MaterialTheme.colorScheme.primary
                    val track = extra.subtle
                    Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        week.forEach { (date, st) ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (st.seconds >= 60) "${st.seconds / 60}" else "", style = MaterialTheme.typography.labelSmall.merge(TabularNums), color = extra.muted)
                                Spacer(Modifier.height(4.dp))
                                Canvas(Modifier.width(22.dp).height(100.dp)) {
                                    val r = CornerRadius(8.dp.toPx())
                                    drawRoundRect(track, cornerRadius = r)
                                    val h = size.height * (st.seconds / max).coerceIn(0f, 1f)
                                    if (h > 0) drawRoundRect(if (date == today) primary else primary.copy(alpha = 0.55f), Offset(0f, size.height - h), Size(size.width, h), r)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    date.dayOfWeek.getDisplayName(TextStyle.SHORT, TR).take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (date == today) MaterialTheme.colorScheme.onSurface else extra.muted,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Toplam okuma", fmtDuration(totalSecs), Modifier.weight(1f))
                StatTile("Biten kitap", "${lib.libraryDocs().count { it.category == Category.BOOK && lib.state(it.id).finished }}", Modifier.weight(1f))
                StatTile("İşaretli sayfa", "${lib.data.values.sumOf { it.pageTags.size }}", Modifier.weight(1f))
            }
        }
        if (estimates.isNotEmpty()) {
            item {
                Spacer(Modifier.height(28.dp))
                SectionTitle("Bitirme tahmini", Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(10.dp))
            }
            items(estimates, key = { it.first.id }) { (d, days, avg) ->
                val st = lib.state(d.id)
                Card(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(), corner = 20.dp) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        CoverImage(d.id, d.title, Modifier.width(44.dp).aspectRatio(0.7f), corner = 4.dp, elevation = 2.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "Günde ~${avg.toInt().coerceAtLeast(1)} sayfa · bu hızla " + (if (days <= 1) "yarın" else "$days günde") + " biter",
                                style = MaterialTheme.typography.bodySmall, color = extra.muted,
                            )
                            Spacer(Modifier.height(8.dp))
                            ProgressLine((st.page + 1f) / d.pageCount, Modifier.fillMaxWidth(), color = if (d.category == Category.BOOK) extra.book else extra.course, height = 3.dp)
                        }
                    }
                }
            }
        }
    }
    if (goalsDialog) com.nusha.okuyucu.ui.library.GoalsDialog { goalsDialog = false }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    Card(modifier, corner = 20.dp) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge.merge(TabularNums), maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted, maxLines = 2)
        }
    }
}
