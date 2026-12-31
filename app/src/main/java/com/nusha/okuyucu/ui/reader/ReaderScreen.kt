@file:OptIn(ExperimentalMaterial3Api::class, kotlinx.coroutines.FlowPreview::class)

package com.nusha.okuyucu.ui.reader

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.FormatColorReset
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.heightIn
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.Category
import com.nusha.okuyucu.data.HighlightColors
import com.nusha.okuyucu.data.InkColors
import com.nusha.okuyucu.data.OrientationLock
import com.nusha.okuyucu.data.ReadMode
import com.nusha.okuyucu.data.ReaderTheme
import com.nusha.okuyucu.data.Highlight
import com.nusha.okuyucu.pdf.OutlineItem
import com.nusha.okuyucu.pdf.PasswordRequiredException
import com.nusha.okuyucu.pdf.PdfDoc
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.Screen
import com.nusha.okuyucu.ui.common.rememberHaptic
import com.nusha.okuyucu.ui.common.toColor
import com.nusha.okuyucu.ui.library.DestinationDialog
import com.nusha.okuyucu.ui.library.ReviewTagPicker
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.TabularNums
import com.nusha.okuyucu.util.PomoPhase
import com.nusha.okuyucu.util.formatMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private sealed interface Load {
    data object Loading : Load
    data class NeedPassword(val wrong: Boolean) : Load
    data class Failed(val msg: String) : Load
    data class Ready(val pdf: PdfDoc) : Load
}

@Composable
fun ReaderScreen(nav: Nav, docId: String, startPage: Int?) {
    val lib by App.store.state.collectAsState()
    val doc = lib.docs[docId]
    var password by remember { mutableStateOf<String?>(null) }
    val reload by App.reload.collectAsState()
    val load by produceState<Load>(Load.Loading, docId, password, reload[docId]) {
        val file = App.store.fileFor(docId)
        value = if (!file.exists()) Load.Failed("PDF dosyası bulunamadı.") else try {
            Load.Ready(PdfDoc.open(file, File(App.store.metaDir, "$docId.meta"), password))
        } catch (e: PasswordRequiredException) {
            Load.NeedPassword(password != null)
        } catch (e: Throwable) {
            Load.Failed("Bu PDF açılamadı. Dosya bozuk olabilir.")
        }
    }
    DisposableEffect(load) {
        val l = load
        onDispose { if (l is Load.Ready) l.pdf.close() }
    }
    when (val l = load) {
        Load.Loading -> LoadingView(doc?.title ?: "")
        is Load.Failed -> MessageView(l.msg) { nav.pop() }
        is Load.NeedPassword -> PasswordDialog(l.wrong, onDismiss = { nav.pop() }) { password = it }
        is Load.Ready -> if (doc != null) Reader(nav, l.pdf, docId, startPage) else MessageView("Belge bulunamadı.") { nav.pop() }
    }
}

@Composable
private fun LoadingView(title: String) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(18.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 40.dp))
            Text("Hazırlanıyor…", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
        }
    }
}

@Composable
private fun MessageView(msg: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Text(msg, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onBack) { Text("Geri dön") }
        }
    }
}

