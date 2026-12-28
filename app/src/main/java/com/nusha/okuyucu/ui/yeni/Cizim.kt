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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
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
import com.nusha.okuyucu.data.sade
import com.nusha.okuyucu.ui.theme.Plex
import com.nusha.okuyucu.ui.theme.Zilla
import kotlinx.coroutines.delay

/** Nüsha 3.0 renkleri: mavi kareli çalışma masası. */
object Mv {
    val zemin = Color(0xFF2747AD); val izgara = Color(0xFF3A5BC4); val nav = Color(0xFF1B2F78); val koyu = Color(0xFF0E1A47); val bos = Color(0xFF5B78D6)
    val murekkep = Color(0xFF1B2A5C); val soluk = Color(0xFF4A5A8F); val sari = Color(0xFFFFD84A); val fosfor = Color(0xFFFFE680)
    val buz = Color(0xFFC9D4F5); val buzAcik = Color(0xFFE4EAFB); val buzYazi = Color(0xFFDCE4FB); val cizgi = Color(0xFFD5DDF5)
    val kiremit = Color(0xFFC2410C); val turuncu = Color(0xFFE2572B); val nane = Color(0xFF9DD3C4); val seftali = Color(0xFFF2B7A0); val beyaz = Color.White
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

/** Mavi zemin, 26 birimlik kareler. */
fun Modifier.masa() = background(Mv.zemin).drawBehind { val a = 26.dp.toPx(); val k = 1.dp.toPx(); var x = a; while (x < size.width) { drawLine(Mv.izgara, Offset(x, 0f), Offset(x, size.height), k); x += a }; var y = a; while (y < size.height) { drawLine(Mv.izgara, Offset(0f, y), Offset(size.width, y), k); y += a } }

@Composable
fun Baslik(t: String, modifier: Modifier = Modifier, boy: Int = 42, renk: Color = Color.White, satir: Int = Int.MAX_VALUE) =
    Text(t, modifier.semantics { heading() }, color = renk, fontFamily = Zilla, fontWeight = FontWeight.Bold, fontSize = boy.sp, lineHeight = (boy * 1.12f).sp, maxLines = satir, overflow = TextOverflow.Ellipsis)
@Composable
fun Yazi(t: String, boy: Int = 17, renk: Color = Color.White, kalin: Boolean = false, modifier: Modifier = Modifier, satir: Int = Int.MAX_VALUE, hiza: TextAlign? = null) =
    Text(t, modifier, color = renk, fontFamily = Plex, fontSize = boy.sp, lineHeight = (boy * 1.38f).sp, fontWeight = if (kalin) FontWeight.SemiBold else FontWeight.Normal, maxLines = satir, overflow = TextOverflow.Ellipsis, textAlign = hiza)
/** Fosforlu kalemle çizilmiş yazı. */
@Composable
fun Fosforlu(t: String, boy: Int = 17, kalin: Boolean = false, modifier: Modifier = Modifier, satir: Int = Int.MAX_VALUE) =
    Text(androidx.compose.ui.text.buildAnnotatedString { pushStyle(androidx.compose.ui.text.SpanStyle(background = Mv.fosfor)); append(t); pop() }, modifier, color = Mv.murekkep, fontFamily = Plex, fontSize = boy.sp, lineHeight = (boy * 1.45f).sp, fontWeight = if (kalin) FontWeight.SemiBold else FontWeight.Normal, maxLines = satir, overflow = TextOverflow.Ellipsis)

@Composable
fun Dugme(t: String, modifier: Modifier = Modifier, renk: Color = Mv.sari, yazi: Color = Mv.murekkep, boy: Int = 56, acik: Boolean = true, tikla: () -> Unit) =
    Box(modifier.heightIn(min = boy.dp).clip(RoundedCornerShape(12.dp)).background(if (acik) renk else renk.copy(alpha = .4f)).clickable(enabled = acik, role = Role.Button, onClick = tikla).padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) { Yazi(t, if (boy >= 54) 18 else 16, yazi, true, satir = 2, hiza = TextAlign.Center) }
@Composable
fun IkonDugme(ikon: ImageVector, ad: String, renk: Color = Mv.nav, tint: Color = Color.White, boy: Int = 48, kose: Int = 24, tikla: () -> Unit) =
    Box(Modifier.size(boy.dp).clip(RoundedCornerShape(kose.dp)).background(renk).clickable(role = Role.Button, onClickLabel = ad, onClick = tikla), contentAlignment = Alignment.Center) { Icon(ikon, ad, Modifier.size((boy * .5f).dp), tint = tint) }
@Composable
fun Rozet(t: String, renk: Color = Mv.sari, yazi: Color = Mv.murekkep, tikla: (() -> Unit)? = null) =
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(renk).then(if (tikla != null) Modifier.clickable(onClick = tikla).heightIn(min = 44.dp) else Modifier).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) { Yazi(t, 17, yazi, true, satir = 1) }
@Composable
fun Kagit(modifier: Modifier = Modifier, renk: Color = Color.White, ic: Int = 20, tikla: (() -> Unit)? = null, icerik: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().background(renk).then(if (tikla != null) Modifier.clickable(onClick = tikla) else Modifier).padding(ic.dp), content = icerik)

