@file:OptIn(ExperimentalTextApi::class)

package com.nusha.okuyucu.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.nusha.okuyucu.R
import com.nusha.okuyucu.data.AppTheme

private fun hanken(k: Int, w: Int) = Font(k, FontWeight(w))
val Plex = FontFamily(hanken(R.font.hanken_light, 300), hanken(R.font.hanken_regular, 400), hanken(R.font.hanken_medium, 500), hanken(R.font.hanken_semibold, 600), hanken(R.font.hanken_bold, 700))
val Zilla = Plex

val Inter = Plex
val Fraunces = Zilla
val Gelasio = Fraunces

/** Gece tasarımı: kömür zemin, tek soluk mavi. */
object NC {
    val Paper = Color(0xFF121416); val White = Color(0xFFE6E8E9); val Indigo = Color(0xFF9DB3D6); val Sky = Color(0xFF94BFAB); val Ink = Color(0xFF121416)
    val Good = Color(0xFF94BFAB); val Bad = Color(0xFFE08A80); val Warn = Color(0xFF9DB3D6); val Again = Color(0xFFE08A80); val Hard = Color(0xFF9DB3D6); val Easy = Color(0xFF94BFAB)
}

@Immutable
data class Extra(
    val course: Color,
    val book: Color,
    val cardBorder: Color,
    val muted: Color,
    val subtle: Color,
    val glass: Color,
    val shadow: Color,
    val isDark: Boolean,
)

val LocalExtra = staticCompositionLocalOf {
    Extra(Color(0xFF4F46E5), Color(0xFF0EA5E9), Color(0x14000000), Color(0xFF6B6F86), Color(0xFFEAE7E0), Color(0xEFFFFFFF), Color(0x22000000), false)
}

private val MasaColors = darkColorScheme(
    primary = Color(0xFF9DB3D6), onPrimary = Color(0xFF121416), primaryContainer = Color(0xFF2C3034), onPrimaryContainer = Color(0xFFE6E8E9),
    secondary = Color(0xFF9BA1A5), onSecondary = Color(0xFF121416), secondaryContainer = Color(0xFF2C3034), onSecondaryContainer = Color(0xFFE6E8E9), tertiary = Color(0xFF94BFAB), onTertiary = Color(0xFF121416),
    background = Color(0xFF121416), onBackground = Color(0xFFE6E8E9), surface = Color(0xFF1D2023), onSurface = Color(0xFFE6E8E9), surfaceVariant = Color(0xFF24282B), onSurfaceVariant = Color(0xFF9BA1A5),
    surfaceContainerLowest = Color(0xFF0D0F10), surfaceContainerLow = Color(0xFF1D2023), surfaceContainer = Color(0xFF1D2023), surfaceContainerHigh = Color(0xFF1D2023), surfaceContainerHighest = Color(0xFF24282B),
    outline = Color(0xFF5A6167), outlineVariant = Color(0xFF2C3034), error = Color(0xFFE08A80), onError = Color(0xFF121416),
)

private fun typography(): Typography {
    val base = TextStyle(fontFamily = Inter, letterSpacing = 0.sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None))
    val serif = base.copy(fontFamily = Fraunces)
    return Typography(
        displayLarge = serif.copy(fontSize = 44.sp, fontWeight = FontWeight(600), lineHeight = 50.sp, letterSpacing = (-0.02).em),
        displayMedium = serif.copy(fontSize = 36.sp, fontWeight = FontWeight(600), lineHeight = 42.sp, letterSpacing = (-0.02).em),
        displaySmall = serif.copy(fontSize = 30.sp, fontWeight = FontWeight(600), lineHeight = 36.sp, letterSpacing = (-0.015).em),
        headlineLarge = serif.copy(fontSize = 28.sp, fontWeight = FontWeight(600), lineHeight = 34.sp),
        headlineMedium = serif.copy(fontSize = 24.sp, fontWeight = FontWeight(600), lineHeight = 30.sp),
        headlineSmall = serif.copy(fontSize = 20.sp, fontWeight = FontWeight(600), lineHeight = 26.sp),
        titleLarge = serif.copy(fontSize = 20.sp, fontWeight = FontWeight(600), lineHeight = 26.sp),
        titleMedium = base.copy(fontSize = 16.sp, fontWeight = FontWeight(600), lineHeight = 22.sp),
        titleSmall = base.copy(fontSize = 14.sp, fontWeight = FontWeight(600), lineHeight = 20.sp),
        bodyLarge = base.copy(fontSize = 16.sp, fontWeight = FontWeight(400), lineHeight = 24.sp),
        bodyMedium = base.copy(fontSize = 14.sp, fontWeight = FontWeight(400), lineHeight = 20.sp),
        bodySmall = base.copy(fontSize = 12.sp, fontWeight = FontWeight(400), lineHeight = 16.sp),
        labelLarge = base.copy(fontSize = 14.sp, fontWeight = FontWeight(600), lineHeight = 20.sp),
        labelMedium = base.copy(fontSize = 12.sp, fontWeight = FontWeight(600), lineHeight = 16.sp),
        labelSmall = base.copy(fontSize = 11.sp, fontWeight = FontWeight(600), lineHeight = 14.sp, letterSpacing = 0.06.em),
    )
}

private val AppTypography = typography()

/** Rakamların eşit genişlikte olduğu stil. */
val TabularNums = TextStyle(fontFeatureSettings = "tnum")

@Composable
fun NushaTheme(content: @Composable () -> Unit) {
    val scheme = MasaColors
    val extra = Extra(course = Color(0xFF9DB3D6), book = Color(0xFF94BFAB), cardBorder = Color(0x1FFFFFFF), muted = Color(0xFF9BA1A5), subtle = Color(0xFF1D2023), glass = Color(0xFF1D2023), shadow = Color(0x66000000), isDark = true)
    CompositionLocalProvider(LocalExtra provides extra) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}