@Composable
private fun PasswordDialog(wrong: Boolean, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var t by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        icon = { Icon(Icons.Outlined.Lock, null) },
        title = { Text("Şifreli PDF") },
        text = {
            Column {
                Text(if (wrong) "Şifre yanlış, tekrar dene." else "Bu belgeyi açmak için şifresini gir.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(t, { t = it }, singleLine = true, visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(14.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onOk(t) }) { Text("Aç") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}

private class Pane(val c: PaneController, val docId: String, val pdf: PdfDoc, val owned: Boolean)

@Composable
private fun Reader(nav: Nav, pdf: PdfDoc, docId: String, startPage: Int?) {
    val lib by App.store.state.collectAsState()
    val settings by App.settings.flow.collectAsState()
    val doc = lib.docs[docId] ?: return
    val rs = lib.state(docId)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val haptic = rememberHaptic()
    val clipboard = LocalClipboardManager.current
    val extra = LocalExtra.current

    val primary = remember(pdf) { PaneController(docId, pdf, scope, density) }
    var second by remember { mutableStateOf<Pane?>(null) }
    var active by remember { mutableIntStateOf(0) }
    val c = if (active == 1) second?.c ?: primary else primary
    val cDocId = if (active == 1) second?.docId ?: docId else docId
    val curPage by remember(c) { androidx.compose.runtime.derivedStateOf { c.currentPage } }

    val theme = rs.theme ?: settings.themeFor(doc.category)
    val mode = rs.mode ?: settings.modeFor(doc.category)
    val crop = rs.crop ?: settings.autoCrop

    var chrome by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<String?>(null) }
    var navTab by remember { mutableIntStateOf(0) }
    var showThumbs by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var noteAppend by remember { mutableStateOf<String?>(null) }
    var notePage by remember { mutableIntStateOf(-1) }
    var hlDialog by remember { mutableStateOf<Highlight?>(null) }
    var resumeBanner by remember { mutableStateOf(startPage == null && rs.lastOpened > 0 && rs.page > 0) }
    var addBanner by remember { mutableStateOf(!doc.inLibrary) }
    var adopting by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(settings.brightness) }
    var brightnessShownAt by remember { mutableLongStateOf(0L) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var selectionTick by remember { mutableIntStateOf(0) }
    var reviewPicker by remember { mutableStateOf(false) }
    var undoHint by remember { mutableStateOf<String?>(null) }
    var cardDraft by remember { mutableStateOf<CardDraft?>(null) }
    var dictWord by remember { mutableStateOf<String?>(null) }
    var maskDelete by remember { mutableStateOf<Pair<com.nusha.okuyucu.data.Mask, PaneController>?>(null) }
    var insertAsk by remember { mutableStateOf(false) }
    var ocrProgress by remember { mutableFloatStateOf(-1f) }
    var translateText by remember { mutableStateOf<String?>(null) }
    var cardMade by remember { mutableLongStateOf(0L) }
    val sessionSeen = remember { mutableSetOf<Int>() }
    var sessionSecs by remember { mutableLongStateOf(0L) }
    val startCounts = remember {
        val s0 = App.store.state.value; val d0 = s0.dataOf(docId)
        listOf(d0.highlights.size, d0.notes.size, d0.pageTags.size, s0.cards.count { it.docId == docId })
    }
    var summary by remember { mutableStateOf<SessionInfo?>(null) }
    val cPdf = if (active == 1) second?.pdf ?: pdf else pdf
    fun exit() {
        if (sessionSecs >= 60 || sessionSeen.size >= 3) {
            val s1 = App.store.state.value; val d1 = s1.dataOf(docId)
            summary = SessionInfo(
                seconds = sessionSecs, pages = sessionSeen.size,
                firstPage = sessionSeen.minOrNull() ?: 0, lastPage = sessionSeen.maxOrNull() ?: 0,
                highlights = (d1.highlights.size - startCounts[0]).coerceAtLeast(0),
                notes = (d1.notes.size - startCounts[1]).coerceAtLeast(0),
                marks = (d1.pageTags.size - startCounts[2]).coerceAtLeast(0),
                cards = (s1.cards.count { it.docId == docId } - startCounts[3]).coerceAtLeast(0),
            )
        } else nav.pop()
    }
    fun regionHandler(pc: PaneController, id: String, p: PdfDoc): (RegionMode, Int, FloatArray) -> Unit = { m, page, r ->
        if (m == RegionMode.CARD) { cardDraft = CardDraft(id, p, page, r, ""); pc.regionMode = null }
        else { pc.addMask(page, r); pc.testMode = true; haptic() }
    }
    LaunchedEffect(primary) { primary.onRegion = regionHandler(primary, docId, pdf) }
    LaunchedEffect(second) { second?.let { it.c.onRegion = regionHandler(it.c, it.docId, it.pdf) } }
    LaunchedEffect(undoHint) { if (undoHint != null) { delay(4500); undoHint = null } }
    val zoomed by remember(c) { androidx.compose.runtime.derivedStateOf { c.zoom > 1.05f } }

    val outline by produceState(emptyList<OutlineItem>(), pdf) { value = pdf.outline() }
    val tts = remember { TtsController(context, scope) }
    val tagColors = lib.tags.associate { it.id to it.color.toColor() }

    // ---- Yapılandırma ----
    LaunchedEffect(mode, crop) { primary.configure(mode, crop) }
    LaunchedEffect(lib.data[docId]) { primary.setDocData(lib.dataOf(docId)) }
    LaunchedEffect(second, lib.data[second?.docId]) { second?.let { it.c.setDocData(lib.dataOf(it.docId)) } }
    LaunchedEffect(second, mode, crop) { second?.c?.configure(mode, crop) }
    LaunchedEffect(primary) {
        if (startPage != null) primary.requestRestore(com.nusha.okuyucu.data.ReadingState(page = startPage))
        else primary.requestRestore(rs)
        App.store.updateState(docId) { it.copy(lastOpened = System.currentTimeMillis()) }
    }
    LaunchedEffect(resumeBanner) { if (resumeBanner) { delay(5000); resumeBanner = false } }

    // ---- Okuma durumunu kaydet ----
    LaunchedEffect(primary) {
        snapshotFlow { if (primary.ready) primary.snapshot() else null }
            .debounce(700)
            .collect { s ->
                if (s == null) return@collect
                App.store.updateState(docId) { old ->
                    old.copy(page = s.page, zoom = s.zoom, fracX = s.fracX, fracY = s.fracY,
                        lastOpened = System.currentTimeMillis(),
                        finished = old.finished || s.page >= primary.pageCount - 1,
                        finishedAt = if (!old.finished && s.page >= primary.pageCount - 1) System.currentTimeMillis() else old.finishedAt)
                }
            }
    }

    // ---- İstatistik takibi ----
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(primary) {
        val seen = HashSet<Int>()
        var secs = 0L
        var pages = 0
        var lastFlush = System.currentTimeMillis()
        launch {
            snapshotFlow { primary.currentPage }.distinctUntilChanged().collect { p ->
                if (primary.ready && seen.add(p)) pages++
                if (primary.ready) sessionSeen.add(p)
            }
        }
        try {
            while (true) {
                delay(1000)
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                    (System.currentTimeMillis() - lastInteraction < 180_000 || tts.playing)) { secs++; sessionSecs++ }
                if (System.currentTimeMillis() - lastFlush > 20_000) {
                    App.store.addReading(docId, secs, pages)
                    secs = 0; pages = 0; lastFlush = System.currentTimeMillis()
                }
            }
        } finally {
            App.store.addReading(docId, secs, pages)
        }
    }

    // ---- Pencere: tam ekran, ekran açık, yön ----
    DisposableEffect(activity, chrome, theme) {
        val w = activity?.window
        if (w != null) {
            val ctl = WindowCompat.getInsetsController(w, view)
            ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (chrome) ctl.show(WindowInsetsCompat.Type.systemBars()) else ctl.hide(WindowInsetsCompat.Type.systemBars())
            ctl.isAppearanceLightStatusBars = false
            ctl.isAppearanceLightNavigationBars = theme != ReaderTheme.NIGHT
        }
        onDispose { }
    }
    DisposableEffect(activity, settings.keepScreenOn, settings.orientation) {
        val w = activity?.window
        if (settings.keepScreenOn) w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prevOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = when (settings.orientation) {
            OrientationLock.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            OrientationLock.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationLock.NONE -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        App.readerActive.value = true
        onDispose {
            w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = prevOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            App.readerActive.value = false
            activity?.window?.let { WindowCompat.getInsetsController(it, view).show(WindowInsetsCompat.Type.systemBars()) }
        }
    }
    LaunchedEffect(brightness) {
        activity?.window?.let { w ->
            val lp = w.attributes
            lp.screenBrightness = if (brightness < 0) WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE else brightness.coerceIn(0.02f, 1f)
            w.attributes = lp
        }
        delay(800)
        App.settings.update { it.copy(brightness = brightness) }
    }
    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.let { w ->
                val lp = w.attributes; lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE; w.attributes = lp
            }
            tts.shutdown()
            primary.dispose()
            second?.let { it.c.dispose(); if (it.owned) it.pdf.close() }
        }
    }
    LaunchedEffect(settings.ttsRate) { tts.rate = settings.ttsRate }

    // ---- Ses tuşları ----
    LaunchedEffect(Unit) {
        App.volumeKeys.collect { d -> if (d > 0) c.next() else c.prev() }
    }

    // ---- Geri tuşu ----
    BackHandler {
        when {
            showThumbs -> showThumbs = false
            c.selection != null -> c.clearSelection()
            summary != null -> summary = null
            c.regionMode != null -> { c.regionMode = null; c.regionCancel() }
            c.inkTool != null -> c.inkTool = null
            searchOpen -> { searchOpen = false; c.clearSearch() }
            tts.page >= 0 -> tts.stop()
            else -> exit()
        }
    }

    // ---- Dışa aktarma ----
    val exportPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            App.toast("PDF hazırlanıyor…")
            val ok = App.backup.exportAnnotatedPdf(cDocId, uri)
            App.toast(if (ok) "Çizimlerle birlikte PDF kaydedildi" else "PDF kaydedilemedi")
        }
    }
    val summaryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch { App.toast(if (SummaryPdf.export(context, cDocId, uri)) "Vurgu özeti PDF'i kaydedildi" else "PDF kaydedilemedi") }
    }
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok && AudioNotes.start(context, cDocId)) App.toast("Ders kaydı başladı · notlar kayda bağlanıyor") else if (!ok) App.toast("Mikrofon izni gerekli")
    }
    val exportNotes = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch {
            val ok = App.backup.exportNotes(cDocId, uri)
            App.toast(if (ok) "Notlar dışa aktarıldı" else "Dışa aktarılamadı")
        }
    }

    fun callbacksFor(index: Int, pc: PaneController, pDoc: String) = object : ViewportCallbacks {
        override fun onTapCenter() { chrome = !chrome }
        override fun onInteraction() { active = index; lastInteraction = System.currentTimeMillis(); if (resumeBanner) resumeBanner = false }
        override fun onNoteTap(page: Int) { active = index; notePage = page; noteAppend = null }
        override fun onHighlightTap(h: Highlight) { active = index; hlDialog = h }
        override fun onBrightness(delta: Float) {
            val base = if (brightness < 0) 0.5f else brightness
            brightness = (base + delta).coerceIn(0.02f, 1f)
            brightnessShownAt = System.currentTimeMillis()
        }
        override fun onSelection() { selectionTick++; if (pc.selection != null) haptic() }
        override fun onMaskLong(m: com.nusha.okuyucu.data.Mask) { active = index; haptic(); maskDelete = m to pc }
    }

    val readerBg = readerColors(theme, mode == ReadMode.PAGED).bg
    Box(Modifier.fillMaxSize().background(readerBg)) {
        // ---- Panolar ----
        val sp = second
        if (sp == null) {
            PdfViewport(primary, theme, settings.tapZones, tagColors, callbacksFor(0, primary, docId), focusBand = settings.focusSize)
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val horizontal = maxWidth > maxHeight
                val total = if (horizontal) constraints.maxWidth.toFloat() else constraints.maxHeight.toFloat()
                val divider = 14.dp
                val content: @Composable (Modifier, Modifier) -> Unit = { m1, m2 ->
                    Box(m1) { PdfViewport(primary, theme, settings.tapZones, tagColors, callbacksFor(0, primary, docId), focusBand = settings.focusSize) ; ActiveMark(active == 0) }
                    Box(
                        (if (horizontal) Modifier.fillMaxHeight().width(divider) else Modifier.fillMaxWidth().height(divider))
                            .background(MaterialTheme.colorScheme.surface)
                            .pointerInput(horizontal, total) {
                                detectDragGestures { ch, drag ->
                                    ch.consume()
                                    val d = if (horizontal) drag.x else drag.y
                                    splitFraction = (splitFraction + d / total).coerceIn(0.2f, 0.8f)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            (if (horizontal) Modifier.size(4.dp, 40.dp) else Modifier.size(40.dp, 4.dp))
                                .clip(CircleShape).background(extra.muted.copy(alpha = 0.6f))
                        )
                    }
                    Box(m2) { PdfViewport(sp.c, theme, settings.tapZones, tagColors, callbacksFor(1, sp.c, sp.docId), focusBand = settings.focusSize); ActiveMark(active == 1) }
                }
                if (horizontal) Row(Modifier.fillMaxSize()) {
                    content(Modifier.weight(splitFraction).fillMaxHeight(), Modifier.weight(1f - splitFraction).fillMaxHeight())
                } else Column(Modifier.fillMaxSize()) {
                    content(Modifier.weight(splitFraction).fillMaxWidth(), Modifier.weight(1f - splitFraction).fillMaxWidth())
                }
            }
        }

        // ---- Seçim menüsü ----
        @Suppress("UNUSED_EXPRESSION") selectionTick
        val sel = c.selection
        if (sel != null && c.inkTool == null) {
            val hp = c.handlePositions()
            if (hp != null) {
                val y = (minOf(hp.first.y, hp.second.y) - 112 * density).let { if (it < 70 * density) maxOf(hp.first.y, hp.second.y) + 36 * density else it }
                SelectionBar(
                    Modifier.offset { IntOffset(0, y.roundToInt()) }.fillMaxWidth().padding(horizontal = 16.dp),
                    onCopy = { clipboard.setText(AnnotatedString(sel.text)); App.toast("Kopyalandı"); c.clearSelection() },
                    current = c.selectedHighlights().map { it.color }.toSet(),
                    onHighlight = { col -> val had = c.selectedHighlights().isNotEmpty(); c.highlightSelection(col); haptic(); undoHint = if (had) "Vurgu rengi değişti" else "Vurgulandı" },
                    onRemove = { if (c.removeSelectedHighlights()) { haptic(); undoHint = "Vurgu kaldırıldı" } },
                    onNote = { notePage = sel.page; noteAppend = sel.text; c.clearSelection() },
                    onDict = { dictWord = sel.text; c.clearSelection() },
                    onTranslate = { val tx = sel.text; c.clearSelection(); if (!com.nusha.okuyucu.eco.Eco.translate(context, tx)) translateText = tx },
                    onCard = {
                        c.selectionRect()?.let { (pg, r) -> cardDraft = CardDraft(cDocId, cPdf, pg, r, sel.text) }
                        c.clearSelection()
                    },
                )
            }
        }

        // ---- Bölge seçme ipucu ----
        val rm = c.regionMode
        if (rm != null) {
            Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp)) {
                Glass(shape = RoundedCornerShape(20.dp)) {
                    Row(Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (rm == RegionMode.CARD) "Kart için formülün etrafını parmağınla çerçevele"
                            else "Kapatmak istediğin yerleri çerçevele",
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f, fill = false),
                        )
                        TextButton(onClick = { c.regionMode = null; c.regionCancel() }) { Text(if (rm == RegionMode.MASK) "Bitti" else "Vazgeç") }
                    }
                }
            }
        } else if (c.testMode && !chrome) {
            val count = c.data.masks.count { true }
            Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(10.dp)) {
                Glass(shape = RoundedCornerShape(50)) {
                    Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Kendini test et · $count bant", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = {
                            val ids = c.data.masks.map { it.id }
                            if (c.revealed.size < ids.size) { c.revealed.clear(); c.revealed.addAll(ids) } else c.revealed.clear()
                        }) { Text(if (c.revealed.size < c.data.masks.size) "Hepsini aç" else "Hepsini kapat") }
                        TextButton(onClick = { c.testMode = false; c.revealed.clear() }) { Text("Çık") }
                    }
                }
            }
        }

        // ---- Pomodoro rozeti (menüler kapalıyken de) ----
        val pomo by App.pomodoro.state.collectAsState()
        if (pomo.phase != PomoPhase.IDLE && !chrome) {
            Row(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(10.dp).clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)).clickable { sheet = "pomo" }.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Timer, null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(formatMs(pomo.remainingMs), style = MaterialTheme.typography.labelMedium.merge(TabularNums), color = Color.White)
            }
        }

        // ---- Parlaklık göstergesi ----
        var now by remember { mutableLongStateOf(0L) }
        LaunchedEffect(brightnessShownAt) { now = System.currentTimeMillis(); delay(1200); now = System.currentTimeMillis() }
        AnimatedVisibility(now - brightnessShownAt < 1100 && brightnessShownAt > 0, Modifier.align(Alignment.CenterStart).padding(start = 28.dp), enter = fadeIn(), exit = fadeOut()) {
            Column(
                Modifier.clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(alpha = 0.6f)).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Outlined.BrightnessMedium, null, tint = Color.White)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.size(6.dp, 110.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight(brightness.coerceIn(0.02f, 1f)).clip(CircleShape).background(Color.White))
                }
                Spacer(Modifier.height(6.dp))
                Text("%${(brightness.coerceIn(0f, 1f) * 100).toInt()}", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }

        // ---- Üst çubuk ----
        AnimatedVisibility(chrome && c.inkTool == null, Modifier.align(Alignment.TopCenter), enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            if (searchOpen) SearchBar(c, onClose = { searchOpen = false; c.clearSearch() })
            else TopBar(
                c = c, cur = curPage, theme = theme,
                title = lib.docs[cDocId]?.title ?: doc.title,
                bookmarked = curPage in c.data.bookmarks,
                hasTags = c.data.pageTags[curPage].orEmpty().isNotEmpty(),
                hasNote = c.data.notes.any { it.page == curPage },
                onBack = { exit() },
                onSearch = { searchOpen = true },
                onBookmark = {
                    val p = curPage
                    App.store.updateData(cDocId) { d -> d.copy(bookmarks = if (p in d.bookmarks) d.bookmarks - p else d.bookmarks + p) }
                    haptic()
                },
                onTag = { sheet = "tag" },
                onNote = { notePage = curPage; noteAppend = null },
                onNavigator = { navTab = if (outline.isNotEmpty()) 0 else 2; sheet = "nav" },
                onThumbs = { showThumbs = true },
                onTheme = {
                    val next = when (theme) { ReaderTheme.DAY -> ReaderTheme.SEPIA; ReaderTheme.SEPIA -> ReaderTheme.GREEN; ReaderTheme.GREEN -> ReaderTheme.NIGHT; ReaderTheme.NIGHT -> ReaderTheme.DAY }
                    App.store.updateState(docId) { it.copy(theme = next) }
                },
                onMode = {
                    val next = if (mode == ReadMode.PAGED) ReadMode.SCROLL else ReadMode.PAGED
                    App.store.updateState(docId) { it.copy(mode = next) }
                    App.toast(if (next == ReadMode.PAGED) "Kitap modu: sayfaları yana çevir" else "Kaydırma modu: aşağı kaydır")
                },
                onMore = { sheet = "options" },
            )
        }

        // ---- Sayfanın notu ----
        val sayfaNotu = c.data.notes.firstOrNull { it.page == curPage && it.text.isNotBlank() }
        AnimatedVisibility(chrome && c.inkTool == null && !searchOpen && tts.page < 0 && sayfaNotu != null, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 22.dp, bottom = 104.dp), enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut()) {
            sayfaNotu?.let { n -> Column(Modifier.width(200.dp).graphicsLayer { rotationZ = -2f }.background(com.nusha.okuyucu.ui.yeni.Mv.sari).clickable { notePage = curPage; noteAppend = null }.padding(16.dp, 14.dp)) {
                com.nusha.okuyucu.ui.yeni.Yazi("Notun", 15, com.nusha.okuyucu.ui.yeni.Mv.soluk, true); com.nusha.okuyucu.ui.yeni.Yazi(n.text, 17, com.nusha.okuyucu.ui.yeni.Mv.murekkep, satir = 4) } }
        }

        // ---- Alt çubuk ----
        AnimatedVisibility(chrome && c.inkTool == null && !searchOpen, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            BottomBar(Modifier,
                vurgu = { if (c.inkColor == InkColors[0]) c.inkColor = InkColors[5]; c.inkTool = InkTool.MARKER; chrome = false },
                kalem = { c.inkTool = InkTool.PEN; chrome = false },
                kart = { c.regionMode = RegionMode.CARD; chrome = false; App.toast("Kartın cevabı olacak alanı parmağınla çerçevele") },
                ses = { startTts(tts, c, if (active == 1) second?.pdf ?: pdf else pdf) },
                sor = { nav.push(com.nusha.okuyucu.ui.Screen.Sor(cDocId)) },
            )
        }

        // ---- Arama (menü kapalıyken de görünsün) ----
        if (searchOpen && !chrome) Box(Modifier.align(Alignment.TopCenter)) { SearchBar(c, onClose = { searchOpen = false; c.clearSearch() }) }

        // ---- Çizim araç çubuğu ----
        AnimatedVisibility(c.inkTool != null, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            InkBar(c, onDone = { c.inkTool = null })
        }

        // ---- Sesli okuma paneli ----
        AnimatedVisibility(tts.page >= 0 && c.inkTool == null, Modifier.align(Alignment.BottomCenter).padding(bottom = if (chrome) 96.dp else 0.dp), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            TtsBar(tts, settings.ttsRate)
        }

        // ---- Devam şeridi ----
        AnimatedVisibility(resumeBanner && !chrome, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            Banner(
                text = "Sayfa ${rs.page + 1}'den devam ediliyor",
                action = "Baştan başla",
                onAction = { primary.goTo(0); resumeBanner = false },
                onClose = { resumeBanner = false },
            )
        }

        // ---- Kitaplığa ekle önerisi ----
        AnimatedVisibility(addBanner && !resumeBanner && !chrome && lib.docs[docId]?.inLibrary == false, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            Banner(
                text = "Bu PDF kitaplığında değil",
                action = "Kitaplığa ekle",
                icon = Icons.Outlined.LibraryAdd,
                onAction = { adopting = true },
                onClose = { addBanner = false },
            )
        }

        // ---- Yakınlaştırmayı sıfırla ----
        AnimatedVisibility(zoomed && c.inkTool == null && !chrome, Modifier.align(Alignment.BottomCenter), enter = fadeIn() + slideInVertically { it }, exit = fadeOut() + slideOutVertically { it }) {
            Box(Modifier.navigationBarsPadding().padding(bottom = 18.dp)) {
                Glass(shape = RoundedCornerShape(50)) {
                    Row(
                        Modifier.clickable { c.resetZoom() }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.FitScreen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ekrana sığdır · %${(c.zoom * 100).roundToInt()}", style = MaterialTheme.typography.labelLarge.merge(TabularNums))
                    }
                }
            }
        }

        // ---- Geri al şeridi ----
        AnimatedVisibility(undoHint != null, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            Banner(
                text = undoHint ?: "",
                action = "Geri al",
                onAction = { c.undo(); undoHint = null },
                onClose = { undoHint = null },
            )
        }

        // ---- Kalemle dikdörtgen çizildi: formül kartına dönüştür ----
        val rs2 = c.rectSuggest
        LaunchedEffect(rs2) { if (rs2 != null) { delay(7000); if (c.rectSuggest === rs2) c.rectSuggest = null } }
        AnimatedVisibility(rs2 != null && c.inkTool != null, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp), enter = fadeIn() + slideInVertically { -it }, exit = fadeOut()) {
            Glass(shape = RoundedCornerShape(50)) {
                Row(Modifier.clickable { rs2?.let { (pg, r) -> cardDraft = CardDraft(cDocId, cPdf, pg, r, ""); c.rectSuggest = null } }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Style, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("  Çerçeveyi formül kartına dönüştür", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        LaunchedEffect(cardMade) { if (cardMade > 0) { delay(2600); cardMade = 0 } }
        AnimatedVisibility(cardMade > 0, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp), enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut()) {
            Row(Modifier.clip(CircleShape).background(com.nusha.okuyucu.ui.theme.NC.Good).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text("  Karta dönüştü", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
        if (ocrProgress >= 0f) Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 60.dp)) {
            Glass(shape = RoundedCornerShape(50)) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(progress = { ocrProgress }, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("  Sayfalar tanınıyor · %${(ocrProgress * 100).roundToInt()}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        // ---- Ders kaydı rozeti ----
        if (AudioNotes.recId != null) {
            LaunchedEffect(Unit) { while (true) { AudioNotes.elapsed = AudioNotes.current(AudioNotes.recDoc ?: "")?.second ?: 0; delay(1000) } }
            Row(
                Modifier.align(Alignment.TopStart).statusBarsPadding().padding(10.dp).clip(CircleShape).background(Color(0xCCE0567A))
                    .clickable { AudioNotes.stop(context) }.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                Text("  Kayıt ${AudioNotes.fmt(AudioNotes.elapsed)}", style = MaterialTheme.typography.labelMedium.merge(TabularNums), color = Color.White)
            }
        }
        // ---- Alt bilgi: sayfa ve oturum süresi ----
        if (!chrome && c.inkTool == null && tts.page < 0) Text(
            "s. ${curPage + 1} / ${c.pageCount} · ${sessionSecs / 60} dk",
            style = MaterialTheme.typography.labelSmall.merge(TabularNums), color = if (extra.isDark || theme == ReaderTheme.NIGHT) Color.White.copy(alpha = 0.55f) else Color(0x991A1E3A),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 4.dp),
        )

        if (showThumbs) ThumbnailGrid(c, onPick = { c.goTo(it); showThumbs = false }, onDismiss = { showThumbs = false })
    }

    // ---- Sayfalar / pencereler ----
    when (sheet) {
        "nav" -> NavigatorSheet(c, if (active == 1 && second?.docId != docId) emptyList() else outline, navTab, onPick = { c.goTo(it); sheet = null }, onDismiss = { sheet = null })
        "tag" -> TagSheet(c, curPage, onDismiss = { sheet = null })
        "pomo" -> PomodoroSheet(onDismiss = { sheet = null })
        "split" -> SplitChooser(docId, onPick = { id ->
            sheet = null
            scope.launch {
                val file = App.store.fileFor(id)
                val p2 = runCatching { PdfDoc.open(file, File(App.store.metaDir, "$id.meta")) }.getOrNull()
                if (p2 == null) { App.toast("Belge açılamadı"); return@launch }
                val pc = PaneController(id, p2, scope, density)
                pc.setDocData(App.store.state.value.dataOf(id))
                pc.configure(mode, crop)
                pc.requestRestore(if (id == docId) primary.snapshot().copy(zoom = 1f) else App.store.state.value.state(id))
                second = Pane(pc, id, p2, true)
                active = 1
            }
        }, onDismiss = { sheet = null })
        "options" -> OptionsSheet(
            c = c, category = doc.category, theme = theme,
            onTheme = { t -> App.store.updateState(docId) { it.copy(theme = t) } },
            onMode = { m -> App.store.updateState(docId) { it.copy(mode = m) } },
            onCrop = { v -> App.store.updateState(docId) { it.copy(crop = v) } },
            onRotate = { all ->
                val p = curPage
                App.store.updateData(cDocId) { d ->
                    val key = if (all) -1 else p
                    val n = ((d.rotations[key] ?: 0) + 90) % 360
                    d.copy(rotations = if (n == 0) d.rotations - key else d.rotations + (key to n))
                }
            },
            onSplit = {
                if (second != null) {
                    second?.let { it.c.dispose(); if (it.owned) it.pdf.close() }
                    second = null; active = 0; sheet = null
                } else sheet = "split"
            },
            splitActive = second != null,
            onTts = { sheet = null; startTts(tts, c, if (active == 1) second?.pdf ?: pdf else pdf) },
            onPomodoro = { sheet = "pomo" },
            onReview = { sheet = null; reviewPicker = true },
            onExportPdf = { sheet = null; exportPdf.launch("${lib.docs[cDocId]?.title ?: "belge"} (notlu).pdf") },
            onExportNotes = { sheet = null; exportNotes.launch("${lib.docs[cDocId]?.title ?: "belge"} - notlar.txt") },
            onCardRegion = { sheet = null; c.inkTool = null; c.regionMode = RegionMode.CARD; chrome = false },
            onMaskRegion = { sheet = null; c.inkTool = null; c.regionMode = RegionMode.MASK; c.testMode = true; chrome = false },
            onTestMode = { c.testMode = !c.testMode; c.revealed.clear(); if (c.testMode && c.data.masks.isEmpty()) App.toast("Henüz bant yok. “Test bandı ekle” ile cevapların üstünü kapat.") },
            onFocus = { c.focus = !c.focus; sheet = null; if (c.focus) App.toast("Odak bandını sağdaki tutamaçtan sürükleyebilirsin") },
            focusSize = settings.focusSize,
            onFocusSize = { v -> App.settings.update { it.copy(focusSize = v) } },
            onDismiss = { sheet = null },
            studio = { key ->
                sheet = null
                when (key) {
                    "summary" -> summaryLauncher.launch("${lib.docs[cDocId]?.title ?: "belge"} - vurgu özeti.pdf")
                    "insert" -> insertAsk = true
                    "rec" -> if (AudioNotes.recId != null) AudioNotes.stop(context) else if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        if (AudioNotes.start(context, cDocId)) App.toast("Ders kaydı başladı · notlar kayda bağlanıyor") else App.toast("Kayıt başlatılamadı")
                    } else micPerm.launch(android.Manifest.permission.RECORD_AUDIO)
                    "ocr" -> scope.launch {
                        ocrProgress = 0f
                        val n = runCatching { Ocr.run(context, cPdf, cDocId) { ocrProgress = it } }.getOrElse { App.toast("OCR çalıştırılamadı"); -1 }
                        ocrProgress = -1f
                        if (n >= 0) App.toast(if (n == 0) "Taranmış sayfa bulunamadı; belge zaten aranabilir" else "$n sayfa tanındı · artık aranabilir")
                    }
                }
            },
        )
    }
    if (notePage >= 0) NoteSheet(c, notePage, noteAppend, onDismiss = { notePage = -1; noteAppend = null })
    hlDialog?.let { h ->
        AlertDialog(
            onDismissRequest = { hlDialog = null }, shape = RoundedCornerShape(28.dp),
            title = { Text("Vurgu") },
            text = { Text("“" + h.text.trim().replace(Regex("\\s+"), " ").take(400) + "”", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Row {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(h.text)); App.toast("Kopyalandı"); hlDialog = null }) { Text("Kopyala") }
                    TextButton(onClick = { notePage = h.page; noteAppend = h.text; hlDialog = null }) { Text("Nota ekle") }
                }
            },
            dismissButton = { TextButton(onClick = { c.deleteHighlight(h); hlDialog = null; undoHint = "Vurgu silindi" }) { Text("Sil", color = MaterialTheme.colorScheme.error) } },
        )
    }
    if (adopting) DestinationDialog("Kitaplığa ekle", "Ekle", com.nusha.okuyucu.data.Category.BOOK, null, onDismiss = { adopting = false }) { cat, folder ->
        adopting = false; addBanner = false
        scope.launch {
            App.importer.adoptExternal(docId, cat, folder)
            App.toast("Kitaplığa eklendi: " + if (cat == Category.BOOK) "Kitaplar" else "Dersler")
        }
    }
    cardDraft?.let { d ->
        val before = remember { App.store.state.value.cards.size }
        CardCreateDialog(d.pdf, d.docId, d.page, d.rect, d.text) { cardDraft = null; if (App.store.state.value.cards.size > before) cardMade = System.currentTimeMillis() }
    }
    dictWord?.let { w -> DictSheet(w, cDocId) { dictWord = null } }
    translateText?.let { tx -> TranslateSheet(tx, cDocId) { translateText = null } }
    if (insertAsk) AlertDialog(
        onDismissRequest = { insertAsk = false }, shape = RoundedCornerShape(28.dp),
        title = { Text("Araya not sayfası") },
        text = { Text("Sayfa ${curPage + 1}'in arkasına eklenecek sayfa türünü seç. Notların ve işaretlerin yeni sayfa düzenine göre kayar.") },
        confirmButton = {
            Row {
                PageInsert.Kind.entries.forEach { k ->
                    TextButton(onClick = {
                        insertAsk = false
                        val at = curPage + 1
                        scope.launch {
                            App.toast("Sayfa ekleniyor…")
                            if (PageInsert.insert(cDocId, at, k)) { App.toast("${k.label} sayfa eklendi"); nav.replaceTop(com.nusha.okuyucu.ui.Screen.Reader(docId, at)); App.reloadDoc(docId) } else App.toast("Bu PDF'e sayfa eklenemedi")
                        }
                    }) { Text(k.label) }
                }
            }
        },
        dismissButton = { TextButton(onClick = { insertAsk = false }) { Text("Vazgeç") } },
    )
    maskDelete?.let { (m, pc) ->
        AlertDialog(
            onDismissRequest = { maskDelete = null }, shape = RoundedCornerShape(28.dp),
            title = { Text("Bant silinsin mi?") },
            text = { Text("Bu kapatma bandı kaldırılacak.") },
            confirmButton = { TextButton(onClick = { pc.deleteMask(m); maskDelete = null }) { Text("Sil", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { maskDelete = null }) { Text("Vazgeç") } },
        )
    }
    summary?.let { info ->
        SessionSummarySheet(doc.title, info, onClose = { summary = null; nav.pop() }, onContinue = { summary = null })
    }
    if (reviewPicker) ReviewTagPicker(listOf(cDocId), lib.docs[cDocId]?.title ?: "", onDismiss = { reviewPicker = false }) { ids, tags ->
        reviewPicker = false
        nav.push(Screen.Review(ids, lib.docs[cDocId]?.title ?: "", tags))
    }
}

private fun startTts(tts: TtsController, c: PaneController, pdf: PdfDoc) {
    when (tts.available) {
        false -> App.toast("Türkçe ses bulunamadı. Telefon ayarlarından metin okuma (TTS) için Türkçe ses paketi yükle.")
        null -> App.toast("Ses motoru hazırlanıyor, birazdan tekrar dene.")
        true -> {
            tts.docId = c.docId; tts.onLine = { c.speakLine = it }
            tts.setVoice(App.settings.value.ttsVoice)
            tts.start(pdf, c.currentPage) { p -> if (c.currentPage != p) c.goTo(p, animate = true) }
        }
    }
}

@Composable
private fun ActiveMark(on: Boolean) {
    if (on) Box(Modifier.fillMaxSize().border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)))
}

