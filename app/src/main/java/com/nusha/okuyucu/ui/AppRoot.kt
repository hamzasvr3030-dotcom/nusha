package com.nusha.okuyucu.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.R
import com.nusha.okuyucu.ui.library.FolderScreen
import com.nusha.okuyucu.ui.library.HomeScreen
import com.nusha.okuyucu.ui.reader.ReaderScreen
import com.nusha.okuyucu.ui.review.ReviewScreen
import com.nusha.okuyucu.ui.settings.SettingsScreen
import com.nusha.okuyucu.ui.stats.StatsScreen
import com.nusha.okuyucu.ui.theme.LocalExtra
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.merge

@Composable
fun AppRoot(
    nav: Nav,
    locked: Boolean,
    onUnlock: () -> Unit,
    pendingUri: MutableState<Uri?>,
    pendingDoc: MutableState<String?>,
    autoOpenLast: Boolean,
) {
    val holder = rememberSaveableStateHolder()

    // Dışarıdan açılan PDF
    // Not: anahtar olarak pendingUri kullanılmaz; içeride null'lanınca iş iptal olup belge hiç açılmıyordu.
    LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { pendingUri.value }.collect { uri ->
            if (uri == null) return@collect
            pendingUri.value = null
            App.toast("Belge açılıyor…")
            val id = App.importer.prepareExternal(uri)
            if (id != null && com.nusha.okuyucu.pdf.Fitz.magicOf(App.store.fileFor(id)) != "pdf") App.toast("Nüsha yalnızca PDF açar")
            else if (id == null) App.toast("Bu dosya açılamadı")
            else nav.openReader(id, external = true)
        }
    }
    // Ana ekran widget'ından devam
    LaunchedEffect(pendingDoc.value) {
        val id = pendingDoc.value ?: return@LaunchedEffect
        pendingDoc.value = null
        if (App.store.state.value.docs[id] != null) nav.openReader(id)
    }
    // Açılışta son belgeyi aç
    LaunchedEffect(Unit) {
        if (autoOpenLast) {
            val s = App.store.state.value
            s.libraryDocs().filter { s.state(it.id).lastOpened > 0 && !App.importer.isMissing(it.id) }
                .maxByOrNull { s.state(it.id).lastOpened }?.let { nav.openReader(it.id) }
        }
    }

    BackHandler(enabled = nav.stack.size > 1) { nav.pop() }
    BackHandler(enabled = nav.stack.size == 1 && nav.current != Screen.Panel) { nav.tab(Screen.Panel) }

    Box(Modifier.fillMaxSize().then(with(com.nusha.okuyucu.ui.yeni.Mv) { Modifier.zemin0() })) {
        val current = nav.current
        val depth = nav.stack.size
        AnimatedContent(
            targetState = current to depth,
            transitionSpec = {
                val forward = targetState.second >= initialState.second
                if (targetState.first is Screen.Reader || initialState.first is Screen.Reader) {
                    (fadeIn(tween(260)) + scaleIn(tween(320), initialScale = if (forward) 0.94f else 1.04f)) togetherWith
                        (fadeOut(tween(200)) + scaleOut(tween(320), targetScale = if (forward) 1.04f else 0.94f))
                } else {
                    (fadeIn(tween(240)) + slideInVertically(tween(320)) { if (forward) it / 14 else -it / 14 }) togetherWith
                        fadeOut(tween(180))
                }
            },
            contentKey = { it.first.toString() + "#" + it.second },
            label = "nav",
        ) { (screen, d) ->
            androidx.compose.runtime.CompositionLocalProvider(com.nusha.okuyucu.ui.yeni.LocalGeri provides (if (d > 1) ({ nav.pop(); Unit }) else null)) { holder.SaveableStateProvider(screen.toString() + "#" + d) {
                when (screen) {
                    Screen.Home -> com.nusha.okuyucu.ui.yeni.KitapEkrani(nav)
                    Screen.Tumu -> HomeScreen(nav)
                    is Screen.Sor -> com.nusha.okuyucu.ui.yeni.SorEkrani(nav, screen.docId)
                    Screen.Formul -> com.nusha.okuyucu.ui.yeni.FormulEkrani(nav)
                    Screen.Tahta -> com.nusha.okuyucu.ui.yeni.TahtaEkrani(nav)
                    Screen.Cop -> com.nusha.okuyucu.ui.yeni.CopEkrani(nav)
                    Screen.AyarDetay -> SettingsScreen(nav)
                    is Screen.Deneme -> com.nusha.okuyucu.ui.yeni.DenemeEkrani(nav, screen.testId)
                    is Screen.Folder -> FolderScreen(nav, screen.id)
                    is Screen.Reader -> ReaderScreen(nav, screen.docId, screen.page)
                    is Screen.Review -> ReviewScreen(nav, screen.docIds, screen.title, screen.tags)
                    Screen.Stats -> StatsScreen(nav)
                    Screen.Settings -> com.nusha.okuyucu.ui.yeni.AyarEkrani(nav)
                    is Screen.Cards -> com.nusha.okuyucu.ui.yeni.KartlarEkrani(nav, screen.docIds, screen.title)
                    Screen.Words -> com.nusha.okuyucu.ui.yeni.KelimeEkrani(nav)
                    Screen.Panel -> com.nusha.okuyucu.ui.yeni.MasaEkrani(nav)
                    Screen.ReviewHub -> com.nusha.okuyucu.ui.yeni.TekrarEkrani(nav)
                    Screen.Exams -> com.nusha.okuyucu.ui.yeni.SinavEkrani(nav)
                    Screen.Profile -> com.nusha.okuyucu.ui.studio.ProfileScreen(nav)
                    is Screen.ExamPlan -> com.nusha.okuyucu.ui.studio.ExamPlanScreen(nav, screen.id)
                    is Screen.Mock -> com.nusha.okuyucu.ui.studio.MockScreen(nav, screen.items, screen.minutes, screen.title, screen.wrong)
                    Screen.WrongBook -> com.nusha.okuyucu.ui.yeni.YanlisEkrani(nav)
                    is Screen.Session -> com.nusha.okuyucu.ui.yeni.OturumEkrani(nav, screen.ids, screen.title)
                    Screen.Recordings -> com.nusha.okuyucu.ui.yeni.SesEkrani(nav)
                    Screen.Cozum -> com.nusha.okuyucu.ui.yeni.CozumEkrani(nav)
                    is Screen.CozumGor -> com.nusha.okuyucu.ui.yeni.CozumGorEkrani(nav, screen.id)
                    is Screen.Anlat -> com.nusha.okuyucu.ui.yeni.AnlatEkrani(nav, screen.docId)
                    is Screen.SesNotu -> com.nusha.okuyucu.ui.yeni.SesNotuEkrani(nav, screen.id)
                    is Screen.SoruYap -> com.nusha.okuyucu.ui.yeni.SoruYapEkrani(nav, screen.yazi, screen.ad)
                }
            } }
        }

        if (depth == 1 && current in com.nusha.okuyucu.ui.yeni.Sekmeler && WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) == 0) com.nusha.okuyucu.ui.yeni.AltCubuk(nav, Modifier.align(Alignment.BottomCenter))

        MessageHost(Modifier.align(Alignment.BottomCenter))

        if (locked) LockScreen(onUnlock)
        if (!com.nusha.okuyucu.ui.yeni.Acildi.bitti && current !is Screen.Reader) com.nusha.okuyucu.ui.yeni.AcilisEkrani()
    }
}

