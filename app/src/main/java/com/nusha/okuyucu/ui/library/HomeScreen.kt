package com.nusha.okuyucu.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.BookSort
import com.nusha.okuyucu.data.Category
import com.nusha.okuyucu.data.DocEntry
import com.nusha.okuyucu.data.FolderColors
import com.nusha.okuyucu.data.LibraryState
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.Screen
import com.nusha.okuyucu.ui.common.Card
import com.nusha.okuyucu.ui.common.Chip
import com.nusha.okuyucu.ui.common.CoverCache
import com.nusha.okuyucu.ui.common.CoverImage
import com.nusha.okuyucu.ui.common.EmptyState
import com.nusha.okuyucu.ui.common.IconBubble
import com.nusha.okuyucu.ui.common.ProgressLine
import com.nusha.okuyucu.ui.common.SectionTitle
import com.nusha.okuyucu.ui.common.TextInputDialog
import com.nusha.okuyucu.ui.common.pressable
import com.nusha.okuyucu.ui.common.toColor
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.TabularNums
import com.nusha.okuyucu.util.PomoPhase
import com.nusha.okuyucu.util.formatMs
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TR = Locale("tr")

fun openDoc(nav: Nav, d: DocEntry) {
    if (d.inLibrary && App.importer.isMissing(d.id)) {
        App.toast("Bu PDF'in dosyası yok. Aynı PDF'i tekrar eklersen notların otomatik geri gelir.")
        return
    }
    nav.openReader(d.id)
}

fun progressOf(lib: LibraryState, d: DocEntry): Float {
    val st = lib.state(d.id)
    if (st.finished) return 1f
    if (d.pageCount <= 0 || st.lastOpened == 0L) return 0f
    return (st.page + 1f) / d.pageCount
}

