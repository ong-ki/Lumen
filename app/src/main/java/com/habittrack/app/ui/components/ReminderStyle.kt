package com.habittrack.app.ui.components

import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import com.habittrack.app.data.ReminderFontStyle

val ReminderFontStyle.fontFamily: FontFamily
    get() = when (this) {
        ReminderFontStyle.EDITORIAL_SERIF_ITALIC, ReminderFontStyle.CLASSIC_SERIF -> FontFamily.Serif
        ReminderFontStyle.CLEAN_SANS -> FontFamily.SansSerif
        ReminderFontStyle.MODERN_MONO -> FontFamily.Monospace
        ReminderFontStyle.SOFT_ROUNDED -> FontFamily.Cursive
    }

val ReminderFontStyle.fontStyle: FontStyle
    get() = if (this == ReminderFontStyle.EDITORIAL_SERIF_ITALIC) FontStyle.Italic else FontStyle.Normal

/** Lumen's curated luminous palette for the reminder phrase (null = Auto). */
val ReminderPalette: List<Long> = listOf(
    0xFFFBBF24, // gold
    0xFF10B981, // emerald
    0xFF00D2FF, // cyan
    0xFF3B82F6, // sapphire
    0xFF8B5CF6, // violet
    0xFFFF7A59, // coral
    0xFFF43F5E, // rose
)

/** The chosen color, deepened on light backgrounds so it keeps contrast; Auto = onBackground. */
@Composable
fun reminderTextColor(argb: Long?): Color {
    val bg = MaterialTheme.colorScheme.background
    val auto = MaterialTheme.colorScheme.onBackground
    if (argb == null) return auto
    val c = Color(argb)
    return if (bg.luminance() > 0.5f) lerp(c, Color.Black, 0.28f) else c
}

/**
 * Single-line reminder text that stays static when it fits and otherwise rolls continuously as a
 * calm marquee, with soft faded edges so the text dissolves instead of hard-clipping.
 */
@androidx.compose.runtime.Composable
fun RollingReminderText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    edgeFade: androidx.compose.ui.unit.Dp = 12.dp,
) {
    var viewportWidth by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var textWidth by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val overflowing = viewportWidth > 0 && textWidth > viewportWidth
    androidx.compose.material3.Text(
        text,
        style = style,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { textWidth = it.size.width },
        modifier = modifier
            // Size of the marquee viewport (clamped to the available width).
            .onSizeChanged { viewportWidth = it.width }
            .then(if (overflowing) androidx.compose.ui.Modifier.horizontalEdgeFade(edgeFade) else androidx.compose.ui.Modifier)
            // basicMarquee only animates when the content is wider than the viewport.
            .basicMarquee(
                iterations = Int.MAX_VALUE,
                animationMode = MarqueeAnimationMode.Immediately,
                initialDelayMillis = 800,
                repeatDelayMillis = 0,
                spacing = MarqueeSpacing(36.dp),
                velocity = 32.dp,
            ),
    )
}

/** Fades content to transparent over [width] at the left and right edges (DstIn mask). */
fun androidx.compose.ui.Modifier.horizontalEdgeFade(width: androidx.compose.ui.unit.Dp): androidx.compose.ui.Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            // The marquee re-records this layer every frame; the mask only changes with size.
            val f = (width.toPx() / size.width).coerceIn(0f, 0.5f)
            val mask = Brush.horizontalGradient(
                0f to Color.Transparent, f to Color.Black, (1f - f) to Color.Black, 1f to Color.Transparent,
            )
            onDrawWithContent {
                drawContent()
                drawRect(mask, blendMode = BlendMode.DstIn)
            }
        }
