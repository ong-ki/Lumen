package com.habittrack.app.ui.components

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** One celebration request; a new [id] restarts the animation. */
data class CelebrationTrigger(val id: Long, val color: Color)

private const val DURATION_MS = 1350
private const val DRAG = 2.2f

/** Luminous Liquid Glass palette mixed with the habit's own accent. */
private val Vibrant = listOf(
    Color(0xFF22D3EE), // cyan
    Color(0xFF38BDF8), // sky blue
    Color(0xFF8B5CF6), // violet
    Color(0xFFA855F7), // purple
    Color(0xFF10B981), // emerald
    Color(0xFF6EE7B7), // mint
    Color(0xFFFB7185), // coral
    Color(0xFFF472B6), // rose pink
    Color(0xFFFBBF24), // amber / gold
    Color(0xFFC4B5FD), // lavender
    Color(0xFFBAE6FD), // ice
)

private enum class Kind { CONFETTI, RIBBON, DOT, SPARKLE, GLOW }

private class Particle(
    val origin: Offset,      // fraction of the screen
    val angle: Float,        // radians
    val speed: Float,        // × min screen dimension per second
    val color: Color,
    val kind: Kind,
    val size: Float,         // × min screen dimension
    val spin: Float,         // degrees per second
    val rotation0: Float,
    val delay: Float,        // 0..0.15 of the timeline
    val sway: Float,         // horizontal flutter amplitude (× min dimension)
    val swayFreq: Float,
)

/**
 * Full-screen, touch-transparent celebration: multi-colour light blooms and an edge glow,
 * a diagonal glass shimmer, and confetti, ribbons, dots, sparkles and soft glow orbs
 * from a centre burst plus two bottom cannons. About a third of the particles use the
 * completed habit's colour; the rest draw from a luminous multi-colour palette.
 *
 * Draw-only (no pointer input), so taps, scrolls and Snackbars pass straight through.
 * Skipped when system animations are off; lighter in battery-saver mode.
 */
@Composable
fun CelebrationOverlay(trigger: CelebrationTrigger?, modifier: Modifier = Modifier) {
    if (trigger == null) return
    val context = LocalContext.current
    val reducedMotion = remember { animationsDisabled(context) }
    if (reducedMotion) return

    val lowPower = remember { isPowerSave(context) }
    val progress = remember(trigger.id) { Animatable(0f) }
    val particles = remember(trigger.id) {
        makeParticles(trigger.color, count = if (lowPower) 36 else 96, seed = trigger.id)
    }
    LaunchedEffect(trigger.id) {
        progress.animateTo(1f, tween(DURATION_MS, easing = LinearEasing))
    }
    val t = progress.value
    if (t >= 1f) return

    Canvas(modifier.fillMaxSize()) {
        drawLightBlooms(trigger.color, t)
        if (!lowPower) drawShimmer(t)
        // Soft glow orbs first so crisp pieces sit on top of them.
        drawParticles(particles, t, glowPass = true)
        drawParticles(particles, t, glowPass = false)
    }
}

/** Accent-led central bloom with cyan and violet side blooms, plus an edge-glow pulse. */
private fun DrawScope.drawLightBlooms(accent: Color, t: Float) {
    val fade = (1f - t) * (1f - t)
    val maxDim = max(size.width, size.height)
    val grow = 1f - (1f - t) * (1f - t) * (1f - t)
    val blooms = listOf(
        Triple(Offset(0.50f, 0.42f), accent, 1.00f),
        Triple(Offset(0.22f, 0.55f), Color(0xFF22D3EE), 0.60f),
        Triple(Offset(0.80f, 0.32f), Color(0xFF8B5CF6), 0.60f),
    )
    blooms.forEachIndexed { i, (pos, color, strength) ->
        val center = Offset(size.width * pos.x, size.height * pos.y)
        val radius = maxDim * (0.10f + (0.60f - i * 0.12f) * grow)
        drawCircle(
            Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.28f * fade * strength),
                0.25f to color.copy(alpha = 0.38f * fade * strength),
                0.7f to color.copy(alpha = 0.10f * fade * strength),
                1f to Color.Transparent,
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }
    val pulse = sin((t * PI).toFloat())
    drawRect(
        Brush.radialGradient(
            0.55f to Color.Transparent,
            0.85f to accent.copy(alpha = 0.18f * pulse),
            1f to Color(0xFF8B5CF6).copy(alpha = 0.16f * pulse),
            center = Offset(size.width / 2, size.height / 2),
            radius = maxDim * 0.75f,
        )
    )
}

