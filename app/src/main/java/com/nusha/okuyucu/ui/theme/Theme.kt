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
private fun fraunces(w: Int) = Font(
    R.font.fraunces, FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w), FontVariation.Setting("opsz", 72f), FontVariation.Setting("SOFT", 50f)),
)

val Inter = FontFamily(inter(400), inter(500), inter(600), inter(700))
val Fraunces = FontFamily(fraunces(400), fraunces(500), fraunces(600), fraunces(700))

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
    Extra(Color(0xFF1F6F5C), Color(0xFFB8893B), Color(0x14000000), Color(0xFF6E6A64), Color(0xFFEDEAE5), Color(0xEFFFFFFF), Color(0x22000000), false)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF1F6F5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EDE5),
    onPrimaryContainer = Color(0xFF0B3A2F),
    secondary = Color(0xFFB8893B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E6CC),
    onSecondaryContainer = Color(0xFF4A3410),
    tertiary = Color(0xFF6F9BD8),
    background = Color(0xFFF7F5F2),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFEFECE7),
    onSurfaceVariant = Color(0xFF5E5A54),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFAF8),
    surfaceContainer = Color(0xFFF3F1ED),
    surfaceContainerHigh = Color(0xFFEDEAE5),
    surfaceContainerHighest = Color(0xFFE6E2DC),
    outline = Color(0xFFD6D1C9),
    outlineVariant = Color(0xFFE7E3DD),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FBF9F),
    onPrimary = Color(0xFF00281F),
    primaryContainer = Color(0xFF14463A),
    onPrimaryContainer = Color(0xFFBDEBDA),
    secondary = Color(0xFFD9AE5F),
    onSecondary = Color(0xFF3A2700),
    secondaryContainer = Color(0xFF4A3812),
    onSecondaryContainer = Color(0xFFF6DFB3),
    tertiary = Color(0xFF9DBEEB),
    background = Color(0xFF0E0F13),
    onBackground = Color(0xFFECEAE6),
    surface = Color(0xFF17181D),
    onSurface = Color(0xFFECEAE6),
    surfaceVariant = Color(0xFF22242A),
    onSurfaceVariant = Color(0xFFA7A4A0),
    surfaceContainerLowest = Color(0xFF0B0C0F),
    surfaceContainerLow = Color(0xFF131418),
    surfaceContainer = Color(0xFF1B1C21),
    surfaceContainerHigh = Color(0xFF222329),
    surfaceContainerHighest = Color(0xFF2A2C32),
    outline = Color(0xFF3A3C43),
    outlineVariant = Color(0xFF2A2C32),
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
        course = scheme.primary, book = Color(0xFFD9AE5F), cardBorder = Color(0x14FFFFFF),
        muted = Color(0xFF9A978F), subtle = Color(0xFF1F2026), glass = Color(0xE61A1B20),
        shadow = Color(0x66000000), isDark = true,
    ) else Extra(
        course = scheme.primary, book = Color(0xFFB8893B), cardBorder = Color(0x12000000),
        muted = Color(0xFF7A766F), subtle = Color(0xFFEFECE7), glass = Color(0xEEFDFCFA),
        shadow = Color(0x1F2A2118), isDark = false,
    )
    CompositionLocalProvider(LocalExtra provides extra) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}
