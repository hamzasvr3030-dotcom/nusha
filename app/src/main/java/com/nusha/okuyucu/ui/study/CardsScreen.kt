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
    if (card.back.isNotBlank()) { Text(card.back, modifier.padding(8.dp), style = MaterialTheme.typography.titleMedium); return }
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



