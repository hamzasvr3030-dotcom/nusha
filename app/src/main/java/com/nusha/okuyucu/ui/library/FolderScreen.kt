@file:OptIn(ExperimentalMaterial3Api::class)

package com.nusha.okuyucu.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.Category
import com.nusha.okuyucu.data.DocEntry
import com.nusha.okuyucu.data.FolderColors
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.Screen
import com.nusha.okuyucu.ui.common.Chip
import com.nusha.okuyucu.ui.common.ConfirmDialog
import com.nusha.okuyucu.ui.common.EmptyState
import com.nusha.okuyucu.ui.common.IconBubble
import com.nusha.okuyucu.ui.common.TextInputDialog
import com.nusha.okuyucu.ui.common.pressable
import com.nusha.okuyucu.ui.common.toColor
import com.nusha.okuyucu.ui.theme.LocalExtra

@Composable
fun FolderScreen(nav: Nav, folderId: String?) {
    val lib by App.store.state.collectAsState()
    val folder = lib.folders.firstOrNull { it.id == folderId }
    val name = folder?.name ?: "Klasörsüz"
    val color = folder?.let { FolderColors[it.colorIndex % FolderColors.size].toColor() } ?: LocalExtra.current.course
    val docs = lib.libraryDocs().filter { d ->
        d.category == Category.COURSE && (if (folderId == null) d.folderId == null || lib.folders.none { it.id == d.folderId } else d.folderId == folderId)
    }.sortedWith(compareByDescending<DocEntry> { lib.state(it.id).lastOpened }.thenBy { it.title })
    var actionsFor by remember { mutableStateOf<DocEntry?>(null) }
    val secili = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    fun degis(id: String) { if (id in secili) secili.remove(id) else secili.add(id) }
    var menu by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf(false) }
    var merge by remember { mutableStateOf(false) }
    val addPdf = rememberAddPdf(Category.COURSE, folderId)
    val totalMarks = docs.sumOf { lib.dataOf(it.id).pageTags.size }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxWidth().height(260.dp).background(Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent))))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
            item {
                Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(Icons.AutoMirrored.Outlined.ArrowBack, "Geri") { nav.pop() }
                        Spacer(Modifier.weight(1f))
                        if (folder != null) IconBubble(Icons.Outlined.MoreVert, "Seçenekler") { menu = true }
                    }
                    Spacer(Modifier.height(26.dp))
                    Text("DERS", style = MaterialTheme.typography.labelSmall, color = color)
                    Spacer(Modifier.height(4.dp))
                    Text(name, style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${docs.size} PDF · $totalMarks işaretli sayfa",
                        style = MaterialTheme.typography.bodyMedium, color = LocalExtra.current.muted,
                    )
                    Spacer(Modifier.height(20.dp))
                    if (docs.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth()
                                .shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = color, spotColor = color)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.8f))))
                                .pressable({ if (totalMarks == 0) App.toast("Tekrar için önce sayfalara etiket koy (okurken etiket simgesi).") else review = true })
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Replay, null, tint = Color(0xFF14161A))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Tekrar et", style = MaterialTheme.typography.titleMedium, color = Color(0xFF14161A))
                                Text("İşaretlediğin sayfaları art arda gör", style = MaterialTheme.typography.bodySmall, color = Color(0xFF14161A).copy(alpha = 0.8f))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val cardCount = lib.cards.count { c -> docs.any { it.id == c.docId } }
                            Chip("Formül kartları · $cardCount", false, color = color) { nav.push(Screen.Cards(docs.map { it.id }, name)) }
                            if (docs.size >= 2) Chip("PDF'leri birleştir", false, color = color) { merge = true }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
            if (docs.isEmpty()) {
                item {
                    EmptyState(Icons.Outlined.PictureAsPdf, "Bu ders boş", "Ders notlarını, slaytları ve çıkmış soruları buraya ekle.") {
                        Chip("PDF ekle", true, onClick = addPdf)
                    }
                }
            }
            items(docs, key = { it.id }) { d ->
                DocRow(lib, d, Modifier.padding(horizontal = 20.dp, vertical = 6.dp).then(if (d.id in secili) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)) else Modifier), onLong = { degis(d.id) }) { if (secili.isNotEmpty()) degis(d.id) else openDoc(nav, d) }
            }
        }
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp).size(60.dp)
                .shadow(14.dp, CircleShape, ambientColor = color, spotColor = color).clip(CircleShape).background(color)
                .pressable(addPdf),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Add, "PDF ekle", tint = Color(0xFF14161A), modifier = Modifier.size(26.dp)) }
    }

    com.nusha.okuyucu.ui.yeni.BelgeSecimi(secili, docs.map { it.id }) { id -> lib.docs[id]?.let { actionsFor = it } }
    actionsFor?.let { d -> DocActionsSheet(d, onOpen = { openDoc(nav, d) }, onDismiss = { actionsFor = null }) }
    if (menu && folder != null) {
        ModalBottomSheet(onDismissRequest = { menu = false }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
                SheetAction(Icons.Outlined.Edit, "Dersi yeniden adlandır") { menu = false; rename = true }
                SheetAction(Icons.Outlined.DeleteOutline, "Ders klasörünü sil", MaterialTheme.colorScheme.error, sub = "İçindeki PDF'ler “Klasörsüz” bölümüne taşınır") { menu = false; delete = true }
            }
        }
    }
    if (rename && folder != null) TextInputDialog("Dersi yeniden adlandır", folder.name, onDismiss = { rename = false }) {
        App.store.renameFolder(folder.id, it); rename = false
    }
    if (delete && folder != null) ConfirmDialog(
        "Klasör silinsin mi?", "“${folder.name}” klasörü silinecek. İçindeki PDF'ler ve notlar korunur.", "Sil", true,
        onDismiss = { delete = false },
    ) { App.store.deleteFolder(folder.id); delete = false; nav.pop() }
    if (merge) MergeSheet(docs, name, folderId, nav) { merge = false }
    if (review) ReviewTagPicker(
        docIds = docs.map { it.id }, title = name, onDismiss = { review = false },
    ) { ids, tags -> review = false; nav.push(Screen.Review(ids, name, tags)) }
}