@Composable
private fun Glass(modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(24.dp), content: @Composable () -> Unit) {
    val extra = LocalExtra.current
    Box(
        modifier.shadow(18.dp, shape, ambientColor = extra.shadow, spotColor = extra.shadow)
            .clip(shape).background(extra.glass).border(1.dp, extra.cardBorder, shape)
    ) { content() }
}

@Composable
private fun BarIcon(icon: ImageVector, desc: String, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** Mavi üst şerit: geri, ad, sayfa. Sayfaya dokununca araçlar açılır. */
@Composable
private fun TopBar(
    c: PaneController, cur: Int, theme: ReaderTheme, title: String, bookmarked: Boolean, hasTags: Boolean, hasNote: Boolean,
    onBack: () -> Unit, onSearch: () -> Unit, onBookmark: () -> Unit, onTag: () -> Unit, onNote: () -> Unit,
    onNavigator: () -> Unit, onThumbs: () -> Unit, onTheme: () -> Unit, onMode: () -> Unit, onMore: () -> Unit,
) {
    var acik by rememberSaveable { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableFloatStateOf(0f) }
    val sari = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxWidth().background(com.nusha.okuyucu.ui.yeni.Mv.zemin).statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BarIcon(Icons.AutoMirrored.Outlined.ArrowBack, "Geri", onClick = onBack)
            com.nusha.okuyucu.ui.yeni.Yazi(title, 18, kalin = true, modifier = Modifier.weight(1f).padding(horizontal = 6.dp), satir = 1, hiza = TextAlign.Center)
            Row(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Sayfa ve araçlar") { acik = !acik }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                com.nusha.okuyucu.ui.yeni.Yazi("${cur + 1}", 18, sari, true)
                Icon(if (acik) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, "Araçlar", tint = sari, modifier = Modifier.size(20.dp))
            }
        }
        AnimatedVisibility(acik) {
            Column(Modifier.fillMaxWidth().background(com.nusha.okuyucu.ui.yeni.Mv.nav).padding(horizontal = 14.dp, vertical = 8.dp)) {
                val total = c.pageCount
                if (dragging) Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) { Thumb(c, sliderValue.roundToInt(), Modifier.width(90.dp)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${(if (dragging) sliderValue.roundToInt() else cur) + 1}", style = MaterialTheme.typography.labelLarge.merge(TabularNums), color = Color.White, modifier = Modifier.widthIn(min = 30.dp))
                    Slider(
                        value = if (dragging) sliderValue else cur.toFloat(),
                        onValueChange = { dragging = true; sliderValue = it },
                        onValueChangeFinished = { c.goTo(sliderValue.roundToInt()); dragging = false },
                        valueRange = 0f..(total - 1).coerceAtLeast(1).toFloat(),
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                        colors = SliderDefaults.colors(inactiveTrackColor = com.nusha.okuyucu.ui.yeni.Mv.izgara),
                    )
                    Text("$total", style = MaterialTheme.typography.labelLarge.merge(TabularNums), color = LocalExtra.current.muted)
                }
                val w = Color.White
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BarIcon(Icons.Outlined.Search, "Ara", w, onSearch)
                    BarIcon(if (bookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder, "Yer imi", if (bookmarked) sari else w, onBookmark)
                    BarIcon(Icons.Outlined.Label, "Etiket", if (hasTags) sari else w, onTag)
                    BarIcon(Icons.AutoMirrored.Outlined.StickyNote2, "Not", if (hasNote) sari else w, onNote)
                    BarIcon(Icons.AutoMirrored.Outlined.FormatListBulleted, "İçindekiler", w, onNavigator)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BarIcon(Icons.Outlined.GridView, "Küçük resimler", w, onThumbs)
                    BarIcon(when (theme) { ReaderTheme.DAY -> Icons.Outlined.LightMode; ReaderTheme.SEPIA -> Icons.Outlined.WbTwilight; ReaderTheme.GREEN -> Icons.Outlined.Eco; ReaderTheme.NIGHT -> Icons.Outlined.DarkMode }, "Kâğıt rengi", w, onTheme)
                    BarIcon(if (c.mode == ReadMode.PAGED) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, "Sayfa geçişi", w, onMode)
                    BarIcon(Icons.Outlined.MoreHoriz, "Daha fazla", w, onMore)
                    Spacer(Modifier.width(44.dp))
                }
            }
        }
    }
}

