@file:OptIn(ExperimentalMaterial3Api::class)

package com.nusha.okuyucu.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.AppSettings
import com.nusha.okuyucu.data.Category
import com.nusha.okuyucu.data.DocCollection
import com.nusha.okuyucu.data.DocEntry
import com.nusha.okuyucu.data.LibraryState
import com.nusha.okuyucu.data.Shelf
import com.nusha.okuyucu.data.Store
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.Screen
import com.nusha.okuyucu.ui.common.Card
import com.nusha.okuyucu.ui.common.CoverImage
import com.nusha.okuyucu.ui.common.pressable
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.TabularNums
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun shelfName(s: Shelf) = when (s) { Shelf.READING -> "Okunuyor"; Shelf.TO_READ -> "Okunacak"; Shelf.FINISHED -> "Bitti" }

fun booksFinishedThisMonth(lib: LibraryState): Int {
    val now = LocalDate.now()
    return lib.states.count { (id, st) ->
        st.finished && st.finishedAt > 0 && lib.docs[id]?.inLibrary == true && run {
            val d = Instant.ofEpochMilli(st.finishedAt).atZone(ZoneId.systemDefault()).toLocalDate()
            d.year == now.year && d.month == now.month
        }
    }
}

@Composable
fun Ring(progress: Float, color: Color, modifier: Modifier, stroke: Float = 5f) {
    val track = LocalExtra.current.subtle
    Canvas(modifier) {
        val sw = stroke * density
        val o = Offset(sw / 2, sw / 2); val sz = Size(size.width - sw, size.height - sw)
        drawArc(track, 0f, 360f, false, o, sz, style = Stroke(sw))
        drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, o, sz, style = Stroke(sw, cap = StrokeCap.Round))
    }
}

/** Ana ekrandaki hedef ve araç kartları. */
@Composable
fun GoalsAndTools(lib: LibraryState, settings: AppSettings, nav: Nav) {
    val today = lib.days[Store.today()]
    val pages = today?.pages ?: 0
    val mins = ((today?.seconds ?: 0) / 60).toInt()
    val extra = LocalExtra.current
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(Modifier.width(200.dp).height(96.dp).pressable({ nav.push(Screen.Stats) }), corner = 20.dp) {
                Row(Modifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        Ring(pages.toFloat() / settings.goalPages.coerceAtLeast(1), MaterialTheme.colorScheme.primary, Modifier.fillMaxSize())
                        Ring(mins.toFloat() / settings.goalMinutes.coerceAtLeast(1), extra.book, Modifier.size(38.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Bugün", style = MaterialTheme.typography.labelSmall, color = extra.muted)
                        Text("$pages/${settings.goalPages} sayfa", style = MaterialTheme.typography.titleSmall.merge(TabularNums), color = MaterialTheme.colorScheme.primary)
                        Text("$mins/${settings.goalMinutes} dk", style = MaterialTheme.typography.titleSmall.merge(TabularNums), color = extra.book)
                    }
                }
            }
        }
        item {
            ToolCard(Icons.Outlined.Style, "Formül kartları", "${lib.cards.size} kart", MaterialTheme.colorScheme.primary) {
                nav.push(Screen.Cards(emptyList(), "Tüm kartlar"))
            }
        }
        item {
            ToolCard(Icons.AutoMirrored.Outlined.MenuBook, "Kelimelerim", "${lib.words.size} kelime", extra.book) { nav.push(Screen.Words) }
        }
    }
}

@Composable
private fun ToolCard(icon: ImageVector, title: String, sub: String, color: Color, onClick: () -> Unit) {
    Card(Modifier.width(150.dp).height(96.dp).pressable(onClick), corner = 20.dp) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
    }
}

