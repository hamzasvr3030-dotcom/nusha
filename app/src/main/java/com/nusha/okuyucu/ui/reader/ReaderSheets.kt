@file:OptIn(ExperimentalMaterial3Api::class)

package com.nusha.okuyucu.ui.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.Category
import com.nusha.okuyucu.data.ReadMode
import com.nusha.okuyucu.data.ReaderTheme
import com.nusha.okuyucu.data.Store
import com.nusha.okuyucu.data.TagPalette
import com.nusha.okuyucu.pdf.OutlineItem
import com.nusha.okuyucu.ui.common.Chip
import com.nusha.okuyucu.ui.common.CoverImage
import com.nusha.okuyucu.ui.common.pressable
import com.nusha.okuyucu.ui.common.toColor
import com.nusha.okuyucu.ui.library.SheetAction
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.TabularNums
import com.nusha.okuyucu.util.PomoPhase
import com.nusha.okuyucu.util.formatMs

@Composable
fun SheetTitle(text: String, sub: String? = null) {
    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp)) {
        Text(text, style = MaterialTheme.typography.headlineSmall)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
    }
}

/** İçindekiler / yer imleri / işaretler. */
@Composable
fun NavigatorSheet(c: PaneController, outline: List<OutlineItem>, initialTab: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val lib by App.store.state.collectAsState()
    var tab by remember { mutableStateOf(initialTab) }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cur = c.currentPage
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().heightIn(max = 640.dp).navigationBarsPadding()) {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("İçindekiler", tab == 0) { tab = 0 }
                Chip("Yer imleri", tab == 1) { tab = 1 }
                Chip("İşaretler", tab == 2) { tab = 2 }
            }
            Spacer(Modifier.height(12.dp))
            val data = c.data
            when (tab) {
                0 -> if (outline.isEmpty()) EmptyLine("Bu PDF'te içindekiler bilgisi yok. Küçük resimler görünümünü kullanabilirsin.")
                else LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(outline.size) { i ->
                        val o = outline[i]
                        val active = o.page >= 0 && o.page <= cur && (outline.drop(i + 1).firstOrNull { it.page >= 0 }?.page ?: Int.MAX_VALUE) > cur
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = o.page >= 0) { onPick(o.page) }
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
                                .padding(start = (24 + o.level * 16).dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                o.title, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = if (o.level == 0) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            if (o.page >= 0) Text("${o.page + 1}", style = MaterialTheme.typography.labelMedium.merge(TabularNums), color = LocalExtra.current.muted)
                        }
                    }
                }
                1 -> if (data.bookmarks.isEmpty()) EmptyLine("Henüz yer imi yok. Okurken üstteki yer imi simgesine dokun.")
                else LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(data.bookmarks.sorted()) { p ->
                        PageRow(c, p, "Sayfa ${p + 1}", null, onClick = { onPick(p) }) {
                            Icon(Icons.Outlined.Close, "Kaldır", tint = LocalExtra.current.muted, modifier = Modifier.clip(CircleShape).clickable {
                                App.store.updateData(c.docId) { it.copy(bookmarks = it.bookmarks - p) }
                            }.padding(8.dp))
                        }
                    }
                }
                else -> {
                    val pages = (data.pageTags.keys + data.notes.map { it.page } + data.highlights.map { it.page }).toSortedSet().toList()
                    if (pages.isEmpty()) EmptyLine("Etiket, not veya vurgu eklediğin sayfalar burada listelenir.")
                    else LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(pages) { p ->
                            val tags = data.pageTags[p].orEmpty().mapNotNull { lib.tag(it) }
                            val note = data.notes.firstOrNull { it.page == p }?.text
                            val hl = data.highlights.filter { it.page == p }
                            val sub = note ?: hl.firstOrNull()?.text?.let { "“" + it.trim().replace(Regex("\\s+"), " ") + "”" }
                            PageRow(c, p, "Sayfa ${p + 1}", sub, onClick = { onPick(p) }) {
                                Row { tags.forEach { t -> Box(Modifier.padding(start = 4.dp).size(9.dp).clip(CircleShape).background(t.color.toColor())) } }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLine(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = LocalExtra.current.muted, modifier = Modifier.padding(24.dp))
}

@Composable
private fun PageRow(c: PaneController, page: Int, title: String, sub: String?, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumb(c, page, Modifier.width(44.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

@Composable
fun Thumb(c: PaneController, page: Int, modifier: Modifier) {
    val bmp by produceState<ImageBitmap?>(null, page, c.version) { value = c.thumb(page, 220) }
    val g = c.geoms.getOrNull(page)
    Box(
        modifier.aspectRatio(if (g != null) 1f / g.aspect else 0.707f)
            .shadow(3.dp, RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp)).background(Color.White)
    ) {
        bmp?.let { Image(it, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
    }
}

/** Tüm sayfaların küçük resimleri. */
@Composable
fun ThumbnailGrid(c: PaneController, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val lib by App.store.state.collectAsState()
    val grid = rememberLazyGridState(initialFirstVisibleItemIndex = (c.currentPage - 3).coerceAtLeast(0))
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Sayfalar", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Icon(Icons.Outlined.Close, "Kapat", modifier = Modifier.clip(CircleShape).clickable(onClick = onDismiss).padding(10.dp))
        }
        LazyVerticalGrid(
            GridCells.Adaptive(104.dp), state = grid,
            contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.navigationBarsPadding(),
        ) {
            items(c.pageCount) { p ->
                val current = p == c.currentPage
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.pressable({ onPick(p) })) {
                    Box {
                        Thumb(
                            c, p,
                            Modifier.fillMaxWidth().then(
                                if (current) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)) else Modifier
                            ),
                        )
                        Row(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                            c.data.pageTags[p].orEmpty().mapNotNull { lib.tag(it) }.forEach { t ->
                                Box(Modifier.padding(start = 2.dp).size(8.dp).clip(CircleShape).background(t.color.toColor()))
                            }
                        }
                        if (p in c.data.bookmarks) Icon(Icons.Outlined.Bookmark, null, tint = Color(0xFFD9AE5F), modifier = Modifier.align(Alignment.TopStart).padding(2.dp).size(16.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${p + 1}", style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                        color = if (current) MaterialTheme.colorScheme.primary else LocalExtra.current.muted,
                    )
                }
            }
        }
    }
}

/** Sayfa etiketleri. */
@Composable
fun TagSheet(c: PaneController, page: Int, onDismiss: () -> Unit) {
    val lib by App.store.state.collectAsState()
    val selected = lib.dataOf(c.docId).pageTags[page].orEmpty()
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(TagPalette[3]) }
    var deleteMode by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 20.dp)) {
            SheetTitle("Sayfa ${page + 1} için işaret", "Tekrar modunda işaretli sayfaları art arda görebilirsin.")
            FlowRow(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lib.tags.forEach { t ->
                    val col = t.color.toColor()
                    Chip(if (deleteMode && !t.builtin) "✕ ${t.name}" else t.name, t.id in selected, color = col, leadingDot = col) {
                        if (deleteMode && !t.builtin) { App.store.deleteTag(t.id); return@Chip }
                        App.store.updateData(c.docId) { d ->
                            val cur = d.pageTags[page].orEmpty()
                            val n = if (t.id in cur) cur - t.id else cur + t.id
                            d.copy(pageTags = if (n.isEmpty()) d.pageTags - page else d.pageTags + (page to n))
                        }
                    }
                }
                Chip("+ Yeni", false) { creating = true }
            }
            if (lib.tags.any { !it.builtin }) {
                TextButton(onClick = { deleteMode = !deleteMode }, modifier = Modifier.padding(horizontal = 14.dp)) {
                    Text(if (deleteMode) "Bitti" else "Kendi etiketlerimi düzenle")
                }
            }
            if (creating) {
                Spacer(Modifier.height(16.dp))
                Column(Modifier.padding(horizontal = 24.dp)) {
                    OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("Etiket adı, örn. Çıkmış soru") },
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TagPalette.forEach { col ->
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(col.toColor())
                                    .border(3.dp, if (col == color) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                    .clickable { color = col }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = {
                        if (name.isNotBlank()) {
                            val t = App.store.addTag(name, color)
                            App.store.updateData(c.docId) { d -> d.copy(pageTags = d.pageTags + (page to (d.pageTags[page].orEmpty() + t.id))) }
                            name = ""; creating = false
                        }
                    }) { Text("Oluştur ve ekle") }
                }
            }
        }
    }
}