@Composable
private fun MessageHost(modifier: Modifier) {
    var msg by remember { mutableStateOf<String?>(null) }
    var stamp by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        merge(App.messages, App.pomodoro.events).collect { msg = it; stamp = System.currentTimeMillis() }
    }
    LaunchedEffect(stamp) {
        if (msg != null) { delay(2600L + (msg?.length ?: 0) * 25L); msg = null }
    }
    AnimatedVisibility(msg != null, modifier.navigationBarsPadding().padding(bottom = 96.dp, start = 24.dp, end = 24.dp),
        enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
        val m = msg ?: ""
        Box(
            Modifier.widthIn(max = 460.dp).shadow(16.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp)).background(Color(0xF23A404A))
                .clickable { msg = null }.padding(horizontal = 18.dp, vertical = 13.dp)
        ) {
            Text(m, color = Color(0xFFF4F6F9), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clickable(indication = null, interactionSource = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).shadow(18.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp))) {
                Icon(painterResource(R.drawable.ic_launcher_background), null, tint = Color.Unspecified, modifier = Modifier.fillMaxSize())
                Icon(painterResource(R.drawable.ic_launcher_foreground), null, tint = Color.Unspecified, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.height(24.dp))
            Text("Nüsha kilitli", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text("Kütüphanen güvende.", style = MaterialTheme.typography.bodyMedium, color = LocalExtra.current.muted)
            Spacer(Modifier.height(32.dp))
            Box(
                Modifier.size(68.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)).clickable(onClick = onUnlock),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.Fingerprint, "Kilidi aç", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp)) }
            Spacer(Modifier.height(10.dp))
            Text("Kilidi aç", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}