/** Kitabın rafını seçtirir. */
@Composable
fun ShelfDialog(doc: DocEntry, onDismiss: () -> Unit) {
    val lib by App.store.state.collectAsState()
    val manual = lib.shelves[doc.id]
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text("Raf") },
        text = {
            Column {
                fun set(s: Shelf?) {
                    App.store.update { st -> st.copy(shelves = if (s == null) st.shelves - doc.id else st.shelves + (doc.id to s)) }
                    onDismiss()
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { set(null) }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(manual == null, { set(null) })
                    Column {
                        Text("Otomatik")
                        Text("Şu an: ${shelfName(lib.copy(shelves = lib.shelves - doc.id).shelfOf(doc.id))}", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                    }
                }
                Shelf.entries.forEach { s ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { set(s) }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(manual == s, { set(s) })
                        Text(shelfName(s))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
    )
}

/** Belgeyi koleksiyonlara ekler/çıkarır. */
@Composable
fun CollectionsDialog(doc: DocEntry, onDismiss: () -> Unit) {
    val lib by App.store.state.collectAsState()
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text("Koleksiyonlar") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (lib.collections.isEmpty()) Text("Henüz koleksiyon yok. Aşağıdan oluştur.", color = LocalExtra.current.muted)
                lib.collections.forEach { c ->
                    val inIt = doc.id in c.docIds
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { toggle(c, doc.id) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(inIt, { toggle(c, doc.id) })
                        Text(c.name, modifier = Modifier.weight(1f))
                        Text("${c.docIds.size}", style = MaterialTheme.typography.labelMedium, color = LocalExtra.current.muted)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("Yeni koleksiyon") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        if (name.isNotBlank()) {
                            val c = DocCollection(Store.newId(), name.trim(), listOf(doc.id), System.currentTimeMillis())
                            App.store.update { it.copy(collections = it.collections + c) }
                            name = ""
                        }
                    }) { Text("Ekle") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tamam") } },
    )
}

private fun toggle(c: DocCollection, id: String) {
    App.store.update { s ->
        s.copy(collections = s.collections.map {
            if (it.id != c.id) it else it.copy(docIds = if (id in it.docIds) it.docIds - id else it.docIds + id)
        })
    }
}

/** Ders klasöründeki PDF'leri birleştirme sayfası. */
@Composable
fun MergeSheet(docs: List<DocEntry>, folderName: String, folderId: String?, nav: Nav, onDismiss: () -> Unit) {
    val order = remember { mutableStateListOf<String>() }
    var name by remember { mutableStateOf("$folderName – Tüm Notlar") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { if (!busy) onDismiss() }, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 20.dp)) {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text("PDF'leri birleştir", style = MaterialTheme.typography.headlineSmall)
                Text("Sırayla dokun: seçme sıran, birleşik PDF'teki sıra olur. Notlar, işaretler ve vurgular da taşınır.",
                    style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(docs, key = { it.id }) { d ->
                    val idx = order.indexOf(d.id)
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = !busy) { if (idx >= 0) order.remove(d.id) else order.add(d.id) }
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(28.dp).clip(CircleShape)
                                .background(if (idx >= 0) MaterialTheme.colorScheme.primary else LocalExtra.current.subtle),
                            contentAlignment = Alignment.Center,
                        ) { if (idx >= 0) Text("${idx + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary) }
                        Spacer(Modifier.width(14.dp))
                        CoverImage(d.id, d.title, Modifier.size(34.dp, 48.dp), corner = 4.dp, elevation = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${d.pageCount} sayfa", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                        }
                    }
                }
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Yeni PDF'in adı") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                val ok = order.size >= 2 && !busy
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(if (ok) MaterialTheme.colorScheme.primary else LocalExtra.current.subtle)
                        .clickable(enabled = ok) {
                            busy = true
                            scope.launch {
                                val id = App.merger.merge(order.toList(), name.ifBlank { "Birleşik PDF" }, Category.COURSE, folderId)
                                busy = false
                                if (id == null) App.toast("Birleştirme başarısız oldu")
                                else { App.toast("Birleştirildi: ${name}"); onDismiss(); nav.openReader(id) }
                            }
                        }.padding(vertical = 15.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (busy) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(10.dp)) }
                    Text(
                        when { busy -> "Birleştiriliyor…"; order.size < 2 -> "En az 2 PDF seç"; else -> "${order.size} PDF'i birleştir" },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (ok || busy) MaterialTheme.colorScheme.onPrimary else LocalExtra.current.muted,
                    )
                }
            }
        }
    }
}

/** Okuma hedeflerini düzenleme penceresi. */
@Composable
fun GoalsDialog(onDismiss: () -> Unit) {
    val s by App.settings.flow.collectAsState()
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text("Okuma hedefleri") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Stepper("Günlük sayfa", s.goalPages, 5, 5..300) { v -> App.settings.update { it.copy(goalPages = v) } }
                Stepper("Günlük dakika", s.goalMinutes, 5, 5..300) { v -> App.settings.update { it.copy(goalMinutes = v) } }
                Stepper("Aylık kitap", s.goalBooksMonth, 1, 1..30) { v -> App.settings.update { it.copy(goalBooksMonth = v) } }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tamam") } },
    )
}

@Composable
private fun Stepper(label: String, value: Int, step: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Box(Modifier.size(36.dp).clip(CircleShape).background(LocalExtra.current.subtle).clickable { onChange((value - step).coerceIn(range)) }, contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Remove, "Azalt", modifier = Modifier.size(18.dp))
        }
        Text("$value", style = MaterialTheme.typography.titleMedium.merge(TabularNums), modifier = Modifier.width(52.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Box(Modifier.size(36.dp).clip(CircleShape).background(LocalExtra.current.subtle).clickable { onChange((value + step).coerceIn(range)) }, contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, "Artır", modifier = Modifier.size(18.dp))
        }
    }
}