/** Beş araç: vurgula, kalem, karta çevir, sesli oku, sor. */
@Composable
private fun BottomBar(modifier: Modifier, vurgu: () -> Unit, kalem: () -> Unit, kart: () -> Unit, ses: () -> Unit, sor: () -> Unit) {
    Row(modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp).fillMaxWidth().height(68.dp).then(with(com.nusha.okuyucu.ui.yeni.Mv) { Modifier.cam0(RoundedCornerShape(34.dp)) }), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        listOf(Triple("Vurgula", "M4 20h16M7 15l9 -11 4 4 -9 9H7z", vurgu), Triple("Karta çevir", "M5 7H15Q16 7 16 8V19Q16 20 15 20H5Q4 20 4 19V8Q4 7 5 7ZM8 7V4h12v13h-4", kart), Triple("Sor", "M4 5h16v11H11l-5 4v-4H4z", sor), Triple("Sesli oku", "M4 10v4h4l5 4V6L8 10zM17 9c1.5 2 1.5 4 0 6", ses), Triple("Kalem", "M4 20l1 -5L16 4l4 4L9 19z", kalem)).forEachIndexed { i, (ad, d, f) ->
            Box(Modifier.size(52.dp).clip(CircleShape).background(if (i == 2) com.nusha.okuyucu.ui.yeni.MaviIsik else androidx.compose.ui.graphics.SolidColor(Color.Transparent)).clickable(onClickLabel = ad, onClick = f), contentAlignment = Alignment.Center) {
                com.nusha.okuyucu.ui.yeni.Cizim(24f, 24f, Modifier.width(26.dp), ad) { drawPath(com.nusha.okuyucu.ui.yeni.yol(d), if (i == 2) com.nusha.okuyucu.ui.yeni.Mv.zemin else Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(2f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) }
            }
        }
    }
}

