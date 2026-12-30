package com.nusha.okuyucu.ui.yeni

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.nusha.okuyucu.App
import com.nusha.okuyucu.ui.theme.Plex
import kotlinx.coroutines.delay

/** Taş tasarımı: gri zemin, açık karolar, koyu panel. murekkep yazı rengidir, zemin vurgulu düğmenin üstündeki yazıdır. */
object Mv {
    val zemin = Color(0xFFD9DDDE); val nav = Color(0xFFEFF1F1); val koyu = Color(0xFFCFD5D7); val izgara = Color(0xFFCFD6D8); val bos = Color(0xFFBAC3C6)
    val murekkep = Color(0xFF1E2326); val soluk = Color(0xFF50585C); val sari = Color(0xFF2A3034); val fosfor = Color(0xFFC5D0DE); val vurguZemin = Color(0xFFCBD2D5)
    val buz = Color(0xFF50585C); val buzAcik = Color(0xFFE1E6E7); val buzYazi = Color(0xFF50585C); val cizgi = Color(0xFFCFD6D8)
    val panel = Color(0xFF2A3034); val panelYazi = Color(0xFFF1F3F3); val panelSoluk = Color(0xFFB4BCC0)
    val kiremit = Color(0xFF9A4F38); val turuncu = kiremit; val nane = Color(0xFFCBD2D5); val seftali = Color(0xFFE3CFCA)
}

private val yolBellek = HashMap<String, Path>()
fun yol(d: String): Path = yolBellek.getOrPut(d) { PathParser().parsePathString(d).toPath() }

@Composable
fun Cizim(w: Float, h: Float, modifier: Modifier = Modifier, anlat: String? = null, ciz: DrawScope.() -> Unit) =
    Canvas(modifier.aspectRatio(w / h).then(if (anlat != null) Modifier.semantics { contentDescription = anlat } else Modifier)) { val k = size.width / w; scale(k, k, Offset.Zero) { ciz() } }

val sakin: Boolean get() = App.settings.value.reduceMotion

/** 0 → 1 dönen saat; hareket kapalıysa durur. */
@Composable
fun dongu(ms: Int, geri: Boolean = false): State<Float> {
    if (sakin) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "d").animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = if (geri) FastOutSlowInEasing else LinearEasing), if (geri) RepeatMode.Reverse else RepeatMode.Restart), label = "d")
}
@Composable
fun acilis(ms: Int, bekle: Int = 0, anahtar: Any? = Unit): State<Float> {
    val sabit = sakin; val a = remember(anahtar) { Animatable(if (sabit) 1f else 0f) }
    LaunchedEffect(anahtar) { a.animateTo(1f, tween(ms, bekle, CubicBezierEasing(.2f, .8f, .2f, 1f))) }
    return a.asState()
}
fun Modifier.gir(sira: Int = 0, anahtar: Any? = Unit): Modifier = composed { val a = acilis(700, sira * 80, anahtar); graphicsLayer { alpha = a.value; translationY = (1 - a.value) * 22.dp.toPx() } }

fun Modifier.masa() = background(Mv.zemin)

@Composable
fun Baslik(t: String, modifier: Modifier = Modifier, boy: Int = 42, renk: Color = Mv.murekkep, satir: Int = Int.MAX_VALUE) =
    Text(t, modifier.semantics { heading() }, color = renk, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = (boy * if (boy >= 56) .72f else .77f).sp, lineHeight = (boy * .96f).sp, letterSpacing = if (boy >= 56) (-.04).em else (-.02).em, maxLines = satir, overflow = TextOverflow.Ellipsis)
@Composable
fun Yazi(t: String, boy: Int = 17, renk: Color = Mv.murekkep, kalin: Boolean = false, modifier: Modifier = Modifier, satir: Int = Int.MAX_VALUE, hiza: TextAlign? = null) =
    Text(t, modifier, color = renk, fontFamily = Plex, fontSize = boy.sp, lineHeight = (boy * 1.38f).sp, fontWeight = if (kalin) FontWeight.SemiBold else FontWeight.Normal, maxLines = satir, overflow = TextOverflow.Ellipsis, textAlign = hiza)