/** A diagonal band of iridescent light sweeping across the screen, like a glass reflection. */
private fun DrawScope.drawShimmer(t: Float) {
    val sweep = (t / 0.75f).coerceIn(0f, 1f)
    if (sweep >= 1f) return
    val a = 0.20f * sin((sweep * PI).toFloat())
    val span = size.width + size.height
    val pos = -0.3f * span + sweep * 1.6f * span
    val band = span * 0.2f
    drawRect(
        Brush.linearGradient(
            0f to Color.Transparent,
            0.35f to Color(0xFF22D3EE).copy(alpha = a * 0.5f),
            0.5f to Color.White.copy(alpha = a),
            0.65f to Color(0xFFF472B6).copy(alpha = a * 0.5f),
            1f to Color.Transparent,
            start = Offset(pos - band, 0f),
            end = Offset(pos + band, band * 0.9f),
        )
    )
}

private fun DrawScope.drawParticles(particles: List<Particle>, t: Float, glowPass: Boolean) {
    val minDim = minOf(size.width, size.height)
    val gravity = minDim * 1.7f
    particles.forEach { p ->
        if ((p.kind == Kind.GLOW) != glowPass) return@forEach
        val local = ((t - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
        if (local <= 0f) return@forEach
        val s = local * DURATION_MS / 1000f
        val travel = (1f - exp(-DRAG * s)) / DRAG // velocity with air drag
        val v = p.speed * minDim
        val fall = if (p.kind == Kind.GLOW) 0.35f else 1f // glow orbs float
        val x = size.width * p.origin.x + cos(p.angle) * v * travel +
            sin(s * p.swayFreq + p.rotation0) * p.sway * minDim * local
        val y = size.height * p.origin.y + sin(p.angle) * v * travel + 0.5f * gravity * fall * s * s
        val alpha = 1f - smoothstep(0.55f, 1f, local)
        val sz = p.size * minDim
        val c = Offset(x, y)
        val rot = p.rotation0 + p.spin * s
        when (p.kind) {
            Kind.CONFETTI -> {
                // Flutter: width oscillates to fake 3D flipping.
                val flip = 0.3f + 0.7f * abs(cos(p.rotation0 + s * 9f))
                rotate(rot, pivot = c) {
                    drawRoundRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(x - sz * 0.5f * flip, y - sz),
                        size = Size(sz * flip, sz * 2f),
                        cornerRadius = CornerRadius(sz * 0.25f),
                    )
                    // Tiny specular glint on one edge.
                    drawRect(
                        Color.White.copy(alpha = 0.45f * alpha * flip),
                        topLeft = Offset(x - sz * 0.5f * flip, y - sz),
                        size = Size(sz * 0.22f * flip, sz * 2f),
                    )
                }
            }
            Kind.RIBBON -> {
                // A short wavy streamer.
                rotate(rot * 0.4f, pivot = c) {
                    val len = sz * 4.5f
                    val wave = sz * 0.9f
                    val phase = s * 14f + p.rotation0
                    val path = Path().apply {
                        moveTo(x - len / 2, y)
                        cubicTo(
                            x - len / 6, y + wave * sin(phase),
                            x + len / 6, y - wave * sin(phase),
                            x + len / 2, y,
                        )
                    }
                    drawPath(
                        path,
                        brush = Brush.linearGradient(
                            listOf(p.color.copy(alpha = alpha), lerp(p.color, Color.White, 0.4f).copy(alpha = alpha)),
                            start = Offset(x - len / 2, y), end = Offset(x + len / 2, y),
                        ),
                        style = Stroke(width = sz * 0.55f, cap = StrokeCap.Round),
                    )
                }
            }
            Kind.DOT -> {
                drawCircle(p.color.copy(alpha = alpha), radius = sz * 0.55f, center = c)
                drawCircle(
                    Color.White.copy(alpha = 0.5f * alpha),
                    radius = sz * 0.2f,
                    center = Offset(x - sz * 0.18f, y - sz * 0.18f),
                )
            }
            Kind.SPARKLE -> {
                // Four-point star with a coloured halo and a white core.
                val twinkle = 0.55f + 0.45f * sin(s * 18f + p.rotation0)
                val a = alpha * twinkle
                drawCircle(p.color.copy(alpha = 0.28f * a), radius = sz * 2.2f, center = c)
                rotate(rot * 0.25f, pivot = c) {
                    val arm = sz * 1.6f
                    val w = sz * 0.28f
                    val star = Path().apply {
                        moveTo(x, y - arm); lineTo(x + w, y - w); lineTo(x + arm, y); lineTo(x + w, y + w)
                        lineTo(x, y + arm); lineTo(x - w, y + w); lineTo(x - arm, y); lineTo(x - w, y - w); close()
                    }
                    drawPath(star, lerp(p.color, Color.White, 0.55f).copy(alpha = a))
                }
                drawCircle(Color.White.copy(alpha = a), radius = sz * 0.35f, center = c)
            }
            Kind.GLOW -> {
                val r = sz * 3.2f
                drawCircle(
                    Brush.radialGradient(
                        listOf(p.color.copy(alpha = 0.45f * alpha), Color.Transparent),
                        center = c,
                        radius = r,
                    ),
                    radius = r,
                    center = c,
                )
            }
        }
    }
}

private fun makeParticles(accent: Color, count: Int, seed: Long): List<Particle> {
    val r = Random(seed)
    val accentShades = listOf(accent, lerp(accent, Color.White, 0.35f), lerp(accent, Color.Black, 0.12f))
    // ~35% habit accent (personalised), ~65% from the vibrant multi-colour palette.
    fun pickColor(): Color =
        if (r.nextFloat() < 0.35f) accentShades[r.nextInt(accentShades.size)] else Vibrant[r.nextInt(Vibrant.size)]
    fun rf(a: Float, b: Float) = a + r.nextFloat() * (b - a)
    val deg = PI.toFloat() / 180f

    return List(count) { i ->
        val group = i % 10
        val (origin, angle, speed) = when {
            group < 4 -> Triple(Offset(0.5f, 0.42f), rf(0f, 2f * PI.toFloat()), rf(0.7f, 1.7f)) // centre burst
            group < 7 -> Triple(Offset(0f, 1f), rf(-80f, -48f) * deg, rf(3.0f, 4.4f))          // bottom-left cannon
            else -> Triple(Offset(1f, 1f), rf(-132f, -100f) * deg, rf(3.0f, 4.4f))             // bottom-right cannon
        }
        val roll = r.nextFloat()
        val kind = when {
            roll < 0.40f -> Kind.CONFETTI
            roll < 0.55f -> Kind.RIBBON
            roll < 0.72f -> Kind.DOT
            roll < 0.90f -> Kind.SPARKLE
            else -> Kind.GLOW
        }
        Particle(
            origin = origin,
            angle = angle,
            speed = if (kind == Kind.GLOW) speed * 0.6f else speed,
            color = pickColor(),
            kind = kind,
            size = when (kind) {
                Kind.CONFETTI -> rf(0.010f, 0.016f)
                Kind.RIBBON -> rf(0.008f, 0.012f)
                Kind.DOT -> rf(0.008f, 0.014f)
                Kind.SPARKLE -> rf(0.006f, 0.010f)
                Kind.GLOW -> rf(0.018f, 0.030f)
            },
            spin = rf(-560f, 560f),
            rotation0 = rf(0f, 360f),
            delay = if (group < 4) 0f else rf(0f, 0.12f),
            sway = rf(0.01f, 0.05f),
            swayFreq = rf(4f, 9f),
        )
    }
}

private fun smoothstep(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun animationsDisabled(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

private fun isPowerSave(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