/** Sayfa notu düzenleme. */
@Composable
fun NoteSheet(c: PaneController, page: Int, append: String? = null, onDismiss: () -> Unit) {
    val lib by App.store.state.collectAsState()
    val existing = lib.dataOf(c.docId).notes.firstOrNull { it.page == page }
    var text by remember {
        mutableStateOf(
            listOfNotNull(existing?.text?.takeIf { it.isNotBlank() }, append?.let { "“" + it.trim().replace(Regex("\\s+"), " ") + "”" }).joinToString("\n\n")
        )
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun save() {
        App.store.updateData(c.docId) { d ->
            val others = d.notes.filterNot { it.page == page }
            if (text.isBlank()) d.copy(notes = others)
            else {
                val rec = AudioNotes.current(c.docId)
                d.copy(notes = others + (existing?.copy(text = text.trim(), recId = existing.recId ?: rec?.first, recMs = if (existing.recId == null) rec?.second ?: 0 else existing.recMs)
                    ?: com.nusha.okuyucu.data.Note(Store.newId(), page, text.trim(), System.currentTimeMillis(), rec?.first, rec?.second ?: 0)))
            }
        }
    }
    val ctxA = androidx.compose.ui.platform.LocalContext.current
    ModalBottomSheet(onDismissRequest = { save(); onDismiss() }, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sayfa ${page + 1} notu", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (existing != null) Icon(Icons.Outlined.DeleteOutline, "Sil", tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.clip(CircleShape).clickable { text = ""; save(); onDismiss() }.padding(8.dp))
            }
            if (existing?.recId != null) Row(
                Modifier.padding(top = 6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f))
                    .clickable { AudioNotes.play(ctxA, existing.recId, existing.recMs) }.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.PlayArrow, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text(" Ders kaydının o anı · ${AudioNotes.fmt(existing.recMs)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                text, { text = it }, minLines = 5, maxLines = 12,
                placeholder = { Text("Bu sayfayla ilgili notun…") },
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary)
                    .clickable { save(); onDismiss() }.padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Kaydet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary) }
        }
    }
}