@Composable
private fun SearchBar(c: PaneController, onClose: () -> Unit) {
    var q by remember { mutableStateOf(c.searchQuery) }
    var list by remember { mutableStateOf(false) }
    Glass(Modifier.statusBarsPadding().padding(10.dp).fillMaxWidth()) {
        Column(Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    q, { q = it }, singleLine = true, placeholder = { Text("Belgede ara") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { c.search(q) }),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f),
                )
                BarIcon(Icons.Outlined.Close, "Kapat", onClick = onClose)
            }
            if (c.searching) LinearProgressIndicator(progress = { c.searchProgress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(2.dp))
            if (c.searchQuery.isNotEmpty()) {
                Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (c.hits.isEmpty()) (if (c.searching) "Aranıyor…" else "Sonuç yok") else "${c.hits.size} sonuç · ${c.hitIndex + 1}/${c.hits.size}",
                        style = MaterialTheme.typography.labelLarge.merge(TabularNums), modifier = Modifier.weight(1f),
                    )
                    if (c.hits.isNotEmpty()) {
                        BarIcon(Icons.AutoMirrored.Outlined.FormatListBulleted, "Liste") { list = !list }
                        BarIcon(Icons.Outlined.KeyboardArrowUp, "Önceki") { c.gotoHit(c.hitIndex - 1) }
                        BarIcon(Icons.Outlined.KeyboardArrowDown, "Sonraki") { c.gotoHit(c.hitIndex + 1) }
                    }
                }
                if (list && c.hits.isNotEmpty()) {
                    val byPage = c.hits.withIndex().groupBy { it.value.page }
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().height(260.dp)) {
                        byPage.forEach { (page, items) ->
                            item(key = page) {
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { c.gotoHit(items.first().index); list = false }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text("Sayfa ${page + 1}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text("${items.size} eşleşme", style = MaterialTheme.typography.bodySmall, color = LocalExtra.current.muted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionBar(
    modifier: Modifier, current: Set<Long>, onCopy: () -> Unit, onHighlight: (Long) -> Unit, onRemove: () -> Unit,
    onNote: () -> Unit, onDict: () -> Unit, onCard: () -> Unit, onTranslate: () -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Glass(shape = RoundedCornerShape(22.dp)) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                SelAction(Icons.Outlined.ContentCopy, "Kopyala", onCopy)
                SelAction(Icons.AutoMirrored.Outlined.MenuBook, "Sözlük", onDict)
                SelAction(Icons.Outlined.Translate, "Çevir", onTranslate)
                SelAction(Icons.Outlined.Style, "Kart", onCard)
                SelAction(Icons.AutoMirrored.Outlined.StickyNote2, "Not", onNote)
            }
            Box(Modifier.fillMaxWidth(0.9f).height(1.dp).background(LocalExtra.current.cardBorder))
            Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                HighlightColors.forEach { col ->
                    val on = col in current
                    Box(
                        Modifier.padding(4.dp).size(26.dp).clip(CircleShape).background(col.toColor())
                            .border(if (on) 2.5.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .clickable { onHighlight(col) },
                        contentAlignment = Alignment.Center,
                    ) { if (on) Icon(Icons.Outlined.Check, null, tint = Color(0xFF1A1A1A), modifier = Modifier.size(15.dp)) }
                }
                if (current.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Row(
                        Modifier.clip(CircleShape).background(LocalExtra.current.subtle).clickable(onClick = onRemove)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.FormatColorReset, "Vurguyu kaldır", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Kaldır", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
          }
        }
    }
}

@Composable
private fun SelAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

class CardDraft(val docId: String, val pdf: PdfDoc, val page: Int, val rect: FloatArray, val text: String)

@Composable
private fun InkBar(c: PaneController, onDone: () -> Unit) {
    val settings by App.settings.flow.collectAsState()
    val extra = LocalExtra.current
    val ctx = LocalContext.current
    Glass(Modifier.navigationBarsPadding().padding(10.dp).fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.horizontalScroll(rememberScrollState())) {
                ToolButton(Icons.Rounded.Create, "Kalem", c.inkTool == InkTool.PEN) { c.inkTool = InkTool.PEN; c.lassoClear() }
                ToolButton(Icons.Rounded.Brush, "Fosforlu", c.inkTool == InkTool.MARKER) { c.inkTool = InkTool.MARKER; c.lassoClear(); if (c.inkColor == InkColors[0]) c.inkColor = InkColors[5] }
                ToolButton(Icons.Rounded.Gesture, "Kement", c.inkTool == InkTool.LASSO) { c.inkTool = InkTool.LASSO }
                ToolButton(Icons.Rounded.AutoFixNormal, "Silgi", c.inkTool == InkTool.ERASER) { c.inkTool = InkTool.ERASER; c.lassoClear() }
                Spacer(Modifier.width(4.dp))
                BarIcon(Icons.AutoMirrored.Outlined.Undo, "Geri al", if (c.undo.isEmpty()) extra.muted else MaterialTheme.colorScheme.onSurface) { c.undo() }
                BarIcon(Icons.AutoMirrored.Outlined.Redo, "Yinele", if (c.redo.isEmpty()) extra.muted else MaterialTheme.colorScheme.onSurface) { c.redo() }
                Box(
                    Modifier.padding(start = 4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable { c.lassoClear(); onDone() }.padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bitti", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
            val lassoActive = c.inkTool == InkTool.LASSO && c.lassoSel.isNotEmpty()
            if (c.inkTool != InkTool.ERASER && (c.inkTool != InkTool.LASSO || lassoActive)) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    InkColors.forEach { col ->
                        val sel = !lassoActive && c.inkColor == col
                        Box(
                            Modifier.padding(3.dp).size(if (sel) 30.dp else 26.dp).clip(CircleShape).background(col.toColor())
                                .border(if (sel) 3.dp else 0.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .clickable { if (lassoActive) c.lassoRecolor(col) else c.inkColor = col }
                        )
                    }
                    if (!lassoActive) {
                        Spacer(Modifier.width(6.dp))
                        listOf(0, 1, 2).forEach { w ->
                            val sel = c.inkWidth == w
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(if (sel) extra.subtle else Color.Transparent).clickable { c.inkWidth = w },
                                contentAlignment = Alignment.Center,
                            ) { Box(Modifier.size((4 + w * 5).dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface)) }
                        }
                    }
                }
            }
            if (lassoActive) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState())) {
                    Text("${c.lassoSel.size} çizim seçili · sürükleyerek taşı", style = MaterialTheme.typography.labelMedium, color = extra.muted, modifier = Modifier.padding(end = 8.dp))
                    MiniAction(Icons.Outlined.ZoomIn, "Büyüt") { c.lassoScale(1.2f) }
                    MiniAction(Icons.Outlined.ZoomOut, "Küçült") { c.lassoScale(1 / 1.2f) }
                    MiniAction(Icons.Outlined.DeleteOutline, "Sil") { c.lassoDelete() }
                    val rec = c.selectedStrokes().firstOrNull { it.recId != null }
                    if (rec != null) MiniAction(Icons.Outlined.PlayArrow, "Kaydı çal") { AudioNotes.play(ctx, rec.recId!!, rec.recMs) }
                }
            } else if (c.inkTool == InkTool.LASSO) {
                Text("Seçmek istediğin çizimlerin etrafını çiz", style = MaterialTheme.typography.bodySmall, color = extra.muted, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState())) {
                PaneController.favorites.forEach { f ->
                    Row(
                        Modifier.padding(end = 6.dp).clip(CircleShape).background(extra.subtle).clickable { c.applyFavorite(f) }.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (f.tool == InkTool.MARKER) Icons.Rounded.Brush else Icons.Rounded.Create, null, tint = f.color.toColor(), modifier = Modifier.size(16.dp))
                        Box(Modifier.padding(start = 4.dp).size((3 + f.width * 3).dp).clip(CircleShape).background(f.color.toColor()))
                    }
                }
                Row(
                    Modifier.clip(CircleShape).background(if (settings.shapeSnap) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else extra.subtle)
                        .clickable { App.settings.update { it.copy(shapeSnap = !it.shapeSnap) } }.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Category, null, tint = if (settings.shapeSnap) MaterialTheme.colorScheme.primary else extra.muted, modifier = Modifier.size(16.dp))
                    Text(" Şekil tanıma", style = MaterialTheme.typography.labelMedium, color = if (settings.shapeSnap) MaterialTheme.colorScheme.primary else extra.muted)
                }
                Text("  Tek parmakla çiz, iki parmakla kaydır", style = MaterialTheme.typography.bodySmall, color = extra.muted)
            }
        }
    }
}

