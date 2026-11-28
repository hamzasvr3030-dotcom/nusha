package com.nusha.okuyucu.ui.study

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.data.FlashCard
import com.nusha.okuyucu.data.Fsrs
import com.nusha.okuyucu.data.Study
import com.nusha.okuyucu.ui.common.rememberHaptic
import com.nusha.okuyucu.ui.theme.Gelasio
import com.nusha.okuyucu.ui.theme.LocalExtra
import com.nusha.okuyucu.ui.theme.NC
import com.nusha.okuyucu.ui.theme.TabularNums

/**
 * Aralıklı tekrar oturumu (FSRS): soru yüzü → dokun → PDF'ten kesilen cevap alanı →
 * Tekrar / Zor / İyi / Kolay. "Tekrar" ve "Zor" derecelendirilen kartlar oturum içinde yeniden gelir.
 */
@Composable
internal fun ReviewSession(pool: DocPool, deck0: List<FlashCard>, title: String, onExit: () -> Unit, onOpen: (String, Int) -> Unit) {
    val lib by App.store.state.collectAsState()
    val queue = remember { mutableStateListOf<String>().apply { addAll(deck0.map { it.id }) } }
    val total = remember { deck0.size }
    var done by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    val counts = remember { mutableStateListOf(0, 0, 0, 0) }
    val haptic = rememberHaptic()
    val extra = LocalExtra.current
    BackHandler(onBack = onExit)
    val streak = Study.reviewStreak(lib)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(extra.subtle).clickable(onClick = onExit), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Close, "Kapat") }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text("${(done + 1).coerceAtMost(total)} / $total", style = MaterialTheme.typography.labelMedium.merge(TabularNums), color = extra.muted)
            }
            Row(Modifier.clip(CircleShape).background(NC.Warn.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocalFireDepartment, null, tint = NC.Warn, modifier = Modifier.size(16.dp))
                Text(" $streak gün", style = MaterialTheme.typography.labelMedium, color = NC.Warn)
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))) {
            val p by animateFloatAsState(if (total == 0) 1f else done.toFloat() / total, tween(400), label = "p")
            Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
        Spacer(Modifier.height(22.dp))

        val card = queue.firstOrNull()?.let { id -> lib.cards.firstOrNull { it.id == id } }
        if (card == null) {
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Bugünlük bu kadar!", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(10.dp))
                Text("$total kart · Tekrar ${counts[0]} · Zor ${counts[1]} · İyi ${counts[2]} · Kolay ${counts[3]}", color = extra.muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                val next = lib.cards.filter { it.state != 0 && it.due > System.currentTimeMillis() }.minOfOrNull { it.due }
                if (next != null) Text("Sıradaki kart ${Fsrs.span(next - System.currentTimeMillis())} sonra", color = extra.muted)
                Spacer(Modifier.height(24.dp))
                TextButton(onClick = onExit) { Text("Bitir") }
            }
            return@Column
        }

        // kart yığını gölgesi: "daha var" hissi
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (queue.size > 2) Box(Modifier.matchParentSize().padding(horizontal = 22.dp).offset(y = 16.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)))
            if (queue.size > 1) Box(Modifier.matchParentSize().padding(horizontal = 11.dp).offset(y = 8.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)).border(1.dp, extra.cardBorder, RoundedCornerShape(28.dp)))
            val rot by animateFloatAsState(if (flipped) 180f else 0f, tween(380), label = "flip")
            Box(
                Modifier.matchParentSize().graphicsLayer { rotationY = rot; cameraDistance = 14f * density }
                    .shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = extra.shadow, spotColor = extra.shadow)
                    .clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, extra.cardBorder, RoundedCornerShape(28.dp)).clickable { flipped = !flipped },
                contentAlignment = Alignment.Center,
            ) {
                val doc = lib.docs[card.docId]
                if (rot <= 90f) Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SORU", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(16.dp))
                    Text(card.title.ifBlank { "Bu formül nedir?" }, fontFamily = Gelasio, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Text((doc?.title ?: "") + " · s. ${card.page + 1}", style = MaterialTheme.typography.bodySmall, color = extra.muted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(30.dp))
                    Text("Cevabı görmek için dokun", style = MaterialTheme.typography.labelMedium, color = extra.muted)
                } else Column(Modifier.graphicsLayer { rotationY = 180f }.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CEVAP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(10.dp))
                    val w = with(LocalDensity.current) { 340.dp.toPx() }.toInt() * 2
                    CardImage(pool, card, w, Modifier.fillMaxWidth())
                    Text("PDF'ten kesilen alan", style = MaterialTheme.typography.labelSmall, color = extra.muted, modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Kaynak: s. ${card.page + 1} · ${doc?.title ?: ""} → aç", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clip(CircleShape).clickable { onOpen(card.docId, card.page) }.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        // başparmak hizasında 4 eşit hedef
        Row(Modifier.fillMaxWidth().height(68.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!flipped) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primary).clickable { flipped = true }, contentAlignment = Alignment.Center) {
                    Text("Cevabı göster", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
                }
            } else {
                listOf(Triple(1, "Tekrar", NC.Again), Triple(2, "Zor", NC.Hard), Triple(3, "İyi", NC.Good), Triple(4, "Kolay", NC.Easy)).forEach { (r, l, col) ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(col.copy(alpha = 0.14f)).border(1.dp, col.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            .clickable {
                                haptic()
                                val wasNew = card.state == 0
                                App.store.update { Study.rate(it, card.id, r) }
                                counts[r - 1] = counts[r - 1] + 1
                                queue.removeAt(0)
                                // aynı gün yeniden gelecek kartlar sıranın sonuna
                                val updated = Fsrs.review(card, r)
                                if (updated.due <= Study.endOfToday() && updated.due - System.currentTimeMillis() < 30 * 60_000L) queue.add(card.id) else done++
                                if (wasNew && r >= 3) Unit
                                flipped = false
                            },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Text(l, style = MaterialTheme.typography.titleSmall, color = col)
                        Text(Fsrs.preview(card, r), style = MaterialTheme.typography.labelSmall.merge(TabularNums), color = col.copy(alpha = 0.85f))
                    }
                }
            }
        }
    }
}

/** Kart kimlikleriyle açılan tekrar oturumu (Panel/Tekrar sekmesinden). */
@Composable
fun SessionScreen(nav: com.nusha.okuyucu.ui.Nav, ids: List<String>, title: String) {
    val pool = remember { DocPool() }
    DisposableEffect(Unit) { onDispose { pool.close() } }
    val deck = remember { val s = App.store.state.value; ids.mapNotNull { id -> s.cards.firstOrNull { it.id == id } } }
    ReviewSession(pool, deck, title, onExit = { nav.pop() }, onOpen = { d, p -> nav.pop(); nav.openReader(d, p) })
}