@Composable
fun HomeScreen(nav: Nav) {
    val lib by App.store.state.collectAsState()
    val settings by App.settings.flow.collectAsState()
    var tab by rememberSaveable { mutableStateOf(0) }
    var bookFilter by rememberSaveable { mutableStateOf("ALL") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var fabOpen by remember { mutableStateOf(false) }
    var actionsFor by remember { mutableStateOf<DocEntry?>(null) }
    val secili = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    fun degis(id: String) { if (id in secili) secili.remove(id) else secili.add(id) }
    var newFolder by remember { mutableStateOf(false) }
    val addPdf = rememberAddPdf(if (tab == 0) Category.COURSE else Category.BOOK)
    val docs = lib.libraryDocs()
    val recent = docs.filter { lib.state(it.id).lastOpened > 0 }.sortedByDescending { lib.state(it.id).lastOpened }
    val extra = LocalExtra.current

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
        ) {
            item {
                Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 14.dp)) {
                    if (searching) {
                        SearchField(query, { query = it }) { searching = false; query = "" }
                    } else {
                        Header(nav, onSearch = { searching = true })
                    }
                }
            }
            if (searching) {
                val q = query.trim().lowercase(TR)
                val res = if (q.isEmpty()) emptyList() else docs.filter { it.title.lowercase(TR).contains(q) }
                item { Spacer(Modifier.height(16.dp)) }
                if (q.isNotEmpty() && res.isEmpty()) {
                    item { EmptyState(Icons.Outlined.Search, "Sonuç yok", "“$query” adında bir belge bulunamadı.") }
                }
                items(res, key = { "s" + it.id }) { d ->
                    DocRow(lib, d, Modifier.padding(horizontal = 20.dp, vertical = 6.dp).then(if (d.id in secili) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)) else Modifier), onLong = { degis(d.id) }) { if (secili.isNotEmpty()) degis(d.id) else openDoc(nav, d) }
                }
                item { ContentSearch(query, docs.map { it.id to it.title }) { id, page -> nav.openReader(id, page) } }
                return@LazyColumn
            }

            // Pomodoro çalışıyorsa küçük bilgi
            item { PomodoroBanner() }
            item { Spacer(Modifier.height(16.dp)); GoalsAndTools(lib, settings, nav) }

            val last = recent.firstOrNull()
            if (last != null) {
                item {
                    Spacer(Modifier.height(18.dp))
                    ContinueCard(lib, last, Modifier.padding(horizontal = 20.dp)) { openDoc(nav, last) }
                }
            }
            if (recent.size > 1) {
                item {
                    Spacer(Modifier.height(26.dp))
                    SectionTitle("Son okunanlar", Modifier.padding(horizontal = 20.dp))
                    Spacer(Modifier.height(12.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(recent.drop(1).take(5), key = { "r" + it.id }) { d ->
                            Column(Modifier.width(84.dp).pressable({ openDoc(nav, d) }, { actionsFor = d })) {
                                CoverImage(d.id, d.title, Modifier.fillMaxWidth().aspectRatio(0.7f), corner = 6.dp, elevation = 5.dp)
                                Spacer(Modifier.height(8.dp))
                                ProgressLine(progressOf(lib, d), Modifier.fillMaxWidth(), color = if (d.category == Category.BOOK) extra.book else extra.course, height = 2.dp)
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(28.dp))
                PillTabs(tab, Modifier.padding(horizontal = 20.dp)) { tab = it }
                Spacer(Modifier.height(18.dp))
            }
            if (tab == 0) coursesTab(lib, nav, onLong = { actionsFor = it }, onNewFolder = { newFolder = true }, onAdd = addPdf)
            else booksTab(lib, nav, settings.bookSort, bookFilter, { bookFilter = it }, onLong = { actionsFor = it }, onAdd = addPdf)
        }

        // Yüzen ekleme düğmesi ve menüsü
        if (fabOpen) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)).clickable(indication = null, interactionSource = null) { fabOpen = false })
        Column(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 84.dp),
            horizontalAlignment = Alignment.End,
        ) {
            AnimatedVisibility(fabOpen, enter = fadeIn() + slideInVertically { it / 3 } + scaleIn(initialScale = 0.9f), exit = fadeOut() + slideOutVertically { it / 3 } + scaleOut(targetScale = 0.9f)) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FabItem(Icons.Outlined.CreateNewFolder, "Yeni ders klasörü") { fabOpen = false; newFolder = true }
                    FabItem(Icons.Outlined.PictureAsPdf, "PDF ekle") { fabOpen = false; addPdf() }
                    Spacer(Modifier.height(4.dp))
                }
            }
            val rot by animateFloatAsState(if (fabOpen) 45f else 0f, spring(0.6f, 500f), label = "fab")
            Box(
                Modifier.size(62.dp)
                    .shadow(16.dp, CircleShape, ambientColor = MaterialTheme.colorScheme.primary, spotColor = MaterialTheme.colorScheme.primary)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.82f))))
                    .clickable { fabOpen = !fabOpen },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Add, "Ekle", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp).rotate(rot))
            }
        }
    }

    com.nusha.okuyucu.ui.yeni.BelgeSecimi(secili, docs.map { it.id }) { id -> lib.docs[id]?.let { actionsFor = it } }
    actionsFor?.let { d -> DocActionsSheet(d, onOpen = { openDoc(nav, d) }, onDismiss = { actionsFor = null }) }
    if (newFolder) TextInputDialog("Yeni ders klasörü", label = "Ders adı", confirm = "Oluştur", onDismiss = { newFolder = false }) {
        App.store.addFolder(it); newFolder = false; tab = 0
    }
}