/** Okuma seçenekleri ve araçlar. */
@Composable
fun OptionsSheet(
    c: PaneController,
    category: Category,
    theme: ReaderTheme,
    onTheme: (ReaderTheme) -> Unit,
    onMode: (ReadMode) -> Unit,
    onCrop: (Boolean) -> Unit,
    onRotate: (all: Boolean) -> Unit,
    onSplit: () -> Unit,
    splitActive: Boolean,
    onTts: () -> Unit,
    onPomodoro: () -> Unit,
    onReview: () -> Unit,
    onExportPdf: () -> Unit,
    onExportNotes: () -> Unit,
    onCardRegion: () -> Unit,
    onMaskRegion: () -> Unit,
    onTestMode: () -> Unit,
    onFocus: () -> Unit,
    focusSize: Int,
    onFocusSize: (Int) -> Unit,
    onDismiss: () -> Unit,
    studio: (String) -> Unit = {},
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            SheetTitle("Okuma ayarları", "Bu belge için geçerli")
            Text("Tema", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    Triple(ReaderTheme.DAY, "Gündüz", Color.White to Color(0xFF1A1A1A)),
                    Triple(ReaderTheme.SEPIA, "Sepya", Color(0xFFF4ECD8) to Color(0xFF5B4630)),
                    Triple(ReaderTheme.GREEN, "Yeşil", Color(0xFFCCE8CF) to Color(0xFF1E3A22)),
                    Triple(ReaderTheme.NIGHT, "Gece", Color(0xFF14151D) to Color(0xFFE6E6E6)),
                ).forEach { (t, label, cols) ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(cols.first)
                            .border(2.dp, if (theme == t) MaterialTheme.colorScheme.primary else LocalExtra.current.cardBorder, RoundedCornerShape(16.dp))
                            .clickable { onTheme(t) }.padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Aa", style = MaterialTheme.typography.headlineSmall, color = cols.second)
                        Text(label, style = MaterialTheme.typography.labelMedium, color = cols.second.copy(alpha = 0.8f))
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Sayfa geçişi", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ModeCard(Icons.Outlined.ViewCarousel, "Kitap modu", "Yana çevir", c.mode == ReadMode.PAGED, Modifier.weight(1f)) { onMode(ReadMode.PAGED) }
                ModeCard(Icons.Outlined.ViewDay, "Kaydırma", "Aşağı kaydır", c.mode == ReadMode.SCROLL, Modifier.weight(1f)) { onMode(ReadMode.SCROLL) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clickable { onCrop(!c.crop) }.padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Kenar kırpma", style = MaterialTheme.typography.bodyLarge)
                    Text(if (c.pdf.cropFractions == null) "Bu belgede kırpılacak boş kenar bulunamadı" else "Beyaz kenar boşluklarını gizler",
                        style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                }
                Switch(c.crop, onCheckedChange = { onCrop(it) })
            }
            Spacer(Modifier.height(4.dp))
            Spacer(Modifier.height(4.dp))
            Text("Çalışma araçları", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
            SheetAction(Icons.Outlined.Style, "Formül kartı oluştur", sub = "Formülün etrafını çerçevele, karta dönüşsün") { onCardRegion() }
            SheetAction(Icons.Outlined.VisibilityOff, "Test bandı ekle", sub = "Cevapların üstünü kapat, sonra kendini test et") { onMaskRegion() }
            Row(Modifier.fillMaxWidth().clickable { onTestMode() }.padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Quiz, null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text("Kendini test et", style = MaterialTheme.typography.bodyLarge)
                    Text("${c.data.masks.size} bant · banda dokununca açılır", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                }
                Switch(c.testMode, onCheckedChange = { onTestMode() })
            }
            Row(Modifier.fillMaxWidth().clickable { onFocus() }.padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CenterFocusStrong, null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text("Odak modu", style = MaterialTheme.typography.bodyLarge)
                    Text("Okuduğun satırlar dışını karartır", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                }
                Switch(c.focus, onCheckedChange = { onFocus() })
            }
            if (c.focus) Row(Modifier.padding(horizontal = 64.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Dar", "Orta", "Geniş").forEachIndexed { i, t -> Chip(t, focusSize == i) { onFocusSize(i) } }
            }
            Spacer(Modifier.height(8.dp))
            SheetAction(Icons.Outlined.RotateRight, "Bu sayfayı döndür", sub = "Yan çevrilmiş taranmış sayfalar için") { onRotate(false) }
            SheetAction(Icons.Outlined.RotateRight, "Tüm sayfaları döndür") { onRotate(true) }
            SheetAction(Icons.Outlined.VerticalSplit, if (splitActive) "Bölünmüş görünümü kapat" else "Bölünmüş görünüm", sub = "İki sayfayı ya da iki belgeyi aynı anda aç") { onSplit() }
            SheetAction(Icons.Outlined.PlayArrow, "Sesli oku", sub = "Bu sayfadan başlayarak") { onTts() }
            SheetAction(Icons.Outlined.Timer, "Pomodoro zamanlayıcı") { onPomodoro() }
            if (category == Category.COURSE || c.data.pageTags.isNotEmpty()) SheetAction(Icons.Outlined.Replay, "Bu belgeyi tekrar et", sub = "İşaretli sayfaları art arda göster") { onReview() }
            SheetAction(Icons.Outlined.FileDownload, "Çizimlerle birlikte PDF olarak kaydet") { onExportPdf() }
            SheetAction(Icons.Outlined.Summarize, "Vurgu özeti PDF'i", sub = "Tüm vurgu ve notlar sayfa numaralarıyla tek PDF'te") { studio("summary") }
            SheetAction(Icons.Outlined.NoteAdd, "Araya not sayfası ekle", sub = "Bu sayfanın arkasına boş, çizgili ya da kareli sayfa") { studio("insert") }
            SheetAction(if (AudioNotes.recId != null) Icons.Outlined.StopCircle else Icons.Outlined.Mic, if (AudioNotes.recId != null) "Ders kaydını durdur · ${AudioNotes.fmt(AudioNotes.elapsed)}" else "Ders kaydı başlat", sub = "Kayıt sırasında yazılan notlar kaydın o anına bağlanır") { studio("rec") }
            SheetAction(Icons.Outlined.DocumentScanner, if (Ocr.has(c.docId)) "OCR'ı yenile" else "Taranmış sayfaları tanı (OCR)", sub = "Metni olmayan sayfalarda da arama ve sesli okuma") { studio("ocr") }
            SheetAction(Icons.AutoMirrored.Outlined.Notes, "Notları ve vurguları dışa aktar") { onExportNotes() }
        }
    }
}

@Composable
private fun ModeCard(icon: ImageVector, title: String, sub: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val col = MaterialTheme.colorScheme.primary
    Row(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(if (selected) col.copy(alpha = 0.1f) else LocalExtra.current.subtle)
            .border(1.5.dp, if (selected) col else Color.Transparent, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) col else LocalExtra.current.muted)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
    }
}

