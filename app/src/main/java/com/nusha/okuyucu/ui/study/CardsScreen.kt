package com.nusha.okuyucu.ui.study

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.FlashCard
import com.nusha.okuyucu.pdf.PdfDoc
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.common.Card
import com.nusha.okuyucu.ui.common.EmptyState
import com.nusha.okuyucu.ui.common.IconBubble
import com.nusha.okuyucu.ui.common.TextInputDialog
import com.nusha.okuyucu.ui.common.pressable
import com.nusha.okuyucu.ui.reader.renderRegion
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.TabularNums
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/** Kart görüntülerini çizmek için belge önbelleği. */
internal class DocPool {
    private val docs = HashMap<String, PdfDoc>()
    private val mutex = Mutex()
    suspend fun get(id: String): PdfDoc? = mutex.withLock {
        docs[id] ?: runCatching { PdfDoc.open(App.store.fileFor(id), File(App.store.metaDir, "$id.meta")) }.getOrNull()?.also { docs[id] = it }
    }
    fun close() { docs.values.forEach { it.close() }; docs.clear() }
}

@Composable
internal fun CardImage(pool: DocPool, card: FlashCard, widthPx: Int, modifier: Modifier = Modifier) {
    val bmp by produceState<ImageBitmap?>(null, card.id) {
        val d = pool.get(card.docId) ?: return@produceState
        value = renderRegion(d, card.page, card.rect, widthPx)
    }
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(Color.White), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b == null) CircularProgressIndicator(Modifier.padding(16.dp).size(22.dp), strokeWidth = 2.dp)
        else Image(b, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun CardsScreen(nav: Nav, docIds: List<String>, title: String) {
    val lib by App.store.state.collectAsState()
    val cards = lib.cards.filter { docIds.isEmpty() || it.docId in docIds }.sortedByDescending { it.createdAt }
    val pool = remember { DocPool() }
    DisposableEffect(Unit) { onDispose { pool.close() } }
    var study by remember { mutableStateOf<List<FlashCard>?>(null) }
    var edit by remember { mutableStateOf<FlashCard?>(null) }
    var delete by remember { mutableStateOf<FlashCard?>(null) }
    val extra = LocalExtra.current

    val s = study
    if (s != null) {
        ReviewSession(pool, s, title, onExit = { study = null }, onOpen = { id, p -> study = null; nav.openReader(id, p) })
        return
    }

    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp)) {
                IconBubble(Icons.AutoMirrored.Outlined.ArrowBack, "Geri") { nav.pop() }
                Spacer(Modifier.height(22.dp))
                Text("FORMÜL KARTLARI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.displaySmall)
                Text("${cards.size} kart", style = MaterialTheme.typography.bodyMedium, color = extra.muted)
                Spacer(Modifier.height(18.dp))
                if (cards.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val due = com.nusha.okuyucu.data.Study.dueCards(lib, docIds.ifEmpty { null })
                        StartButton(Icons.Outlined.Shuffle, if (due.isNotEmpty()) "Bugünkü tekrar (${due.size})" else "Karışık çalış", Modifier.weight(1f), primary = true) { study = due.ifEmpty { cards.shuffled() } }
                        val weak = cards.filter { it.unknown > it.known }
                        StartButton(Icons.Outlined.Replay, "Zorlananlar (${weak.size})", Modifier.weight(1f), primary = false) {
                            if (weak.isEmpty()) App.toast("Henüz zorlandığın kart yok") else study = weak.shuffled()
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
        if (cards.isEmpty()) item {
            EmptyState(Icons.Outlined.Style, "Henüz kart yok", "Okurken bir formülü seçip “Kart”a dokun ya da ••• menüsünden “Formül kartı oluştur” ile formülün etrafını çerçevele.")
        }
        items(cards, key = { it.id }) { c ->
            Card(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().pressable({ nav.openReader(c.docId, c.page) }, { delete = c }), corner = 20.dp) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                (lib.docs[c.docId]?.title ?: "") + " · s. ${c.page + 1}" + when { c.state == 0 -> " · yeni"; c.due <= System.currentTimeMillis() -> " · tekrar zamanı"; else -> " · " + com.nusha.okuyucu.data.Fsrs.span(c.due - System.currentTimeMillis()) + " sonra" },
                                style = MaterialTheme.typography.bodySmall, color = extra.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(onClick = { edit = c }) { Text("Düzenle") }
                    }
                    Spacer(Modifier.height(8.dp))
                    val w = with(LocalDensity.current) { 320.dp.toPx() }.toInt()
                    CardImage(pool, c, w, Modifier.fillMaxWidth().heightIn(max = 160.dp))
                }
            }
        }
    }
    edit?.let { c ->
        TextInputDialog("Kartın ön yüzü", c.title, onDismiss = { edit = null }) { t ->
            App.store.update { s0 -> s0.copy(cards = s0.cards.map { if (it.id == c.id) it.copy(title = t.trim()) else it }) }
            edit = null
        }
    }
    delete?.let { c ->
        AlertDialog(
            onDismissRequest = { delete = null }, shape = RoundedCornerShape(28.dp),
            title = { Text("Kart silinsin mi?") }, text = { Text("“${c.title}” kartı silinecek.") },
            confirmButton = { TextButton(onClick = { App.store.update { s0 -> s0.copy(cards = s0.cards.filterNot { it.id == c.id }) }; delete = null }) { Text("Sil", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun StartButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, primary: Boolean, onClick: () -> Unit) {
    val bg = if (primary) MaterialTheme.colorScheme.primary else LocalExtra.current.subtle
    val fg = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier.clip(RoundedCornerShape(18.dp)).background(bg).pressable(onClick).padding(vertical = 15.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = fg)
    }
}

@Composable
private fun StudyView(pool: DocPool, deck: List<FlashCard>, onExit: () -> Unit, onAgain: (List<FlashCard>) -> Unit) {
    val lib by App.store.state.collectAsState()
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    val results = remember { mutableStateMapOf<String, Boolean>() }
    BackHandler(onBack = onExit)
    val bg = Brush.verticalGradient(listOf(Color(0xFF0F2E27), Color(0xFF0B0F0E)))
    Box(Modifier.fillMaxSize().background(bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable(onClick = onExit), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Close, "Kapat", tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                if (index < deck.size) Text("${index + 1} / ${deck.size}", style = MaterialTheme.typography.labelLarge.merge(TabularNums), color = Color.White)
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(index.toFloat() / deck.size).height(4.dp).background(Color(0xFF4FBF9F)))
            }
            Spacer(Modifier.height(28.dp))
            if (index >= deck.size) {
                val known = results.values.count { it }
                Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Tebrikler!", style = MaterialTheme.typography.displaySmall, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text("${deck.size} kartın $known tanesini bildin", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(28.dp))
                    val missed = deck.filter { results[it.id] == false }
                    if (missed.isNotEmpty()) {
                        Row(
                            Modifier.clip(CircleShape).background(Color.White).clickable { results.clear(); index = 0; flipped = false; onAgain(missed.shuffled()) }
                                .padding(horizontal = 22.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Replay, null, tint = Color(0xFF0F2E27))
                            Spacer(Modifier.width(8.dp))
                            Text("Bilmediklerini tekrar et (${missed.size})", style = MaterialTheme.typography.titleSmall, color = Color(0xFF0F2E27))
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    TextButton(onClick = onExit) { Text("Bitir", color = Color.White) }
                }
                return@Column
            }
            val card = deck[index]
            val rot by animateFloatAsState(if (flipped) 180f else 0f, tween(420), label = "flip")
            Box(
                Modifier.fillMaxWidth().weight(1f)
                    .graphicsLayer { rotationY = rot; cameraDistance = 14f * density }
                    .shadow(24.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (rot <= 90f) Color(0xFFF7F5F2) else Color.White)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(28.dp))
                    .clickable { flipped = !flipped },
                contentAlignment = Alignment.Center,
            ) {
                if (rot <= 90f) {
                    Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SORU", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1F6F5C))
                        Spacer(Modifier.height(14.dp))
                        Text(card.title, style = MaterialTheme.typography.headlineMedium, color = Color(0xFF1A1A1A), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        Text((lib.docs[card.docId]?.title ?: "") + " · sayfa ${card.page + 1}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF7A766F), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(30.dp))
                        Text("Cevabı görmek için dokun", style = MaterialTheme.typography.labelMedium, color = Color(0xFF7A766F))
                    }
                } else {
                    Box(Modifier.graphicsLayer { rotationY = 180f }.padding(18.dp)) {
                        val w = with(LocalDensity.current) { 340.dp.toPx() }.toInt() * 2
                        CardImage(pool, card, w, Modifier.fillMaxWidth())
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(58.dp)) {
                fun answer(knew: Boolean) {
                    results[card.id] = knew
                    App.store.update { s -> s.copy(cards = s.cards.map { if (it.id == card.id) (if (knew) it.copy(known = it.known + 1) else it.copy(unknown = it.unknown + 1)) else it }) }
                    flipped = false; index++
                }
                if (!flipped) {
                    Row(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.12f)).clickable { flipped = true },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Cevabı göster", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                } else {
                    Row(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color(0xFFB5523F)).clickable { answer(false) },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Close, null, tint = Color.White); Spacer(Modifier.width(8.dp))
                        Text("Bilmiyordum", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    Row(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color(0xFF2F9E7A)).clickable { answer(true) },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Check, null, tint = Color.White); Spacer(Modifier.width(8.dp))
                        Text("Biliyordum", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                }
            }
        }
    }
}