@Composable
fun AnahtarKart(ad: String, alt: String, acik: Boolean, modifier: Modifier = Modifier, degis: (Boolean) -> Unit) {
    val x by animateDpAsState(if (acik) 24.dp else 0.dp, if (sakin) snap() else tween(200), label = "a")
    Row(modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(20.dp)).background(Mv.nav).toggleable(acik, role = Role.Switch, onValueChange = degis).padding(18.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Yazi(ad, 18, kalin = true); Yazi(alt, 15, Mv.buz) }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.size(56.dp, 32.dp).clip(CircleShape).background(if (acik) Color(0xFFC98A00) else Color(0xFF7D8790)).padding(4.dp)) { Box(Modifier.offset(x = x).size(24.dp).clip(CircleShape).background(Color.White)) }
    }
}
@Composable
fun SatirKart(ad: String, alt: String, modifier: Modifier = Modifier, renk: Color = Mv.nav, sag: String = "", tikla: () -> Unit) =
    Row(modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(20.dp)).background(renk).clickable(role = Role.Button, onClick = tikla).padding(18.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Yazi(ad, 18, kalin = true); if (alt.isNotBlank()) Yazi(alt, 15, Mv.buz) }
        if (sag.isNotBlank()) Yazi(sag, 17, Mv.sari, true, modifier = Modifier.padding(start = 12.dp))
        Cizim(12f, 20f, Modifier.padding(start = 12.dp).width(10.dp)) { drawPath(yol("M2 2L10 10L2 18"), Mv.buz, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }

/** Kaydırmalı sayfa. alt = alt sekme çubuğu var mı. */
@Composable
fun Sayfa(ad: String, altYazi: String? = null, boy: Int = 42, cubuk: Boolean = true, kareli: Boolean = true, sag: @Composable RowScope.() -> Unit = {}, ic: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().then(if (kareli) Modifier.masa() else Modifier.background(Mv.zemin)).verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = if (cubuk) 92.dp else 28.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) { Baslik(ad, Modifier.weight(1f), boy); sag() }
        if (altYazi != null) Yazi(altYazi, 17, Mv.buzYazi)
        Spacer(Modifier.height(20.dp)); ic()
    }

// ============================ Konuya göre çizimler ============================
private val kesik = { f: Float -> PathEffect.dashPathEffect(floatArrayOf(9f, 8f), -f) }
private fun DrawScope.ince(d: String, r: Color, k: Float, e: PathEffect? = null) = drawPath(yol(d), r, style = Stroke(k, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = e))