@Composable
private fun Header(nav: Nav, onSearch: () -> Unit) {
    val hour = LocalTime.now().hour
    val greet = when (hour) {
        in 5..11 -> "Günaydın"
        in 12..17 -> "İyi günler"
        in 18..22 -> "İyi akşamlar"
        else -> "İyi geceler"
    }
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM EEEE", TR))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(date.replaceFirstChar { it.titlecase(TR) }, style = MaterialTheme.typography.labelMedium, color = LocalExtra.current.muted)
            Spacer(Modifier.height(2.dp))
            Text(greet, style = MaterialTheme.typography.displaySmall)
        }
        IconBubble(Icons.Outlined.Search, "Ara", onClick = onSearch)
        Spacer(Modifier.width(8.dp))
        IconBubble(Icons.Outlined.BarChart, "İstatistikler") { nav.push(Screen.Stats) }
        Spacer(Modifier.width(8.dp))
        IconBubble(Icons.Outlined.Settings, "Ayarlar") { nav.push(Screen.Settings) }
    }
}

@Composable
private fun SearchField(q: String, onChange: (String) -> Unit, onClose: () -> Unit) {
    val fr = remember { FocusRequester() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextField(
            q, onChange, singleLine = true,
            placeholder = { Text("Kitaplıkta ara") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = LocalExtra.current.subtle, unfocusedContainerColor = LocalExtra.current.subtle,
            ),
            modifier = Modifier.weight(1f).focusRequester(fr),
        )
        Spacer(Modifier.width(8.dp))
        IconBubble(Icons.Outlined.Close, "Kapat", onClick = onClose)
    }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
}