/** Fosforlu kalemle çizilmiş yazı. */
@Composable
fun Fosforlu(t: String, boy: Int = 17, kalin: Boolean = false, modifier: Modifier = Modifier, satir: Int = Int.MAX_VALUE) =
    Text(androidx.compose.ui.text.buildAnnotatedString { pushStyle(androidx.compose.ui.text.SpanStyle(background = Mv.fosfor)); append(t); pop() }, modifier, color = Mv.murekkep, fontFamily = Plex, fontSize = boy.sp, lineHeight = (boy * 1.45f).sp, fontWeight = if (kalin) FontWeight.SemiBold else FontWeight.Normal, maxLines = satir, overflow = TextOverflow.Ellipsis)

@Composable
fun Dugme(t: String, modifier: Modifier = Modifier, renk: Color = Mv.sari, yazi: Color = Mv.zemin, boy: Int = 56, acik: Boolean = true, tikla: () -> Unit) =
    Box(modifier.heightIn(min = boy.dp).clip(RoundedCornerShape(if (boy >= 50) 20.dp else 16.dp)).background(if (acik) renk else renk.copy(alpha = .4f)).clickable(enabled = acik, role = Role.Button, onClick = tikla).padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) { Yazi(t, if (boy >= 54) 18 else 16, yazi, true, satir = 2, hiza = TextAlign.Center) }
@Composable
fun IkonDugme(ikon: ImageVector, ad: String, renk: Color = Mv.nav, tint: Color = Mv.murekkep, boy: Int = 48, kose: Int = 16, tikla: () -> Unit) =
    Box(Modifier.size(boy.dp).clip(RoundedCornerShape(kose.dp)).background(renk).clickable(role = Role.Button, onClickLabel = ad, onClick = tikla), contentAlignment = Alignment.Center) { Icon(ikon, ad, Modifier.size((boy * .5f).dp), tint = tint) }
@Composable
fun Rozet(t: String, renk: Color = Mv.sari, yazi: Color = Mv.zemin, tikla: (() -> Unit)? = null) =
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(renk).then(if (tikla != null) Modifier.clickable(onClick = tikla).heightIn(min = 44.dp) else Modifier).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) { Yazi(t, 17, yazi, true, satir = 1) }
@Composable
fun Kagit(modifier: Modifier = Modifier, renk: Color = Mv.nav, ic: Int = 20, tikla: (() -> Unit)? = null, icerik: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(renk).then(if (tikla != null) Modifier.clickable(onClick = tikla) else Modifier).padding(ic.dp), content = icerik)

@Composable
fun AnahtarKart(ad: String, alt: String, acik: Boolean, modifier: Modifier = Modifier, degis: (Boolean) -> Unit) {
    val x by animateDpAsState(if (acik) 24.dp else 0.dp, if (sakin) snap() else tween(200), label = "a")
    Row(modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(22.dp)).background(Mv.nav).toggleable(acik, role = Role.Switch, onValueChange = degis).padding(18.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Yazi(ad, 18, kalin = true); Yazi(alt, 15, Mv.buz) }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.size(56.dp, 32.dp).clip(CircleShape).background(if (acik) Mv.sari else Color(0xFF98A2A7)).padding(4.dp)) { Box(Modifier.offset(x = x).size(24.dp).clip(CircleShape).background(Color(0xFFFFFFFF))) }
    }
}
@Composable
fun SatirKart(ad: String, alt: String, modifier: Modifier = Modifier, renk: Color = Mv.nav, sag: String = "", tikla: () -> Unit) =
    Row(modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(22.dp)).background(renk).clickable(role = Role.Button, onClick = tikla).padding(18.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Yazi(ad, 18, kalin = true); if (alt.isNotBlank()) Yazi(alt, 15, Mv.buz) }
        if (sag.isNotBlank()) Yazi(sag, 17, Mv.sari, true, modifier = Modifier.padding(start = 12.dp))
        Cizim(12f, 20f, Modifier.padding(start = 12.dp).width(10.dp)) { drawPath(yol("M2 2L10 10L2 18"), Mv.buz, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }

/** Kaydırmalı sayfa. alt = alt sekme çubuğu var mı. */
@Composable
fun Sayfa(ad: String, altYazi: String? = null, boy: Int = 42, cubuk: Boolean = true, kareli: Boolean = true, sag: @Composable RowScope.() -> Unit = {}, ic: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().then(if (kareli) Modifier.masa() else Modifier.background(Mv.zemin)).verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = if (cubuk) 104.dp else 28.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) { Baslik(ad, Modifier.weight(1f), boy); sag() }
        if (altYazi != null) Yazi(altYazi, 17, Mv.buzYazi)
        Spacer(Modifier.height(20.dp)); ic()
    }