/** Ders adına göre küçük hareketli çizim (190 × 96). */
@Composable
fun DersCizimi(ders: String, modifier: Modifier = Modifier) {
    val t = dongu(3000); val h = dongu(1200); val s = dongu(2400, true); val a = sade(ders)
    Cizim(190f, 96f, modifier, "$ders çizimi") {
        val m = Mv.murekkep; val k = Mv.kiremit; val v = Mv.zemin
        when {
            "akis" in a || "hidro" in a -> { ince("M4 14H70C92 14 96 32 118 32H186M4 82H70C92 82 96 64 118 64H186", m, 2.5f); ince("M4 30H72M4 48H72M4 66H72", k, 2.5f, kesik(t.value * 68)); ince("M116 42H186M116 54H186", k, 2.5f, kesik(h.value * 68)) }
            "isi" in a -> { drawRect(Mv.buz, Offset(70f, 8f), Size(34f, 80f)); ince("M70 8V88M104 8V88", m, 2.5f); listOf(24f, 48f, 72f).forEach { y -> ince("M6 ${y}q8 -9 16 0t16 0t16 0", k, 2.5f, kesik(t.value * 68)); ince("M112 ${y}H178M170 ${y - 6}L178 ${y}L170 ${y + 6}", k, 2.5f) } }
            "termo" in a || "sogut" in a -> { ince("M40 10H160V86H40Z", m, 2.5f); val x = 86 + s.value * 34; drawRect(v, Offset(x, 12f), Size(12f, 72f)); ince("M${x + 12} 48H186", m, 5f); listOf(20f to 28f, 58f to 60f, 48f to 36f, 66f to 24f).forEachIndexed { i, (dx, dy) -> drawCircle(k, 4f, Offset(34f + dx * (1 - s.value * .1f * i), dy)) } }
            "muka" in a || "statik" in a -> { val e = s.value * 10; ince("M12 40Q95 ${40 + e * 2} 178 40M12 56Q95 ${56 + e * 2} 178 56M12 40V56M178 40V56", m, 2.5f); ince("M12 58L4 74H20ZM178 58L170 74H186Z", m, 2.5f); ince("M95 ${2 + e}V${30 + e}M88 ${22 + e}L95 ${32 + e}L102 ${22 + e}", k, 3f) }
            "makine" in a || "disli" in a -> { fun disli(x: Float, y: Float, r: Float, n: Int, ac: Float, c: Color) { rotate(ac, Offset(x, y)) { for (i in 0 until n) rotate(360f / n * i, Offset(x, y)) { drawRect(c, Offset(x - 4.5f, y - r - 7), Size(9f, 10f)) } }; drawCircle(c, r, Offset(x, y)); drawCircle(Color.White, r * .4f, Offset(x, y)) }
                disli(64f, 48f, 30f, 12, t.value * 30, m); disli(122f, 48f, 18f, 8, -t.value * 45 + 22, k) }
            "mekan" in a || "dinam" in a -> { val o = t.value * 6.2832f; val ax = 44 + 22 * kotlin.math.cos(o); val ay = 60 + 22 * kotlin.math.sin(o); val bx = ax + kotlin.math.sqrt(100f * 100f - (60 - ay) * (60 - ay)); drawCircle(Mv.buz, 22f, Offset(44f, 60f), style = Stroke(2f)); drawLine(m, Offset(44f, 60f), Offset(ax, ay), 5f, StrokeCap.Round); drawLine(v, Offset(ax, ay), Offset(bx, 60f), 5f, StrokeCap.Round); drawRect(k, Offset(bx - 14, 48f), Size(28f, 24f)); drawCircle(m, 5f, Offset(44f, 60f)); drawCircle(m, 5f, Offset(ax, ay)); ince("M96 74H186", m, 2.5f) }
            "malz" in a -> { for (i in 0..3) for (j in 0..2) { val x = 40f + i * 34; val y = 18f + j * 30; if (i < 3) drawLine(Mv.buz, Offset(x, y), Offset(x + 34, y), 2.5f); if (j < 2) drawLine(Mv.buz, Offset(x, y), Offset(x, y + 30), 2.5f); drawCircle(if ((i + j) % 2 == 0) m else k, 7f + s.value * 1.5f, Offset(x, y)) } }
            "ekon" in a || "istat" in a -> { listOf(24f, 40f, 34f, 56f, 72f).forEachIndexed { i, b -> val y = b * (.88f + .12f * s.value); drawRect(if (i == 4) k else v, Offset(24f + i * 30, 86 - y), Size(20f, y)) }; ince("M10 86H184", m, 2.5f) }
            else -> { drawRect(Mv.buz, Offset(58f, 12f), Size(62f, 78f)); translate(top = -s.value * 5) { drawRect(Color.White, Offset(66f, 8f), Size(62f, 78f)); drawRect(m, Offset(66f, 8f), Size(62f, 78f), style = Stroke(2.5f)); ince("M76 26H118M76 40H118M76 54H102", k, 3f) } }
        }
    }
}

