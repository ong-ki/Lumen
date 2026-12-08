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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassShapes {
    val Card = RoundedCornerShape(22.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Panel = RoundedCornerShape(22.dp)
    val Pill = RoundedCornerShape(14.dp)
    val Capsule = RoundedCornerShape(percent = 50)
}

/** Flat app background (the name is kept so existing screens don't change). */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), content = content)
}

/**
 * HyperOS-style liquid glass surface.
 *
 * - Fill: translucent frosted glass (dark smoked glass in Dark mode, luminous frosted white in
 *   Light mode) with a top-lit sheen and soft ambient depth toward the bottom.
 * - Rim: a crisp 1–1.25dp specular gradient stroke, brightest along the top-left/top edge and
 *   fading toward the bottom-right, like light caught on curved glass.
 * - Depth: a soft shadow beneath and a thin inner luminance line just inside the top edge.
 *
 * [elevated] is for floating layers (sheets, dialogs, snackbars): denser fill, deeper shadow.
 * [tint] washes the glass with a colour (selected chips, active tiles). Text drawn on top stays
 * sharp because the fill never drops below ~70% opacity over the page.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape = GlassShapes.Card,
    elevated: Boolean = false,
    tint: Color = Color.Unspecified,
    rimWidth: Dp = 1.1.dp,
    /** Near-opaque fill for forms/dialogs that must never show content through. */
    dense: Boolean = false,
    shadow: Boolean = true,
): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalGlassDark.current
    val base = if (dark) (if (elevated) scheme.surfaceVariant else scheme.surface) else Color.White
    val alpha = when {
        dense -> 0.97f
        elevated -> if (dark) 0.92f else 0.90f
        else -> if (dark) 0.82f else 0.74f
    }
    val tinted = if (tint.isSpecified) lerp(base, tint, if (dark) 0.22f else 0.14f) else base
    // Every card, chip and dialog uses this modifier: keep its brushes across recompositions.
    val fill = remember(tinted, alpha, dark) {
        Brush.verticalGradient(
            0f to lerp(tinted, Color.White, if (dark) 0.05f else 0.35f).copy(alpha = alpha),
            0.5f to tinted.copy(alpha = alpha),
            1f to lerp(tinted, Color.Black, if (dark) 0.10f else 0.03f).copy(alpha = alpha),
        )
    }
    val rim = remember(dark) {
        Brush.linearGradient(
            0f to Color.White.copy(alpha = if (dark) 0.42f else 0.95f),
            0.35f to Color.White.copy(alpha = if (dark) 0.14f else 0.55f),
            1f to (if (dark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.07f)),
            start = Offset.Zero,
            end = Offset.Infinite,
        )
    }
    val sheen = Color.White.copy(alpha = if (dark) 0.06f else 0.40f)
    val elevation = when {
        !shadow -> 0.dp
        elevated -> 14.dp
        else -> 5.dp
    }
    this
        .then(
            if (elevation > 0.dp) Modifier.shadow(
                elevation, shape, clip = false,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.55f else 0.18f),
                spotColor = Color.Black.copy(alpha = if (dark) 0.55f else 0.20f),
            ) else Modifier
        )
        .clip(shape)
        .background(fill)
        .drawWithCache {
            // Built once per size; the surface is re-recorded whenever its content animates.
            val sheenBrush = Brush.verticalGradient(0f to sheen, 1f to Color.Transparent, endY = size.height * 0.45f)
            val lineBrush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.5f to Color.White.copy(alpha = if (dark) 0.10f else 0.6f),
                1f to Color.Transparent,
            )
            val inset = 1.5.dp.toPx()
            val lineStart = Offset(size.width * 0.08f, inset)
            val lineEnd = Offset(size.width * 0.92f, inset)
            val lineWidth = 1.dp.toPx()
            onDrawWithContent {
                // Top-lit sheen pooling under the upper edge, then the content on top.
                drawRect(sheenBrush)
                drawContent()
                // Inner luminance line just inside the top edge.
                drawLine(lineBrush, lineStart, lineEnd, strokeWidth = lineWidth)
            }
        }
        .border(rimWidth, rim, shape)
}

/** Original name kept for every existing call site; now renders the liquid glass surface. */
fun Modifier.liquidGlass(
    shape: Shape = GlassShapes.Card,
    elevated: Boolean = false,
    tint: Color = Color.Unspecified,
    borderWidth: Dp = 1.1.dp,
    fillAlpha: Float? = null,
): Modifier = liquidGlassSurface(
    shape = shape,
    elevated = elevated,
    tint = tint,
    rimWidth = if (borderWidth > 0.dp) borderWidth.coerceIn(1.dp, 1.25.dp) else 1.dp,
    dense = (fillAlpha ?: 0f) >= 0.9f,
)

/** Specular rim + sheen for solid accent controls (e.g. the primary button) to read as glass. */
fun Modifier.glassRim(shape: Shape = GlassShapes.Capsule): Modifier = this
    .clip(shape)
    .drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.28f), 1f to Color.Transparent, endY = size.height * 0.55f))
    }
    .border(
        1.1.dp,
        Brush.verticalGradient(0f to Color.White.copy(alpha = 0.75f), 0.5f to Color.White.copy(alpha = 0.15f), 1f to Color.White.copy(alpha = 0.30f)),
        shape,
    )

/** Padded panel for grouped content. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = GlassShapes.Panel,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.liquidGlass(shape).padding(contentPadding), content = content)
}
