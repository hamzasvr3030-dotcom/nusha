package com.nusha.okuyucu.ui.common

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import com.nusha.okuyucu.App
import com.nusha.okuyucu.ui.theme.Fraunces
import com.nusha.okuyucu.ui.theme.LocalExtra
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Kapak resimleri için bellek önbelleği. */
object CoverCache {
    private val cache = LruCache<String, ImageBitmap>(60)
    private val colors = LruCache<String, Pair<Color, Color>>(60)

    fun peek(id: String): ImageBitmap? = cache.get(id)
    fun invalidate(id: String) { cache.remove(id); colors.remove(id) }

    suspend fun load(id: String): ImageBitmap? {
        cache.get(id)?.let { return it }
        return withContext(Dispatchers.IO) {
            val f = App.store.coverFile(id)
            if (!f.exists()) null else runCatching {
                BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
            }.getOrNull()?.also { cache.put(id, it) }
        }
    }

    /** Kapaktan iki uyumlu renk çıkarır (kart degradesi için). */
    suspend fun colors(id: String): Pair<Color, Color>? {
        colors.get(id)?.let { return it }
        return withContext(Dispatchers.IO) {
            val f = App.store.coverFile(id)
            if (!f.exists()) return@withContext null
            val bmp = BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = 4 }) ?: return@withContext null
            val p = Palette.from(bmp).maximumColorCount(16).generate()
            val a = p.darkMutedSwatch ?: p.mutedSwatch ?: p.darkVibrantSwatch ?: p.dominantSwatch
            val b = p.vibrantSwatch ?: p.lightMutedSwatch ?: p.dominantSwatch
            if (a == null) null else (Color(a.rgb) to Color(b?.rgb ?: a.rgb)).also { colors.put(id, it) }
        }
    }
}

@Composable
fun CoverImage(
    docId: String,
    title: String,
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
    elevation: Dp = 6.dp,
) {
    val bmp by produceState(CoverCache.peek(docId), docId) { value = CoverCache.load(docId) }
    val extra = LocalExtra.current
    Box(
        modifier
            .shadow(elevation, RoundedCornerShape(corner), ambientColor = extra.shadow, spotColor = extra.shadow)
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val b = bmp
        if (b != null) {
            Image(b, contentDescription = title, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
        } else {
            CoverPlaceholder(title)
        }
        // kitap sırtı efekti
        Box(
            Modifier.fillMaxHeight().width(6.dp).background(
                Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f), Color.Transparent))
            )
        )
    }
}

@Composable
private fun CoverPlaceholder(title: String) {
    val (c1, c2) = listOf(Color(0xFF5C86C9) to Color(0xFF1E3764), Color(0xFF3F8C86) to Color(0xFF17443F), Color(0xFF7B8494) to Color(0xFF3A414D), Color(0xFF5D6E9E) to Color(0xFF272F4E))[(title.hashCode().toUInt() % 4u).toInt()]
    Box(
        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(c1, c2))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title.take(28), color = Color.White.copy(alpha = 0.92f), fontFamily = Fraunces,
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp,
            textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(10.dp),
        )
    }
}

/** Basılınca hafifçe küçülen premium dokunma efekti. */
fun Modifier.pressable(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.965f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "press")
    val haptic = rememberHaptic()
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(
            interactionSource = source, indication = null,
            onClick = onClick,
            onLongClick = onLongClick?.let { { haptic(); it() } },
        )
}

@Composable
fun rememberHaptic(): () -> Unit {
    val h = LocalHapticFeedback.current
    return remember(h) { { if (App.settings.value.haptics) h.performHapticFeedback(HapticFeedbackType.LongPress) } }
}

@Composable
fun ProgressLine(progress: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, height: Dp = 3.dp) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(600), label = "progress")
    Box(modifier.height(height).clip(CircleShape).background(color.copy(alpha = 0.16f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(p).clip(CircleShape).background(color))
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text, style = MaterialTheme.typography.titleSmall,
            color = LocalExtra.current.muted, modifier = Modifier.weight(1f),
        )
        action?.invoke()
    }
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    corner: Dp = 22.dp,
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    val extra = LocalExtra.current
    Box(
        modifier
            .shadow(if (extra.isDark) 0.dp else 10.dp, RoundedCornerShape(corner), ambientColor = extra.shadow, spotColor = extra.shadow)
            .clip(RoundedCornerShape(corner))
            .background(color)
            .border(1.dp, extra.cardBorder, RoundedCornerShape(corner))
    ) { content() }
}

@Composable
fun IconBubble(icon: ImageVector, contentDescription: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Box(
        modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(LocalExtra.current.subtle)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(20.dp)) }
}

@Composable
fun Chip(text: String, selected: Boolean, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, leadingDot: Color? = null, onClick: () -> Unit) {
    val bg = if (selected) color.copy(alpha = 0.16f) else LocalExtra.current.subtle
    val fg = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (selected) color.copy(alpha = 0.5f) else Color.Transparent, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leadingDot != null) Box(Modifier.size(8.dp).clip(CircleShape).background(leadingDot))
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

@Composable
fun shimmerBrush(base: Color, highlight: Color): Brush {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-600f, 1600f, infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart), label = "x")
    return Brush.linearGradient(listOf(base, highlight, base), start = Offset(x, 0f), end = Offset(x + 500f, 300f))
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String = "",
    label: String = "",
    confirm: String = "Kaydet",
    singleLine: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    val fr = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, label = if (label.isNotEmpty()) ({ Text(label) }) else null,
                singleLine = singleLine, minLines = if (singleLine) 1 else 4,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions.Default,
                modifier = Modifier.fillMaxWidth().focusRequester(fr),
            )
            LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
        },
        confirmButton = { TextButton(onClick = { if (text.isNotBlank() || !singleLine) onConfirm(text) }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
        shape = RoundedCornerShape(28.dp),
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, destructive: Boolean = false, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirm, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
        shape = RoundedCornerShape(28.dp),
    )
}

@Composable
fun EmptyState(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(88.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = LocalExtra.current.muted, textAlign = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(20.dp)); action() }
    }
}

fun Long.toColor() = Color(this.toInt())