/** Üç kâğıtlık yığın amblemi. */
@Composable
fun KagitYigini(modifier: Modifier = Modifier) { val s = dongu(2500, true)
    Cizim(112f, 112f, modifier) { rotate(-10f, Offset(53f, 58f)) { drawRect(Mv.buz, Offset(20f, 16f), Size(66f, 84f)) }; rotate(8f, Offset(59f, 58f)) { drawRect(Mv.sari, Offset(26f, 16f), Size(66f, 84f)) }
        translate(top = -9 * s.value) { drawRect(Color.White, Offset(24f, 14f), Size(66f, 84f)); drawPath(yol("M34 34h46M34 48h46M34 62h28"), Mv.zemin, style = Stroke(5f)) } } }

// ============================ Açılış ============================
object Acildi { var bitti by mutableStateOf(false) }
@Composable
fun AcilisEkrani() {
    val a = remember { Animatable(0f) }; val son = remember { Animatable(1f) }
    LaunchedEffect(Unit) { if (sakin) { Acildi.bitti = true; return@LaunchedEffect }; a.animateTo(1f, tween(1800, easing = LinearEasing)); delay(200); son.animateTo(0f, tween(260)); Acildi.bitti = true }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = son.value }.background(Mv.zemin).clickable(remember { MutableInteractionSource() }, null) { Acildi.bitti = true }) {
        Canvas(Modifier.fillMaxSize()) { val k = size.width / 250f; val e = CubicBezierEasing(.2f, .8f, .2f, 1f); fun f(b: Float) = 1 - e.transform((a.value * 1.8f - b).coerceIn(0f, 1f))
            val dy = (size.height / k - 500f) * .4f
            scale(k, k, Offset.Zero) { translate(top = dy) {
                f(0f).let { p -> translate(-190 * p, -60 * p) { rotate(-9 - 30 * p, Offset(120f, 215f)) { drawRect(Mv.buz, Offset(50f, 120f), Size(140f, 190f)) } } }
                f(.15f).let { p -> translate(200 * p, -40 * p) { rotate(7 + 30 * p, Offset(132f, 217f)) { drawRect(Mv.sari, Offset(62f, 122f), Size(140f, 190f)) } } }
                translate(top = 500 * f(.3f)) { drawRect(Color.White, Offset(55f, 125f), Size(140f, 190f)); drawPath(yol("M75 160h100M75 185h100M75 210h64"), Mv.zemin, style = Stroke(7f)) } } } }
        Baslik("Nüsha", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 64.dp).graphicsLayer { val g = FastOutSlowInEasing.transform(((a.value * 1.8f - 1.1f) / .7f).coerceIn(0f, 1f)); alpha = g; translationY = (1 - g) * 40.dp.toPx() }, 80)
    }
}
