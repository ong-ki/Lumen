package com.habittrack.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** True when the glass theme is rendering its dark (obsidian) variant. */
val LocalGlassDark = staticCompositionLocalOf { false }

private val LightGlassScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF64748B),
    tertiary = Color(0xFF10B981),
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkGlassScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF032536),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFCFEFFF),
    secondary = Color(0xFF94A3B8),
    tertiary = Color(0xFF34D399),
    background = Color(0xFF12161A),
    onBackground = Color(0xFFEEF2F6),
    surface = Color(0xFF181D23),
    onSurface = Color(0xFFEEF2F6),
    surfaceVariant = Color(0xFF1C2229),
    onSurfaceVariant = Color(0xFF8B95A1),
    outline = Color(0xFF333D4A),
    outlineVariant = Color(0xFF252C35),
    error = Color(0xFFF45B69),
    errorContainer = Color(0xFF4C1620),
    onErrorContainer = Color(0xFFFFDADD),
)

/** Clean geometric hierarchy: tighter display tracking, semibold titles. */
private val GlassTypography = Typography().run {
    val sans = FontFamily.SansSerif
    fun TextStyle.g(weight: FontWeight, tracking: Float) =
        copy(fontFamily = sans, fontWeight = weight, letterSpacing = tracking.em)
    Typography(
        displaySmall = displaySmall.g(FontWeight.SemiBold, -0.02f),
        headlineLarge = headlineLarge.g(FontWeight.SemiBold, -0.02f),
        headlineMedium = headlineMedium.g(FontWeight.SemiBold, -0.015f),
        headlineSmall = headlineSmall.g(FontWeight.SemiBold, -0.01f),
        titleLarge = titleLarge.g(FontWeight.SemiBold, -0.005f),
        titleMedium = titleMedium.g(FontWeight.SemiBold, 0f),
        titleSmall = titleSmall.g(FontWeight.Medium, 0.005f),
        bodyLarge = bodyLarge.g(FontWeight.Normal, 0f),
        bodyMedium = bodyMedium.g(FontWeight.Normal, 0f),
        bodySmall = bodySmall.g(FontWeight.Normal, 0.005f),
        labelLarge = labelLarge.g(FontWeight.Medium, 0.01f),
        labelMedium = labelMedium.g(FontWeight.Medium, 0.02f),
        labelSmall = labelSmall.copy(fontFamily = sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.03.em),
    )
}

/** Tabular (fixed-width) figures so counts, percentages and streaks don't jitter. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

@Composable
fun HabitTrackTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalGlassDark provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkGlassScheme else LightGlassScheme,
            typography = GlassTypography,
            content = content,
        )
    }
}
