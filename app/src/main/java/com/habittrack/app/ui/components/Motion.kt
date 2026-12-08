package com.habittrack.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Bouncy spring shared by every tactile animation (medium bounce, medium stiffness). */
fun <T> bouncySpring() = spring<T>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium,
)

/**
 * Elastic press feedback: shrinks to [pressedScale] while [interactionSource] is pressed and
 * springs back with a small overshoot ("pop") on release. Only the layer is touched, so it never
 * triggers recomposition of the content.
 */
fun Modifier.pressBounce(interactionSource: MutableInteractionSource, pressedScale: Float = 0.88f): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, bouncySpring(), label = "pressBounce")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Elastic pop + soft glow pulse whenever [state] changes (e.g. a day toggled done). The first
 * composition does not animate.
 */
fun Modifier.popOnChange(state: Any?, glow: Color = Color.Unspecified): Modifier = composed {
    val anim = remember { Animatable(0f) }
    val firstRun = remember { booleanArrayOf(true) }
    LaunchedEffect(state) {
        if (firstRun[0]) {
            firstRun[0] = false
            return@LaunchedEffect
        }
        anim.snapTo(0f)
        anim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh))
        anim.animateTo(0f, bouncySpring())
    }
    this
        .drawBehind {
            val v = anim.value
            if (v > 0.01f && glow != Color.Unspecified) {
                val r = size.minDimension * (0.55f + 0.45f * v)
                drawCircle(
                    Brush.radialGradient(
                        0f to glow.copy(alpha = 0.45f * v),
                        1f to Color.Transparent,
                        center = Offset(size.width / 2, size.height / 2),
                        radius = r * 1.4f,
                    ),
                    radius = r * 1.4f,
                )
            }
        }
        .graphicsLayer {
            val s = 1f + 0.18f * anim.value
            scaleX = s
            scaleY = s
        }
}

/**
 * Icon button with tactile spring motion:
 * - press: scales down, then pops back with overshoot on release;
 * - [spinOnTap]: adds this many degrees of rotation per tap (theme spin, + turn, gear turn);
 * - [pressTilt]: tilts while pressed (edit pencil, trash wiggle);
 * - [pressNudge]: slides horizontally while pressed (back / month arrows).
 */
@Composable
fun SpringIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
    iconSize: Dp = 22.dp,
    spinOnTap: Float = 0f,
    pressTilt: Float = 0f,
    pressNudge: Dp = 0.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var turns by remember { mutableFloatStateOf(0f) }
    val scale by animateFloatAsState(if (pressed) 0.80f else 1f, bouncySpring(), label = "iconScale")
    val spin by animateFloatAsState(
        turns,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "iconSpin",
    )
    val tilt by animateFloatAsState(if (pressed) pressTilt else 0f, bouncySpring(), label = "iconTilt")
    val nudge by animateDpAsState(if (pressed) pressNudge else 0.dp, bouncySpring(), label = "iconNudge")
    IconButton(
        onClick = {
            turns += spinOnTap
            onClick()
        },
        enabled = enabled,
        interactionSource = interaction,
        modifier = modifier,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = spin + tilt
                    translationX = nudge.toPx()
                },
        )
    }
}
