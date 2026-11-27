package com.nusha.okuyucu.ui.review

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nusha.okuyucu.App
import com.nusha.okuyucu.pdf.PdfDoc
import com.nusha.okuyucu.ui.Nav
import com.nusha.okuyucu.ui.common.toColor
import com.nusha.okuyucu.ui.theme.TabularNums
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

private data class ReviewItem(val docId: String, val page: Int, val tags: List<String>)

/** İşaretli sayfaları tam ekranda art arda gösterir. */
@Composable
fun ReviewScreen(nav: Nav, docIds: List<String>, title: String, tags: Set<String>) {
    val lib by App.store.state.collectAsState()
    val items = remember(docIds, tags) {
        val s = App.store.state.value
        docIds.flatMap { id ->
            s.dataOf(id).pageTags.filter { (_, t) -> t.any { it in tags } }.keys.sorted()
                .map { p -> ReviewItem(id, p, s.dataOf(id).pageTags[p].orEmpty().toList()) }
        }
    }
    val docs = remember { mutableStateMapOf<String, PdfDoc>() }
    val mutex = remember { Mutex() }
    DisposableEffect(Unit) { onDispose { docs.values.forEach { it.close() } } }
    suspend fun docFor(id: String): PdfDoc? = mutex.withLock {
        docs[id] ?: runCatching { PdfDoc.open(App.store.fileFor(id), File(App.store.metaDir, "$id.meta")) }.getOrNull()?.also { docs[id] = it }
    }
    BackHandler { nav.pop() }
    val pager = rememberPagerState { items.size }
    val bg = Color(0xFF101114)

    Box(Modifier.fillMaxSize().background(bg)) {
        if (items.isEmpty()) {
            Text("Tekrar edilecek sayfa yok.", color = Color.White, modifier = Modifier.align(Alignment.Center))
        } else {
            BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 70.dp, bottom = 86.dp)) {
                val wPx = with(LocalDensity.current) { maxWidth.toPx() }.toInt()
                HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 16.dp, beyondViewportPageCount = 1) { i ->
                    val it = items[i]
                    val bmp by produceState<ImageBitmap?>(null, it) {
                        val d = docFor(it.docId) ?: return@produceState
                        if (it.page >= d.pageCount) return@produceState
                        val g = d.geom(it.page, App.store.state.value.dataOf(it.docId).rotationOf(it.page), true)
                        value = d.renderFit(it.page, g, (wPx * 1.6f).toInt().coerceAtMost(2400))?.asImageBitmap()
                    }
                    var scale by remember { mutableFloatStateOf(1f) }
                    var offX by remember { mutableFloatStateOf(0f) }
                    var offY by remember { mutableFloatStateOf(0f) }
                    Box(
                        Modifier.fillMaxSize().padding(horizontal = 14.dp)
                            .pointerInput(Unit) {
                                // Yalnızca iki parmakla ya da yakınlaştırılmışken işle; aksi halde sayfa kaydırmaya bırak
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val e = awaitPointerEvent()
                                        val n = e.changes.count { it.pressed }
                                        if (n >= 2 || scale > 1.01f) {
                                            scale = (scale * e.calculateZoom()).coerceIn(1f, 5f)
                                            val pan = e.calculatePan()
                                            if (scale > 1.01f) { offX += pan.x; offY += pan.y } else { offX = 0f; offY = 0f }
                                            e.changes.forEach { it.consume() }
                                        }
                                    } while (e.changes.any { it.pressed })
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val b = bmp
                        if (b == null) CircularProgressIndicator(color = Color.White.copy(alpha = 0.6f), strokeWidth = 2.dp)
                        else Image(
                            b, null, contentScale = ContentScale.Fit,
                            modifier = Modifier.shadow(20.dp, RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp))
                                .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offX; translationY = offY },
                        )
                    }
                }
            }
        }

        // Üst bilgi
        val cur = items.getOrNull(pager.currentPage)
        Row(
            Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { nav.pop() }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Geri", tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Tekrar · $title", style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (cur != null) Text(
                    (lib.docs[cur.docId]?.title ?: "") + " · Sayfa ${cur.page + 1}",
                    style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (items.isNotEmpty()) Text("${pager.currentPage + 1} / ${items.size}", style = MaterialTheme.typography.labelLarge.merge(TabularNums), color = Color.White)
        }

        // Alt: etiketler ve okuyucuda aç
        if (cur != null) Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cur.tags.mapNotNull { lib.tag(it) }.forEach { t ->
                    Row(
                        Modifier.clip(CircleShape).background(t.color.toColor().copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(t.color.toColor()))
                        Spacer(Modifier.width(6.dp))
                        Text(t.name, style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
            Row(
                Modifier.clip(CircleShape).background(Color.White).clickable { nav.openReader(cur.docId, cur.page) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = Color(0xFF101114), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Okuyucuda aç", style = MaterialTheme.typography.labelLarge, color = Color(0xFF101114))
            }
        }
        // ilerleme çizgisi
        if (items.size > 1) Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(Modifier.fillMaxWidth((pager.currentPage + 1f) / items.size).height(3.dp).background(MaterialTheme.colorScheme.primary))
        }
    }
}