// ============================ Açılış ============================
object Acildi { var bitti by mutableStateOf(false) }
/** Ad belirir, altından ince bir çizgi açılır. */
@Composable
fun AcilisEkrani() { val a = remember { Animatable(0f) }; val son = remember { Animatable(1f) }
    LaunchedEffect(Unit) { if (sakin) { Acildi.bitti = true; return@LaunchedEffect }; a.animateTo(1f, tween(900, easing = CubicBezierEasing(.2f, .8f, .2f, 1f))); delay(150); son.animateTo(0f, tween(220)); Acildi.bitti = true }
    Column(Modifier.fillMaxSize().graphicsLayer { alpha = son.value }.background(Mv.zemin).clickable(remember { MutableInteractionSource() }, null) { Acildi.bitti = true }, Arrangement.Center, Alignment.CenterHorizontally) {
        Baslik("Nüsha", Modifier.graphicsLayer { alpha = a.value }, 68); Spacer(Modifier.height(18.dp)); Canvas(Modifier.size(120.dp, 2.dp)) { drawRect(Mv.sari, size = Size(size.width * a.value, size.height)) } } }

// ============================ Taş ortak ============================
/** Ekranın tek büyük bilgisi ve üstündeki açıklama, koyu panelde. */
@Composable
fun BuyukBilgi(sayi: String, koyu: String, geri: String, modifier: Modifier = Modifier, boy: Int = 52) = Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Mv.panel).padding(20.dp, 18.dp)) {
    Text(androidx.compose.ui.text.buildAnnotatedString { pushStyle(androidx.compose.ui.text.SpanStyle(Mv.panelYazi, fontWeight = FontWeight.SemiBold)); append(koyu); pop(); append(geri) }, color = Mv.panelSoluk, fontFamily = Plex, fontSize = 16.sp, lineHeight = 22.sp)
    Text(sayi, Modifier.padding(top = 26.dp), color = Mv.panelYazi, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = boy.sp, lineHeight = (boy * 1.1f).sp, letterSpacing = (-.035).em, maxLines = 1, softWrap = false) }

/** Satırları tek karoda toplar. */
@Composable
fun Liste(modifier: Modifier = Modifier, ic: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Mv.nav).padding(vertical = 6.dp), content = ic)

/** Liste satırı. */
@Composable
fun CizgiSatir(ad: String, sag: String, modifier: Modifier = Modifier, alt: String? = null, vurgu: Boolean = false, tikla: (() -> Unit)? = null) =
    Row(modifier.then(if (tikla != null) Modifier.clickable(role = Role.Button, onClick = tikla) else Modifier).fillMaxWidth().heightIn(min = 54.dp).padding(18.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Yazi(ad, 17, kalin = vurgu, satir = 2); if (!alt.isNullOrBlank()) Yazi(alt, 14, Mv.soluk, satir = 1) }
        if (sag.isNotBlank()) Yazi(sag, 15, if (vurgu) Mv.murekkep else Mv.soluk, vurgu, Modifier.padding(start = 14.dp), satir = 1) }
