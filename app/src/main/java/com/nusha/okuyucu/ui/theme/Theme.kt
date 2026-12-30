@file:OptIn(ExperimentalTextApi::class)

package com.nusha.okuyucu.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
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
val Plex = FontFamily(hanken(R.font.onest_regular, 400), hanken(R.font.onest_medium, 500), hanken(R.font.onest_semibold, 600), hanken(R.font.onest_bold, 700))
val Zilla = Plex

val Inter = Plex
val Fraunces = Zilla
val Gelasio = Fraunces

/** Gece tasarımı: kömür zemin, tek soluk mavi. */
object NC {
    val Paper = Color(0xFFD9DDDE); val White = Color(0xFF1E2326); val Indigo = Color(0xFF2A3034); val Sky = Color(0xFF3B6B58); val Ink = Color(0xFFD9DDDE)
    val Good = Color(0xFF3B6B58); val Bad = Color(0xFFA3392C); val Warn = Color(0xFF2A3034); val Again = Color(0xFFA3392C); val Hard = Color(0xFF2A3034); val Easy = Color(0xFF3B6B58)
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

private val MasaColors = androidx.compose.material3.lightColorScheme(
    primary = Color(0xFF2A3034), onPrimary = Color(0xFFD9DDDE), primaryContainer = Color(0xFFCFD6D8), onPrimaryContainer = Color(0xFF1E2326),
    secondary = Color(0xFF50585C), onSecondary = Color(0xFFD9DDDE), secondaryContainer = Color(0xFFCFD6D8), onSecondaryContainer = Color(0xFF1E2326), tertiary = Color(0xFF3B6B58), onTertiary = Color(0xFFD9DDDE),
    background = Color(0xFFD9DDDE), onBackground = Color(0xFF1E2326), surface = Color(0xFFEFF1F1), onSurface = Color(0xFF1E2326), surfaceVariant = Color(0xFFE1E6E7), onSurfaceVariant = Color(0xFF50585C),
    surfaceContainerLowest = Color(0xFFCFD5D7), surfaceContainerLow = Color(0xFFEFF1F1), surfaceContainer = Color(0xFFEFF1F1), surfaceContainerHigh = Color(0xFFEFF1F1), surfaceContainerHighest = Color(0xFFE1E6E7),
    outline = Color(0xFF98A2A7), outlineVariant = Color(0xFFCFD6D8), error = Color(0xFFA3392C), onError = Color(0xFFD9DDDE),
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
    val extra = Extra(course = Color(0xFF2A3034), book = Color(0xFF3B6B58), cardBorder = Color(0x14000000), muted = Color(0xFF50585C), subtle = Color(0xFFEFF1F1), glass = Color(0xFFEFF1F1), shadow = Color(0x22000000), isDark = false)
    CompositionLocalProvider(LocalExtra provides extra) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}