@Composable
private fun PomodoroBanner() {
    val p by App.pomodoro.state.collectAsState()
    if (p.phase == PomoPhase.IDLE) return
    Row(
        Modifier.padding(horizontal = 20.dp).padding(top = 14.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Timer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            (if (p.phase == PomoPhase.WORK) "Odak" else "Mola") + " · " + formatMs(p.remainingMs) + if (!p.running) " (duraklatıldı)" else "",
            style = MaterialTheme.typography.labelLarge.merge(TabularNums), color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun ContinueCard(lib: LibraryState, d: DocEntry, modifier: Modifier, onClick: () -> Unit) {
    val colors by produceState<Pair<Color, Color>?>(null, d.id) { value = CoverCache.colors(d.id) }
    val st = lib.state(d.id)
    val base = colors?.first ?: Color(0xFF1C4A3F)
    val accent = colors?.second ?: Color(0xFF2F7F6A)
    val bg = Brush.linearGradient(listOf(lerpDark(base, 0.15f), lerpDark(accent, 0.45f)))
    val total = d.pageCount.coerceAtLeast(1)
    Box(
        modifier.fillMaxWidth().pressable(onClick)
            .shadow(22.dp, RoundedCornerShape(28.dp), ambientColor = base, spotColor = base)
            .clip(RoundedCornerShape(28.dp)).background(bg),
    ) {
        // dekoratif ışık
        Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), radius = 700f)))
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverImage(
                d.id, d.title,
                Modifier.width(92.dp).aspectRatio(0.7f).graphicsLayer { rotationZ = -4f },
                corner = 6.dp, elevation = 14.dp,
            )
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text("KALDIĞIN YERDEN DEVAM ET", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                Spacer(Modifier.height(6.dp))
                Text(d.title, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Sayfa ${st.page + 1} / $total",
                    style = MaterialTheme.typography.bodyMedium.merge(TabularNums), color = Color.White.copy(alpha = 0.78f),
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressLine(progressOf(lib, d), Modifier.weight(1f), color = Color.White, height = 4.dp)
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, "Devam et", tint = lerpDark(base, 0.3f), modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}


private fun lerpDark(c: Color, amount: Float): Color {
    // rengi doygun ve koyu bir tona çek: kart üzerinde beyaz yazı okunur kalsın
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(android.graphics.Color.rgb((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()), hsl)
    hsl[1] = (hsl[1] * 0.85f).coerceIn(0.18f, 0.6f)
    hsl[2] = (0.16f + amount * 0.18f).coerceIn(0.12f, 0.36f)
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

@Composable
private fun PillTabs(selected: Int, modifier: Modifier, onSelect: (Int) -> Unit) {
    val extra = LocalExtra.current
    BoxWithConstraints(modifier.fillMaxWidth().height(50.dp).clip(CircleShape).background(extra.subtle).padding(4.dp)) {
        val w = maxWidth / 2
        val x by animateDpAsState(if (selected == 0) 0.dp else w, spring(0.75f, 420f), label = "tab")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight()
                .shadow(if (extra.isDark) 0.dp else 4.dp, CircleShape, ambientColor = extra.shadow, spotColor = extra.shadow)
                .clip(CircleShape).background(MaterialTheme.colorScheme.surface)
        )
        Row(Modifier.fillMaxSize()) {
            listOf(Triple("Dersler", Icons.Outlined.School, extra.course), Triple("Kitaplar", Icons.Outlined.LibraryBooks, extra.book)).forEachIndexed { i, (t, ic, c) ->
                Row(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable { onSelect(i) },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(ic, null, tint = if (selected == i) c else extra.muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t, style = MaterialTheme.typography.labelLarge, color = if (selected == i) MaterialTheme.colorScheme.onSurface else extra.muted)
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.coursesTab(
    lib: LibraryState, nav: Nav, onLong: (DocEntry) -> Unit, onNewFolder: () -> Unit, onAdd: () -> Unit,
) {
    val courseDocs = lib.libraryDocs().filter { it.category == Category.COURSE }
    if (lib.folders.isEmpty() && courseDocs.isEmpty()) {
        item {
            EmptyState(Icons.Outlined.School, "İlk dersini ekle", "Her ders için bir klasör oluştur, notlarını ve PDF'lerini içine ekle.") {
                Chip("Ders klasörü oluştur", true, onClick = onNewFolder)
            }
        }
        return
    }
    val rows = (lib.folders.map { it.id as String? } + listOf<String?>("__new")).chunked(2)
    items(rows.size, key = { "fr$it" }) { i ->
        Row(Modifier.padding(horizontal = 20.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            rows[i].forEach { fid ->
                if (fid == "__new") NewFolderCard(Modifier.weight(1f), onNewFolder)
                else {
                    val f = lib.folders.first { it.id == fid }
                    val fdocs = courseDocs.filter { it.folderId == f.id }
                    val marks = fdocs.sumOf { d -> lib.dataOf(d.id).let { it.pageTags.size } }
                    FolderCard(f.name, FolderColors[f.colorIndex % FolderColors.size].toColor(), fdocs.size, marks, Modifier.weight(1f)) {
                        nav.push(Screen.Folder(f.id))
                    }
                }
            }
            if (rows[i].size == 1) Spacer(Modifier.weight(1f))
        }
    }
    val loose = courseDocs.filter { d -> d.folderId == null || lib.folders.none { it.id == d.folderId } }
    if (loose.isNotEmpty()) {
        item {
            Spacer(Modifier.height(18.dp))
            SectionTitle("Klasörsüz", Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(6.dp))
        }
        items(loose, key = { "l" + it.id }) { d ->
            DocRow(lib, d, Modifier.padding(horizontal = 20.dp, vertical = 6.dp), onLong = { onLong(d) }) { openDoc(nav, d) }
        }
    }
}

@Composable
private fun FolderCard(name: String, color: Color, count: Int, marks: Int, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.pressable(onClick)) {
        Box(Modifier.fillMaxWidth().height(132.dp)) {
            Box(Modifier.fillMaxWidth().height(132.dp).background(Brush.verticalGradient(listOf(color.copy(alpha = 0.14f), Color.Transparent))))
            Column(Modifier.padding(16.dp)) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Folder, null, tint = color, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "$count PDF" + if (marks > 0) " · $marks işaret" else "",
                    style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted,
                )
            }
        }
    }
}

@Composable
private fun NewFolderCard(modifier: Modifier, onClick: () -> Unit) {
    val extra = LocalExtra.current
    Box(
        modifier.height(132.dp).clip(RoundedCornerShape(22.dp))
            .border(1.5.dp, extra.muted.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .pressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.Add, null, tint = extra.muted)
            Spacer(Modifier.height(6.dp))
            Text("Yeni ders", style = MaterialTheme.typography.labelLarge, color = extra.muted)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.booksTab(
    lib: LibraryState, nav: Nav, sort: BookSort, filter: String, onFilter: (String) -> Unit, onLong: (DocEntry) -> Unit, onAdd: () -> Unit,
) {
    val allBooks = lib.libraryDocs().filter { it.category == Category.BOOK }
    val books = allBooks.filter { d ->
        when {
            filter == "ALL" -> true
            filter.startsWith("c:") -> lib.collections.firstOrNull { it.id == filter.drop(2) }?.docIds?.contains(d.id) == true
            else -> lib.shelfOf(d.id).name == filter
        }
    }.let { list ->
        when (sort) {
            BookSort.RECENT -> list.sortedWith(compareByDescending<DocEntry> { lib.state(it.id).lastOpened }.thenByDescending { it.addedAt })
            BookSort.NAME -> list.sortedBy { it.title.lowercase(TR) }
            BookSort.ADDED -> list.sortedByDescending { it.addedAt }
        }
    }
    if (allBooks.isNotEmpty()) item {
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            item { Chip("Tümü · ${allBooks.size}", filter == "ALL", color = LocalExtraBook()) { onFilter("ALL") } }
            items(com.nusha.okuyucu.data.Shelf.entries.toList()) { s ->
                val n = allBooks.count { lib.shelfOf(it.id) == s }
                Chip("${shelfName(s)} · $n", filter == s.name, color = LocalExtraBook()) { onFilter(s.name) }
            }
            items(lib.collections) { c ->
                val n = c.docIds.count { id -> allBooks.any { it.id == id } }
                Chip("▣ ${c.name} · $n", filter == "c:" + c.id, color = LocalExtraBook()) { onFilter("c:" + c.id) }
            }
        }
    }
    if (allBooks.isNotEmpty() && books.isEmpty()) item {
        Text("Bu rafta kitap yok. Bir kitaba uzun basıp rafını ya da koleksiyonunu değiştirebilirsin.",
            style = MaterialTheme.typography.bodyMedium, color = LocalExtra.current.muted, modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp))
    }
    if (allBooks.isEmpty()) {
        item {
            EmptyState(Icons.Outlined.LibraryBooks, "Rafın henüz boş", "İlk kitabını ekle; kaldığın sayfayı her zaman hatırlayacağım.") {
                Chip("PDF ekle", true, color = LocalExtraBook(), onClick = onAdd)
            }
        }
        return
    }
    item {
        Row(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(BookSort.RECENT to "Son okunan", BookSort.NAME to "Ad", BookSort.ADDED to "Eklenme").forEach { (s, t) ->
                Chip(t, sort == s, color = LocalExtraBook()) { App.settings.update { it.copy(bookSort = s) } }
            }
        }
    }
    val rows = books.chunked(3)
    items(rows.size, key = { "br$it" }) { i ->
        Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            rows[i].forEach { d -> BookTile(lib, d, Modifier.weight(1f), { onLong(d) }) { openDoc(nav, d) } }
            repeat(3 - rows[i].size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun LocalExtraBook() = LocalExtra.current.book

@Composable
private fun BookTile(lib: LibraryState, d: DocEntry, modifier: Modifier, onLong: () -> Unit, onClick: () -> Unit) {
    val p = progressOf(lib, d)
    val finished = lib.state(d.id).finished
    val extra = LocalExtra.current
    Column(modifier.pressable(onClick, onLong)) {
        Box {
            CoverImage(d.id, d.title, Modifier.fillMaxWidth().aspectRatio(0.68f), corner = 6.dp, elevation = 8.dp)
            if (finished) {
                Row(
                    Modifier.align(Alignment.TopEnd).padding(6.dp).clip(CircleShape).background(extra.book).padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Bitti", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(d.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(40.dp))
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressLine(p, Modifier.weight(1f), color = extra.book, height = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text("%${(p * 100).toInt()}", style = MaterialTheme.typography.labelSmall.merge(TabularNums), color = extra.muted)
        }
    }
}

@Composable
fun DocRow(lib: LibraryState, d: DocEntry, modifier: Modifier = Modifier, onLong: () -> Unit, onClick: () -> Unit) {
    val st = lib.state(d.id)
    val data = lib.dataOf(d.id)
    val extra = LocalExtra.current
    val color = if (d.category == Category.BOOK) extra.book else extra.course
    val marks = data.pageTags.size
    val notes = data.notes.size
    Card(modifier.fillMaxWidth().pressable(onClick, onLong), corner = 20.dp) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverImage(d.id, d.title, Modifier.width(50.dp).aspectRatio(0.7f), corner = 5.dp, elevation = 3.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(d.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                val parts = mutableListOf<String>()
                parts += if (st.lastOpened > 0) "Sayfa ${st.page + 1}/${d.pageCount}" else "${d.pageCount} sayfa"
                if (marks > 0) parts += "$marks işaret"
                if (notes > 0) parts += "$notes not"
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall.merge(TabularNums), color = extra.muted)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressLine(progressOf(lib, d), Modifier.widthIn(max = 160.dp).weight(1f, fill = false).fillMaxWidth(), color = color, height = 2.dp)
                    val tags = data.pageTags.values.flatten().toSet().mapNotNull { lib.tag(it) }.take(4)
                    if (tags.isNotEmpty()) Spacer(Modifier.width(10.dp))
                    tags.forEach { t -> Box(Modifier.padding(end = 4.dp).size(7.dp).clip(CircleShape).background(t.color.toColor())) }
                }
            }
        }
    }
}

@Composable
private fun FabItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.pressable(onClick)) {
        Text(
            label, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.shadow(6.dp, CircleShape).clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 9.dp),
        )
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.size(48.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
    }
}


/** Kitaplıktaki tüm belgelerin içinde arama (sonuçlar sayfa ve kesitle). */
@Composable
private fun ContentSearch(query: String, docs: List<Pair<String, String>>, open: (String, Int) -> Unit) {
    var hits by remember { mutableStateOf<List<com.nusha.okuyucu.data.FullText.Hit>?>(null) }
    var prog by remember { mutableStateOf(0 to 0) }
    LaunchedEffect(query) {
        hits = null
        if (query.trim().length < 2) return@LaunchedEffect
        kotlinx.coroutines.delay(450)
        hits = com.nusha.okuyucu.data.FullText.search(docs, query) { a, b -> prog = a to b }
    }
    val muted = LocalExtra.current.muted
    Column(Modifier.padding(horizontal = 20.dp).padding(top = 18.dp)) {
        if (query.trim().length < 2) return@Column
        Text("Belgelerin içinde", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        val h = hits
        when {
            h == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(if (prog.second > 0 && prog.first < prog.second) "Aranıyor… ${prog.first}/${prog.second} belge (ilk aramada metinler hazırlanır)" else "Aranıyor…", color = muted, style = MaterialTheme.typography.bodySmall)
            }
            h.isEmpty() -> Text("“$query” hiçbir belgenin içinde geçmiyor. (Taranmış PDF'lerde önce metin tanıma gerekir.)", color = muted, style = MaterialTheme.typography.bodySmall)
            else -> {
                Text("${h.sumOf { it.count }} eşleşme · ${h.map { it.docId }.distinct().size} belge", color = muted, style = MaterialTheme.typography.bodySmall)
                h.groupBy { it.docId }.forEach { (_, list) ->
                    Spacer(Modifier.height(12.dp))
                    Text(list.first().title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    list.take(20).forEach { x ->
                        Column(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(LocalExtra.current.subtle)
                            .clickable { open(x.docId, x.page) }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Sayfa ${x.page + 1}" + if (x.count > 1) " · ${x.count} kez" else "", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(x.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                        }
                    }
                    if (list.size > 20) Text("+ ${list.size - 20} sayfa daha", color = muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
