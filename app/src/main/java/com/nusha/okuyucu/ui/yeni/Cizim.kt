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

/** Grafit tasarımı: koyu zemin, ışık alan yüzeyler; okunan şey açık gri kâğıtta durur. murekkep yazı rengidir, zemin vurgulu düğmenin üstündeki yazıdır. */
object Mv {
    val zemin = Color(0xFF14161A); val nav = Color(0xFF2E323B); val koyu = Color(0xFF1E2127); val izgara = Color(0xFF363B45); val bos = Color(0xFF454B57)
    val murekkep = Color(0xFFF4F6F9); val soluk = Color(0xFFA3A9B4); val sari = Color(0xFF9BBDF5); val fosfor = Color(0xFF34507F); val vurguZemin = Color(0xFF3A4C6C)
    val buz = Color(0xFFA2A8B3); val buzAcik = Color(0xFF363B45); val buzYazi = soluk; val cizgi = Color(0xFF373C46)
    val kiremit = Color(0xFFF0A094); val turuncu = kiremit; val nane = Color(0xFF7ED6C6); val seftali = Color(0xFFF2B0A5)
    fun Modifier.zemin0() = this.zemin()
    fun Modifier.cam0(s: androidx.compose.ui.graphics.Shape) = this.cam(s)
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

fun Modifier.masa() = this

@Composable
fun Baslik(t: String, modifier: Modifier = Modifier, boy: Int = 42, renk: Color = Mv.murekkep, satir: Int = Int.MAX_VALUE) =
    Text(t, modifier.semantics { heading() }, color = kagitta(renk), fontFamily = if (t.any { it in 'Ͱ'..'Ͽ' || it in '₀'..'₟' || it == '√' || it == '∫' }) androidx.compose.ui.text.font.FontFamily.Serif else com.nusha.okuyucu.ui.theme.Zilla, fontWeight = FontWeight.Medium, fontSize = (boy * if (boy >= 56) .8f else .82f).sp, lineHeight = (boy * .96f).sp, letterSpacing = if (boy >= 56) (-.04).em else (-.02).em, maxLines = satir, overflow = TextOverflow.Ellipsis)
@Composable
fun Yazi(t: String, boy: Int = 17, renk: Color = Mv.murekkep, kalin: Boolean = false, modifier: Modifier = Modifier, satir: Int = Int.MAX_VALUE, hiza: TextAlign? = null) =
    Text(t, modifier, color = kagitta(renk), fontFamily = Plex, fontSize = boy.sp, lineHeight = (boy * 1.38f).sp, fontWeight = if (kalin) FontWeight.SemiBold else FontWeight.Normal, maxLines = satir, overflow = TextOverflow.Ellipsis, textAlign = hiza)
/** Fosforlu kalemle çizilmiş yazı. */
@Composable
fun Fosforlu(t: String, boy: Int = 17, kalin: Boolean = false, modifier: Modifier = Modifier, satir: Int = Int.MAX_VALUE) =
    Text(androidx.compose.ui.text.buildAnnotatedString { pushStyle(androidx.compose.ui.text.SpanStyle(background = kagitta(Mv.fosfor))); append(t); pop() }, modifier, color = kagitta(Mv.murekkep), fontFamily = Plex, fontSize = boy.sp, lineHeight = (boy * 1.45f).sp, fontWeight = if (kalin) FontWeight.SemiBold else FontWeight.Normal, maxLines = satir, overflow = TextOverflow.Ellipsis)

/** Birincil düğme buz mavisi, [Mv.murekkep] ile açık, ötekiler koyu. */
@Composable
fun Dugme(t: String, modifier: Modifier = Modifier, renk: Color = Mv.sari, yazi: Color = Mv.zemin, boy: Int = 56, acik: Boolean = true, tikla: () -> Unit) { val koyu = renk == Mv.nav || renk == Mv.cizgi; val kagit = LocalKagit.current && koyu
    Box(modifier.heightIn(min = boy.dp).graphicsLayer { alpha = if (acik) 1f else .4f }.clip(CircleShape).background(when { renk == Mv.sari -> MaviIsik; renk == Mv.murekkep -> Brush.verticalGradient(listOf(Color(0xFFF2F4F7), Color(0xFFCDD3DC))); kagit -> SolidColor(Color(0xFFAFB6C1)); koyu -> SolidColor(Mv.cizgi); else -> SolidColor(renk) }).clickable(enabled = acik, role = Role.Button, onClick = tikla).padding(horizontal = 18.dp, vertical = 6.dp), contentAlignment = Alignment.Center) { CompositionLocalProvider(LocalKagit provides kagit) { Yazi(t, if (boy >= 54) 17 else 16, if (koyu) Mv.murekkep else yazi, true, satir = 2, hiza = TextAlign.Center) } } }
@Composable
fun IkonDugme(ikon: ImageVector, ad: String, renk: Color = Mv.nav, tint: Color = Mv.murekkep, boy: Int = 48, @Suppress("UNUSED_PARAMETER") kose: Int = 16, tikla: () -> Unit) =
    Box(Modifier.size(boy.dp).then(if (renk == Mv.nav) Modifier.cam(CircleShape, golge = 4.dp) else Modifier.clip(CircleShape).background(if (renk == Mv.sari) MaviIsik else SolidColor(renk))).clickable(role = Role.Button, onClickLabel = ad, onClick = tikla), contentAlignment = Alignment.Center) { Icon(ikon, ad, Modifier.size((boy * .5f).dp), tint = if (renk == Mv.sari) Mv.zemin else tint) }
@Composable
fun Rozet(t: String, renk: Color = Mv.sari, yazi: Color = Mv.zemin, tikla: (() -> Unit)? = null) =
    Box(Modifier.clip(CircleShape).background(if (renk == Mv.sari) MaviIsik else SolidColor(if (renk == Mv.nav) Mv.cizgi else renk)).then(if (tikla != null) Modifier.clickable(onClick = tikla).heightIn(min = 44.dp) else Modifier).padding(horizontal = 16.dp, vertical = 7.dp), contentAlignment = Alignment.Center) { Yazi(t, 16, yazi, true, satir = 1) }
/** Koyu yüzey; renkli istenirse açık kâğıda döner. */
@Composable
fun Kagit(modifier: Modifier = Modifier, renk: Color = Mv.nav, ic: Int = 20, tikla: (() -> Unit)? = null, icerik: @Composable ColumnScope.() -> Unit) = if (renk == Mv.nav || renk == Mv.vurguZemin)
    Column(modifier.fillMaxWidth().cam(RoundedCornerShape(28.dp), secili = renk == Mv.vurguZemin).then(if (tikla != null) Modifier.clickable(onClick = tikla) else Modifier).padding(ic.dp), content = icerik) else AcikSayfa(modifier, ic, tikla = tikla, icerik = icerik)

@Composable
fun AnahtarKart(ad: String, alt: String, acik: Boolean, modifier: Modifier = Modifier, ikon: ImageVector? = null, degis: (Boolean) -> Unit) {
    val x by animateDpAsState(if (acik) 22.dp else 0.dp, if (sakin) snap() else tween(200), label = "a")
    Row(modifier.fillMaxWidth().heightIn(min = 66.dp).toggleable(acik, role = Role.Switch, onValueChange = degis).padding(18.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (ikon != null) { Hale(ikon); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) { Yazi(ad, 17, kalin = true); Yazi(alt, 15, Mv.soluk) }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.size(54.dp, 32.dp).clip(CircleShape).background(if (acik) MaviIsik else SolidColor(Color(0xFF4A5160))).padding(3.dp)) { Box(Modifier.offset(x = x).size(26.dp).clip(CircleShape).background(Color.White)) }
    }
}
/** Liste içindeki satır: simge, ad, altı, sağda bilgi. */
@Composable
fun Satirlik(ad: String, alt: String = "", ikon: ImageVector? = null, sag: String = "", bas: (@Composable () -> Unit)? = null, tikla: () -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = tikla).heightIn(min = 64.dp).padding(18.dp, 7.dp), verticalAlignment = Alignment.CenterVertically) { if (bas != null) bas() else if (ikon != null) Hale(ikon)
        Column(Modifier.weight(1f).padding(start = if (ikon != null || bas != null) 14.dp else 0.dp, end = 10.dp)) { Yazi(ad, 17, kalin = true, satir = 2); if (alt.isNotBlank()) Yazi(alt, 15, Mv.soluk, satir = 2) }; if (sag.isNotBlank()) Yazi(sag, 16, Mv.sari, true); Ileri() }
