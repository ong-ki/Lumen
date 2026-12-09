package com.habittrack.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassShapes {
    val Card = RoundedCornerShape(22.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Panel = RoundedCornerShape(22.dp)
    val Pill = RoundedCornerShape(14.dp)
    val Capsule = RoundedCornerShape(percent = 50)
}

/** Flat matte app background (the name is kept so existing screens don't change). */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), content = content)
}

/**
 * Calm, matte, high-clarity card & container surface matching SettingsScreen's minimalist vibe:
 * - Dark mode: `#181D23` card / `#1C2229` elevated dialog surface + crisp `0.8.dp` `#252C35` hairline.
 * - Light mode: `#FFFFFF` crisp matte white surface + subtle `0.8.dp` `#E2E8F0` hairline.
 * No glossy top-lit sheens, inner specular lines, or harsh glare.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape = GlassShapes.Card,
    elevated: Boolean = false,
    tint: Color = Color.Unspecified,
    rimWidth: Dp = 0.8.dp,
    @Suppress("UNUSED_PARAMETER") dense: Boolean = false,
    shadow: Boolean = true,
): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalGlassDark.current
    val base = if (dark) (if (elevated) scheme.surfaceVariant else scheme.surface) else scheme.surface
    val fillColor = if (tint.isSpecified) lerp(base, tint, if (dark) 0.14f else 0.08f) else base
    val borderColor = if (tint.isSpecified) {
        tint.copy(alpha = if (dark) 0.34f else 0.28f)
    } else {
        scheme.outlineVariant
    }
    val elevation = when {
        !shadow -> 0.dp
        elevated -> if (dark) 6.dp else 4.dp
        else -> 0.dp
    }
    this
        .then(
            if (elevation > 0.dp) Modifier.shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.36f else 0.09f),
                spotColor = Color.Black.copy(alpha = if (dark) 0.36f else 0.11f),
            ) else Modifier
        )
        .clip(shape)
        .background(fillColor)
        .border(rimWidth, borderColor, shape)
}

/** Original name kept for every existing call site; renders the calm matte surface. */
fun Modifier.liquidGlass(
    shape: Shape = GlassShapes.Card,
    elevated: Boolean = false,
    tint: Color = Color.Unspecified,
    borderWidth: Dp = 0.8.dp,
    fillAlpha: Float? = null,
): Modifier = liquidGlassSurface(
    shape = shape,
    elevated = elevated,
    tint = tint,
    rimWidth = if (borderWidth > 0.dp) borderWidth.coerceAtMost(1.dp) else 0.8.dp,
    dense = (fillAlpha ?: 0f) >= 0.9f,
    shadow = elevated,
)

/** Clean non-glossy edge finish for solid accent pills and swatches. */
fun Modifier.glassRim(shape: Shape = GlassShapes.Capsule): Modifier =
    this.clip(shape)

/** Padded matte panel for grouped content. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = GlassShapes.Panel,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.liquidGlass(shape).padding(contentPadding), content = content)
}