@Composable
fun PomodoroSheet(onDismiss: () -> Unit) {
    val p by App.pomodoro.state.collectAsState()
    val settings by App.settings.flow.collectAsState()
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Pomodoro", style = MaterialTheme.typography.headlineSmall)
            Text("Bugün tamamlanan: ${p.completed} tur", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
            Spacer(Modifier.height(20.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(190.dp)) {
                val prog = if (p.totalMs > 0) 1f - p.remainingMs.toFloat() / p.totalMs else 0f
                androidx.compose.material3.CircularProgressIndicator(
                    progress = { prog }, modifier = Modifier.fillMaxSize(), strokeWidth = 8.dp,
                    color = if (p.phase == PomoPhase.BREAK) LocalExtra.current.book else MaterialTheme.colorScheme.primary,
                    trackColor = LocalExtra.current.subtle,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (p.phase == PomoPhase.IDLE) "%02d:00".format(settings.pomodoroWork) else formatMs(p.remainingMs),
                        style = MaterialTheme.typography.displayMedium.merge(TabularNums),
                    )
                    Text(when (p.phase) { PomoPhase.WORK -> "Odaklan"; PomoPhase.BREAK -> "Mola"; else -> "Hazır" },
                        style = MaterialTheme.typography.labelLarge, color = LocalExtra.current.muted)
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    p.phase == PomoPhase.IDLE -> BigButton(Icons.Outlined.PlayArrow, "Başlat") { App.pomodoro.startWork() }
                    p.running -> BigButton(Icons.Outlined.Pause, "Duraklat") { App.pomodoro.pause() }
                    else -> BigButton(Icons.Outlined.PlayArrow, "Devam") { App.pomodoro.resume() }
                }
                if (p.phase != PomoPhase.IDLE) BigButton(Icons.Outlined.Stop, "Bitir", secondary = true) { App.pomodoro.stop() }
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Çalışma", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(80.dp))
                listOf(15, 25, 45, 50).forEach { m ->
                    Chip("$m dk", settings.pomodoroWork == m, Modifier.padding(end = 6.dp)) {
                        App.settings.update { it.copy(pomodoroWork = m) }; App.pomodoro.workMin = m
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mola", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(80.dp))
                listOf(5, 10, 15).forEach { m ->
                    Chip("$m dk", settings.pomodoroBreak == m, Modifier.padding(end = 6.dp)) {
                        App.settings.update { it.copy(pomodoroBreak = m) }; App.pomodoro.breakMin = m
                    }
                }
            }
        }
    }
}

@Composable
fun BigButton(icon: ImageVector, label: String, secondary: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape)
            .background(if (secondary) LocalExtra.current.subtle else MaterialTheme.colorScheme.primary)
            .pressable(onClick).padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (secondary) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
        Icon(icon, null, tint = fg)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = fg)
    }
}

/** Bölünmüş görünümde ikinci panoya ne açılacağını seçtirir. */
@Composable
fun SplitChooser(currentDoc: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val lib by App.store.state.collectAsState()
    val docs = lib.libraryDocs().filter { it.id != currentDoc }.sortedByDescending { lib.state(it.id).lastOpened }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.heightIn(max = 600.dp).navigationBarsPadding()) {
            SheetTitle("Bölünmüş görünüm", "İkinci bölümde ne açılsın?")
            LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                item {
                    SheetAction(Icons.AutoMirrored.Outlined.MenuBook, "Aynı belge", sub = "Örneğin bir yanda formül, öbür yanda soru") { onPick(currentDoc) }
                }
                items(docs, key = { it.id }) { d ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(d.id) }.padding(horizontal = 24.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoverImage(d.id, d.title, Modifier.size(36.dp, 50.dp), corner = 4.dp, elevation = 2.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(App.importer.locationLabel(d), style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                        }
                    }
                }
            }
        }
    }
}
