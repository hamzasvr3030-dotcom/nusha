package com.nusha.okuyucu.ui.yeni

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.absoluteValue

val MaviIsik = Brush.verticalGradient(listOf(Color(0xFFC4DAFF), Color(0xFF86AEF2)))
val AcikKagit = Brush.verticalGradient(listOf(Color(0xFFE4E7EB), Color(0xFFC6CBD3)))
/** Açık gri kâğıdın içindeyken yazılar koyulaşır. */
val LocalKagit = compositionLocalOf { false }
@Composable fun kagitta(r: Color): Color = if (!LocalKagit.current) r else when (r) { Mv.murekkep -> Color(0xFF14161A); Mv.soluk, Mv.buz -> Color(0xFF454C57); Mv.sari -> Color(0xFF274A86); Mv.kiremit -> Color(0xFF93392B); Mv.fosfor -> Color(0xFF9FBFF2); Mv.cizgi -> Color(0xFFAFB6C1); else -> r }

/** Okunan ve cevap taşıyan her şey bu kâğıtta durur; [yigin] arkasında bekleyen kâğıtlar. */
@Composable
fun AcikSayfa(modifier: Modifier = Modifier, ic: Int = 22, yigin: Boolean = false, tikla: (() -> Unit)? = null, icerik: @Composable ColumnScope.() -> Unit) = Box(modifier.fillMaxWidth().padding(top = if (yigin) 28.dp else 0.dp)) { val s = RoundedCornerShape(30.dp)
    if (yigin) { Box(Modifier.matchParentSize().padding(horizontal = 24.dp).offset(y = (-26).dp).clip(s).background(Color(0xFF59606C))); Box(Modifier.matchParentSize().padding(horizontal = 12.dp).offset(y = (-13).dp).clip(s).background(Color(0xFF8A919D))) }
    CompositionLocalProvider(LocalKagit provides true) { Column(Modifier.fillMaxWidth().shadow(14.dp, s).clip(s).background(AcikKagit).then(if (tikla != null) Modifier.clickable(onClick = tikla) else Modifier).padding(ic.dp), content = icerik) } }

@Composable fun Hale(i: ImageVector, renk: Color = Mv.sari, boy: Int = 44) = Box(Modifier.size(boy.dp).clip(CircleShape).background(Mv.cizgi), contentAlignment = Alignment.Center) { Icon(i, null, Modifier.size((boy * .5f).dp), tint = renk) }
@Composable fun Ileri() = Icon(Icons.Rounded.ChevronRight, null, tint = Mv.soluk)
@Composable fun GeriDugmesi(tikla: () -> Unit) = Box(Modifier.padding(end = 4.dp).size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = tikla), contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, "Geri", Modifier.padding(start = 6.dp).size(20.dp), tint = Mv.murekkep) }

/** Dolan halka. */
@Composable
fun Halka(oran: Float, boy: Int, kalin: Int, modifier: Modifier = Modifier, renk: Color = Mv.sari, ic: @Composable ColumnScope.() -> Unit) { val a = acilis(1000)
    Box(modifier.size(boy.dp), contentAlignment = Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = kalin.dp.toPx(); val s = Size(size.width - w, size.height - w); drawArc(Mv.cizgi, 0f, 360f, false, Offset(w / 2, w / 2), s, style = Stroke(w)); if (oran > 0) drawArc(renk, -90f, 360f * oran.coerceIn(.01f, 1f) * a.value, false, Offset(w / 2, w / 2), s, style = Stroke(w, cap = StrokeCap.Round)) }; Column(horizontalAlignment = Alignment.CenterHorizontally, content = ic) } }

private val KAPAK = listOf(0xFF5C86C9 to 0xFF1E3764, 0xFF3F8C86 to 0xFF17443F, 0xFF7B8494 to 0xFF3A414D, 0xFF5D6E9E to 0xFF272F4E, 0xFF5FA0BF to 0xFF1D4759, 0xFF6F8A86 to 0xFF2C403D)
/** Kitap kapağı: rengi adından gelir, üstünde akım çizgileri. */
@Composable
fun Kapak(ad: String, en: Dp, boy: Dp, modifier: Modifier = Modifier, yazi: Int = 22, sira: Int = -1) { val (a, b) = KAPAK[(if (sira >= 0) sira else ad.hashCode().absoluteValue) % KAPAK.size]; val s = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 18.dp, bottomEnd = 18.dp)
    Box(modifier.size(en, boy).shadow(14.dp, s).clip(s).background(Brush.linearGradient(listOf(Color(a), Color(b)))).drawBehindKapak()) { Baslik(ad, Modifier.padding(start = en * .17f, end = 6.dp, top = boy * .09f), yazi, Color.White, 3) } }
private fun Modifier.drawBehindKapak() = drawBehind { val k = size.width / 196f; translate(0f, size.height * .22f) { scale(k, k, Offset.Zero) { repeat(13) { i -> val y = 60f + i * 17; val d = (26 - i * 4) * .9f; drawPath(Path().apply { moveTo(-20f, y); cubicTo(50f, y, 60f, y + if (i < 7) d else -d, 110f, y + d); cubicTo(160f, y + d, 190f, y, 240f, y) }, Color(0xFFE4EEFF).copy(alpha = .42f), style = Stroke(1.7f)) } } }
    drawRect(Brush.horizontalGradient(0f to Color(0x47000000), .6f to Color(0x1AFFFFFF), 1f to Color(0x38000000), endX = size.width * .092f), size = Size(size.width * .092f, size.height)) }