@Composable
fun SatirKart(ad: String, alt: String, modifier: Modifier = Modifier, renk: Color = Mv.nav, sag: String = "", tikla: () -> Unit) =
    Row(modifier.fillMaxWidth().heightIn(min = 70.dp).then(if (renk == Mv.nav) Modifier.cam(RoundedCornerShape(26.dp), golge = 4.dp) else Modifier.clip(RoundedCornerShape(24.dp)).background(renk)).clickable(role = Role.Button, onClick = tikla).padding(18.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Yazi(ad, 17, kalin = true); if (alt.isNotBlank()) Yazi(alt, 15, Mv.soluk) }
        if (sag.isNotBlank()) Yazi(sag, 17, Mv.sari, true, modifier = Modifier.padding(start = 12.dp)); Ileri() }

/** Sayfalara geri gidişi verir; kök sekmede yoktur. */
val LocalGeri = compositionLocalOf<(() -> Unit)?> { null }
/** Kaydırmalı sayfa. cubuk = altta sekme çubuğu var mı. */
@Composable
fun Sayfa(ad: String, altYazi: String? = null, boy: Int = 42, cubuk: Boolean = true, sag: @Composable RowScope.() -> Unit = {}, ic: @Composable ColumnScope.() -> Unit) { val geri = LocalGeri.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = if (cubuk && geri == null) 104.dp else 28.dp)) {
        BaslikSatiri(ad, altYazi, if (geri == null) boy.coerceAtMost(42) else boy.coerceAtMost(30), sag); Spacer(Modifier.height(18.dp)); ic()
    } }