@Composable
private fun MiniAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.padding(end = 6.dp).clip(CircleShape).background(LocalExtra.current.subtle).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, modifier = Modifier.size(16.dp))
        Text(" $label", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ToolButton(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val col = MaterialTheme.colorScheme.primary
    Row(
        Modifier.padding(end = 6.dp).clip(CircleShape)
            .background(if (selected) col.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) col else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        if (selected) { Spacer(Modifier.width(6.dp)); Text(label, style = MaterialTheme.typography.labelLarge, color = col) }
    }
}

@Composable
private fun TtsBar(tts: TtsController, rate: Float) {
    Glass(Modifier.navigationBarsPadding().padding(10.dp).fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text("Sesli okuma", style = MaterialTheme.typography.titleSmall)
                Text("Sayfa ${tts.page + 1}", style = MaterialTheme.typography.bodySmall.merge(TabularNums), color = LocalExtra.current.muted)
            }
            BarIcon(Icons.Outlined.SkipPrevious, "Önceki sayfa") { tts.skip(-1) }
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                    .clickable { if (tts.playing) tts.pause() else tts.resume() },
                contentAlignment = Alignment.Center,
            ) { Icon(if (tts.playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, tint = MaterialTheme.colorScheme.onPrimary) }
            BarIcon(Icons.Outlined.SkipNext, "Sonraki sayfa") { tts.skip(1) }
            Box(
                Modifier.clip(CircleShape).background(LocalExtra.current.subtle).clickable {
                    val rates = listOf(0.8f, 1.0f, 1.25f, 1.5f, 1.75f)
                    val next = rates[(rates.indexOfFirst { kotlin.math.abs(it - rate) < 0.01f } + 1) % rates.size]
                    App.settings.update { it.copy(ttsRate = next) }
                }.padding(horizontal = 10.dp, vertical = 6.dp),
            ) { Text("${"%.2f".format(rate).trimEnd('0').trimEnd(',', '.')}x", style = MaterialTheme.typography.labelMedium) }
            BarIcon(Icons.Outlined.Close, "Kapat") { tts.stop() }
        }
    }
}

@Composable
private fun Banner(text: String, action: String, icon: ImageVector? = null, onAction: () -> Unit, onClose: () -> Unit) {
    Glass(Modifier.navigationBarsPadding().padding(14.dp).fillMaxWidth(), RoundedCornerShape(20.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onAction) { Text(action) }
            BarIcon(Icons.Outlined.Close, "Kapat", LocalExtra.current.muted, onClose)
        }
    }
}