/** Tekrar modu için etiket seçtirir. */
@Composable
fun ReviewTagPicker(docIds: List<String>, title: String, onDismiss: () -> Unit, onStart: (List<String>, Set<String>) -> Unit) {
    val lib by App.store.state.collectAsState()
    val used = docIds.flatMap { lib.dataOf(it).pageTags.values.flatten() }.groupingBy { it }.eachCount()
    val tags = lib.tags.filter { (used[it.id] ?: 0) > 0 }
    var selected by remember { mutableStateOf(tags.map { it.id }.toSet()) }
    val count = docIds.sumOf { id -> lib.dataOf(id).pageTags.count { (_, t) -> t.any { it in selected } } }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 20.dp)) {
            Text("Tekrar et", style = MaterialTheme.typography.headlineSmall)
            Text(title, style = MaterialTheme.typography.bodyMedium, color = LocalExtra.current.muted)
            Spacer(Modifier.height(18.dp))
            Text("Hangi işaretler?", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { t ->
                    val c = t.color.toColor()
                    Chip("${t.name} · ${used[t.id] ?: 0}", t.id in selected, color = c, leadingDot = c) {
                        selected = if (t.id in selected) selected - t.id else selected + t.id
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(if (count > 0) MaterialTheme.colorScheme.primary else LocalExtra.current.subtle)
                    .pressable({ if (count > 0) onStart(docIds, selected) })
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (count > 0) "$count sayfayı tekrar et" else "Seçili işarette sayfa yok",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (count > 0) MaterialTheme.colorScheme.onPrimary else LocalExtra.current.muted,
                )
            }
        }
    }
}