@Composable
fun BaslikSatiri(ad: String, altYazi: String?, boy: Int, sag: @Composable RowScope.() -> Unit) { val geri = LocalGeri.current
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { if (geri != null) GeriDugmesi(geri) else Spacer(Modifier.width(6.dp)); Column(Modifier.weight(1f)) { Baslik(ad, boy = boy, satir = 2); if (altYazi != null) Yazi(altYazi, 15, Mv.soluk, satir = 2) }; sag() } }

// ============================ Açılış ============================
object Acildi { var bitti by mutableStateOf(false) }
/** Logo parlayarak belirir, altında ad. */
@Composable
fun AcilisEkrani() { val a = remember { Animatable(0f) }; val son = remember { Animatable(1f) }
    LaunchedEffect(Unit) { if (sakin) { Acildi.bitti = true; return@LaunchedEffect }; a.animateTo(1f, tween(800, easing = CubicBezierEasing(.2f, .8f, .2f, 1f))); delay(150); son.animateTo(0f, tween(220)); Acildi.bitti = true }
    Column(Modifier.fillMaxSize().graphicsLayer { alpha = son.value }.zemin().clickable(remember { MutableInteractionSource() }, null) { Acildi.bitti = true }, Arrangement.Center, Alignment.CenterHorizontally) {
        Canvas(Modifier.graphicsLayer { alpha = a.value; scaleX = .86f + .14f * a.value; scaleY = scaleX }.size(124.dp).cam(RoundedCornerShape(36.dp), Color(0xFF7C8593), Color(0xFF3A414D), 16.dp)) { val k = size.width * .62f / 31f; val b = size.width * .19f; translate(b, b) { scale(k, k, Offset.Zero) { drawPath(yol("M9 8h10a3 3 0 0 1 3 3v12H12a3 3 0 0 1 -3 -3zM13 13h5"), Color.White, style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }
        Spacer(Modifier.height(24.dp)); Baslik("Nüsha", Modifier.graphicsLayer { alpha = a.value; translationY = (1 - a.value) * 14.dp.toPx() }, 56) } }

/** Satırları tek yüzeyde toplar. */
@Composable
fun Liste(modifier: Modifier = Modifier, ic: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().cam(RoundedCornerShape(30.dp)).padding(vertical = 6.dp), content = ic)
