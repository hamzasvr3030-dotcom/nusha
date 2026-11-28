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

private fun inter(w: Int) = Font(R.font.inter, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
private fun gelasio(w: Int) = Font(R.font.gelasio, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Inter = FontFamily(inter(400), inter(500), inter(600), inter(700))
/** 2.0: belge ve kart başlıkları için Gelasio (eski adıyla korunuyor). */
val Fraunces = FontFamily(gelasio(400), gelasio(500), gelasio(600), gelasio(700))
val Gelasio = Fraunces

/** Nüsha 2.0 paleti: kâğıt #f3f1ec, beyaz #ffffff, indigo #4f46e5, gök #0ea5e9, mürekkep #1a1e3a. */
object NC {
    val Paper = Color(0xFFF3F1EC); val White = Color(0xFFFFFFFF); val Indigo = Color(0xFF4F46E5); val Sky = Color(0xFF0EA5E9); val Ink = Color(0xFF1A1E3A)
    val Good = Color(0xFF16A34A); val Bad = Color(0xFFE0567A); val Warn = Color(0xFFF59E0B); val Again = Color(0xFFE0567A); val Hard = Color(0xFFF59E0B); val Easy = Color(0xFF0EA5E9)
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

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF0EA5E9),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF0EA5E9),
    background = Color(0xFFF3F1EC),
    onBackground = Color(0xFF1A1E3A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1E3A),
    surfaceVariant = Color(0xFFEAE7E0),
    onSurfaceVariant = Color(0xFF555A75),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF9F6),
    surfaceContainer = Color(0xFFF0EEE8),
    surfaceContainerHigh = Color(0xFFEAE7E0),
    surfaceContainerHighest = Color(0xFFE2DFD7),
    outline = Color(0xFFD5D2CA),
    outlineVariant = Color(0xFFE6E3DC),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8B8CF8),
    onPrimary = Color(0xFF14123D),
    primaryContainer = Color(0xFF2E2A7A),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF062B3F),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF38BDF8),
    background = Color(0xFF10122A),
    onBackground = Color(0xFFECEDF7),
    surface = Color(0xFF181B36),
    onSurface = Color(0xFFECEDF7),
    surfaceVariant = Color(0xFF232747),
    onSurfaceVariant = Color(0xFFA9ADC8),
    surfaceContainerLowest = Color(0xFF0B0D20),
    surfaceContainerLow = Color(0xFF14172F),
    surfaceContainer = Color(0xFF1B1E3A),
    surfaceContainerHigh = Color(0xFF232747),
    surfaceContainerHighest = Color(0xFF2B2F52),
    outline = Color(0xFF3A3F66),
    outlineVariant = Color(0xFF2B2F52),
    error = Color(0xFFF2B8B5),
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
fun NushaTheme(appTheme: AppTheme, dynamic: Boolean, content: @Composable () -> Unit) {
    val dark = when (appTheme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }
    val ctx = LocalContext.current
    val scheme: ColorScheme = if (dynamic && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else if (dark) DarkColors else LightColors
    val extra = if (dark) Extra(
        course = scheme.primary, book = Color(0xFF38BDF8), cardBorder = Color(0x14FFFFFF),
        muted = Color(0xFF9A9EBB), subtle = Color(0xFF20243F), glass = Color(0xE6181B36),
        shadow = Color(0x66000000), isDark = true,
    ) else Extra(
        course = scheme.primary, book = Color(0xFF0EA5E9), cardBorder = Color(0x121A1E3A),
        muted = Color(0xFF6B6F86), subtle = Color(0xFFEAE7E0), glass = Color(0xEEFFFFFF),
        shadow = Color(0x1F1A1E3A), isDark = false,
    )
    CompositionLocalProvider(LocalExtra provides extra) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}
