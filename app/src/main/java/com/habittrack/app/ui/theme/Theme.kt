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
    primary = Color(0xFF2196F3),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6ECFF),
    onPrimaryContainer = Color(0xFF002A4D),
    secondary = Color(0xFF5E6B7A),
    tertiary = Color(0xFF2FB463),
    background = Color(0xFFF2F4F7),
    onBackground = Color(0xFF161A1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF161A1F),
    surfaceVariant = Color(0xFFE7EBF0),
    onSurfaceVariant = Color(0xFF6B7480),
    outline = Color(0xFFAAB3BE),
    outlineVariant = Color(0xFFDDE2E8),
    error = Color(0xFFD93A4A),
    errorContainer = Color(0xFFFFDADD),
    onErrorContainer = Color(0xFF5C0A14),
)

private val DarkGlassScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF032536),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFCFEFFF),
    secondary = Color(0xFFA3AEBB),
    tertiary = Color(0xFF3DD47A),
    background = Color(0xFF171B20),
    onBackground = Color(0xFFEDF1F5),
    surface = Color(0xFF1F242B),
    onSurface = Color(0xFFEDF1F5),
    surfaceVariant = Color(0xFF252B34),
    onSurfaceVariant = Color(0xFF8B95A1),
    outline = Color(0xFF465060),
    outlineVariant = Color(0xFF2B323C),
    error = Color(0xFFFF8A94),
    errorContainer = Color(0xFF5C1620),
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
