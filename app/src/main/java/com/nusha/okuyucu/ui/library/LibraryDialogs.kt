@file:OptIn(ExperimentalMaterial3Api::class)

package com.nusha.okuyucu.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.Category
import com.nusha.okuyucu.data.DocEntry
import com.nusha.okuyucu.data.FolderColors
import com.nusha.okuyucu.ui.common.CoverCache
import com.nusha.okuyucu.ui.common.CoverImage
import com.nusha.okuyucu.ui.common.TextInputDialog
import com.nusha.okuyucu.ui.common.toColor
import com.nusha.okuyucu.ui.theme.LocalExtra
import kotlinx.coroutines.launch

/** Belgenin gideceği yeri (kategori + ders klasörü) seçtiren pencere. */
@Composable
fun DestinationDialog(
    title: String,
    confirm: String,
    initialCategory: Category,
    initialFolder: String?,
    onDismiss: () -> Unit,
    onConfirm: (Category, String?) -> Unit,
) {
    val lib by App.store.state.collectAsState()
    var cat by remember { mutableStateOf(initialCategory) }
    var folder by remember { mutableStateOf(initialFolder ?: lib.folders.firstOrNull()?.id) }
    var newFolder by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(lib.folders.isEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryOption(Icons.Outlined.School, "Ders", cat == Category.COURSE, LocalExtra.current.course, Modifier.weight(1f)) { cat = Category.COURSE }
                    CategoryOption(Icons.Outlined.MenuBook, "Kitap", cat == Category.BOOK, LocalExtra.current.book, Modifier.weight(1f)) { cat = Category.BOOK }
                }
                if (cat == Category.COURSE) {
                    Spacer(Modifier.height(18.dp))
                    Text("Hangi derse?", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    lib.folders.forEach { f ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .clickable { folder = f.id; creating = false }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = !creating && folder == f.id, onClick = { folder = f.id; creating = false })
                            Box(Modifier.size(10.dp).clip(CircleShape).background(FolderColors[f.colorIndex % FolderColors.size].toColor()))
                            Spacer(Modifier.width(10.dp))
                            Text(f.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { creating = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = creating, onClick = { creating = true })
                        Text("Yeni ders klasörü", style = MaterialTheme.typography.bodyLarge)
                    }
                    if (creating) {
                        OutlinedTextField(
                            newFolder, { newFolder = it }, singleLine = true,
                            placeholder = { Text("Örn. Mukavemet") }, shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (cat == Category.BOOK) onConfirm(cat, null)
                else if (creating) {
                    if (newFolder.isNotBlank()) onConfirm(cat, App.store.addFolder(newFolder).id)
                } else onConfirm(cat, folder)
            }) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}

@Composable
private fun CategoryOption(icon: ImageVector, label: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(if (selected) color.copy(alpha = 0.14f) else LocalExtra.current.subtle)
            .border(1.5.dp, if (selected) color else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = if (selected) color else LocalExtra.current.muted)
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** PDF seçme + hedef seçme + içe aktarma akışı. Çağrıldığında dosya seçiciyi açar. */
@Composable
fun rememberAddPdf(category: Category? = null, folderId: String? = null): () -> Unit {
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) pending = uris
    }
    if (pending.isNotEmpty()) {
        val n = pending.size
        DestinationDialog(
            title = if (n == 1) "PDF'i nereye ekleyelim?" else "$n PDF'i nereye ekleyelim?",
            confirm = "Ekle",
            initialCategory = category ?: Category.COURSE,
            initialFolder = folderId,
            onDismiss = { pending = emptyList() },
        ) { cat, folder ->
            val uris = pending
            pending = emptyList()
            App.toast(if (uris.size == 1) "Ekleniyor…" else "${uris.size} belge ekleniyor…")
            scope.launch {
                val r = App.importer.import(uris, cat, folder)
                val parts = mutableListOf<String>()
                if (r.added.isNotEmpty()) parts += if (r.added.size == 1) "“${r.added[0]}” eklendi" else "${r.added.size} belge eklendi"
                r.duplicates.forEach { (t, loc) -> parts += "“$t” zaten var: $loc" }
                if (r.failed.isNotEmpty()) parts += "${r.failed.size} dosya açılamadı"
                App.toast(parts.joinToString(" · "))
            }
        }
    }
    return { launcher.launch(arrayOf("application/pdf")) }
}

/** Belgeye uzun basınca açılan işlem menüsü. */
@Composable
fun DocActionsSheet(doc: DocEntry, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dialog by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CoverImage(doc.id, doc.title, Modifier.size(48.dp, 66.dp), corner = 6.dp, elevation = 3.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(doc.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(App.importer.locationLabel(doc) + " · ${doc.pageCount} sayfa", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                }
            }
            Spacer(Modifier.height(8.dp))
            SheetAction(Icons.Outlined.AutoStories, "Aç") { onOpen(); onDismiss() }
            SheetAction(Icons.Outlined.Edit, "Yeniden adlandır") { dialog = "rename" }
            SheetAction(Icons.Outlined.DriveFileMove, "Kategoriyi değiştir") { dialog = "move" }
            if (doc.category == Category.BOOK) SheetAction(Icons.Outlined.MenuBook, "Raf", sub = shelfName(App.store.state.value.shelfOf(doc.id))) { dialog = "shelf" }
            SheetAction(Icons.Outlined.Add, "Koleksiyonlar", sub = App.store.state.value.collections.filter { doc.id in it.docIds }.joinToString { it.name }.ifEmpty { "Koleksiyona ekle" }) { dialog = "coll" }
            SheetAction(Icons.Outlined.DeleteOutline, "Kitaplıktan kaldır", MaterialTheme.colorScheme.error) { dialog = "remove" }
        }
    }
    when (dialog) {
        "rename" -> TextInputDialog("Yeniden adlandır", doc.title, onDismiss = { dialog = null }) { t ->
            App.store.updateDoc(doc.id) { it.copy(title = t.trim()) }
            dialog = null; onDismiss()
        }
        "shelf" -> ShelfDialog(doc) { dialog = null }
        "coll" -> CollectionsDialog(doc) { dialog = null }
        "move" -> DestinationDialog("Nereye taşınsın?", "Taşı", doc.category, doc.folderId, onDismiss = { dialog = null }) { c, f ->
            App.store.updateDoc(doc.id) { it.copy(category = c, folderId = f) }
            App.toast("Taşındı: " + if (c == Category.BOOK) "Kitaplar" else "Dersler")
            dialog = null; onDismiss()
        }
        "remove" -> RemoveDialog(doc, onDismiss = { dialog = null }) { history ->
            scope.launch {
                App.store.removeFromLibrary(doc.id, history)
                CoverCache.invalidate(doc.id)
                App.toast("“${doc.title}” kitaplıktan kaldırıldı")
            }
            dialog = null; onDismiss()
        }
    }
}

@Composable
fun SheetAction(icon: ImageVector, label: String, color: Color = MaterialTheme.colorScheme.onSurface, sub: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp).heightIn(min = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(18.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = color)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
    }
}

@Composable
fun RemoveDialog(doc: DocEntry, onDismiss: () -> Unit, onConfirm: (deleteHistory: Boolean) -> Unit) {
    var history by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Kitaplıktan kaldırılsın mı?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                Text("Uygulamadaki kopya silinir. Telefonundaki orijinal dosyaya dokunulmaz.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { history = !history }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(history, { history = it })
                    Column {
                        Text("Okuma geçmişi de silinsin", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (history) "Kalınan sayfa, notlar ve işaretler silinecek."
                            else "Belgeyi ileride tekrar açarsan kaldığın yerden devam eder.",
                            style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(history) }) { Text("Kaldır", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}
