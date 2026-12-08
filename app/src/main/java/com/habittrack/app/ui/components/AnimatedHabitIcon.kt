package com.habittrack.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Every habit icon has a calm, intentional idle motion: one short eased gesture, then a resting
 * hold (SF Symbols-style), so a list of cards never feels busy. Canvas rigs animate only their
 * real moving parts; glyph rigs keep the Material icon and add a restrained transform/overlay.
 */
private enum class Rig(val periodMs: Int) {
    // Canvas-drawn rigs
    CHECK(3600), BIKE(3200), UTENSILS(3600), MEDITATE(4000), RUN(3200), WATER(3800),
    BOOK(3800), LIFT(3600), SLEEP(4000), SUN(14000), CODE(3600),
    // Glyph rigs
    CAFE(3800), SMOKE_FREE(3800), SPROUT(4000), HEART(3200), TRANSLATE(3600),
    MUSIC(3400), BRUSH(3600), PIGGY(3600), PAW(3600),
}

private fun rigFor(iconName: String): Rig = when (iconName) {
    "DirectionsBike" -> Rig.BIKE
    "Restaurant" -> Rig.UTENSILS
    "SelfImprovement" -> Rig.MEDITATE
    "DirectionsRun" -> Rig.RUN
    "LocalDrink" -> Rig.WATER
    "MenuBook" -> Rig.BOOK
    "FitnessCenter" -> Rig.LIFT
    "Bedtime" -> Rig.SLEEP
    "WbSunny" -> Rig.SUN
    "Code" -> Rig.CODE
    "LocalCafe" -> Rig.CAFE
    "SmokeFree" -> Rig.SMOKE_FREE
    "Spa" -> Rig.SPROUT
    "Favorite" -> Rig.HEART
    "Translate" -> Rig.TRANSLATE
    "MusicNote" -> Rig.MUSIC
    "Brush" -> Rig.BRUSH
    "Savings" -> Rig.PIGGY
    "Pets" -> Rig.PAW
    else -> Rig.CHECK
}

/** Silky ease-out with a long, poised settle. */
private val Standard = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val TAU = (2 * PI).toFloat()
private const val PIF = PI.toFloat()
private fun ease(t: Float) = Standard.transform(t.coerceIn(0f, 1f))

/** 0→1→0 gesture: eased rise over [rise], hold for [hold], eased fall over [fall]; rest otherwise. */
private fun bump(p: Float, start: Float, rise: Float, hold: Float, fall: Float): Float {
    val t = p - start
    return when {
        t < 0f -> 0f
        t < rise -> ease(t / rise)
        t < rise + hold -> 1f
        t < rise + hold + fall -> 1f - ease((t - rise - hold) / fall)
        else -> 0f
    }
}

/** Smooth 0→1→0 over [start, start+len] (no hold), rest otherwise. */
private fun swell(p: Float, start: Float, len: Float): Float {
    val t = (p - start) / len
    return if (t <= 0f || t >= 1f) 0f else 0.5f - 0.5f * cos(t * TAU)
}

/**
 * Animated habit icon. [animate] = false renders a calm static glyph (e.g. unselected picker
 * tiles). [celebrate] changes trigger a damped medium-bouncy spring pulse.
 */
@Composable
fun AnimatedHabitIcon(
    iconName: String,
    tint: Color,
    glow: Color,
    celebrate: Any?,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    /** Softer glow once the habit is done so finished cards feel settled. */
    calm: Boolean = false,
    animate: Boolean = true,
) {
    val rig = remember(iconName) { rigFor(iconName) }
    // Static (unselected picker tiles): the same duotone drawing, frozen at its resting pose.
    val phase: State<Float> = if (animate) rememberInfiniteTransition(label = "habitIcon").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(rig.periodMs, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    ) else remember { androidx.compose.runtime.mutableFloatStateOf(0.97f) }
    val boost = remember { Animatable(0f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(celebrate) {
        if (first[0]) { first[0] = false; return@LaunchedEffect }
        boost.snapTo(0f)
        boost.animateTo(1f, tween(90))
        boost.animateTo(0f, bouncySpring())
    }
    val glowAmp = if (calm) 0.55f else 1f
    val host = modifier.size(size).graphicsLayer {
        val s = 1f + 0.18f * boost.value
        scaleX = s; scaleY = s
        // Offscreen so the specular light only lands on the icon's own pixels.
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
    }.drawWithCache {
        val w = this.size.width
        // Built once per size: the icon redraws every frame while it animates.
        val specular = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), Offset(w * 0.22f, w * 0.18f), w * 0.55f,
        )
        onDrawWithContent {
            drawContent()
            // Top-left specular highlight (~55% white), clipped to the glyph via SrcAtop.
            drawRect(specular, blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
            // Celebration: a diagonal glass sheen sweeps across with the spring burst.
            val b = boost.value
            if (b > 0.01f) {
                val x = -w + 3f * w * (1f - b)
                drawRect(
                    Brush.linearGradient(
                        0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.7f * b), 1f to Color.Transparent,
                        start = Offset(x, 0f), end = Offset(x + w * 0.7f, w),
                    ),
                    blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop,
                )
            }
        }
    }

    when (rig) {
        Rig.CAFE, Rig.SMOKE_FREE, Rig.SPROUT, Rig.HEART, Rig.TRANSLATE,
        Rig.MUSIC, Rig.BRUSH, Rig.PIGGY, Rig.PAW -> GlyphRig(rig, iconName, tint, glow, glowAmp, phase, host, size)
        else -> Canvas(host) {
            val g = Painter(this, this.size.minDimension / 24f, tint, glow, glowAmp)
            val p = phase.value
            when (rig) {
                Rig.CHECK -> g.check(p)
                Rig.BIKE -> g.bike(p)
                Rig.UTENSILS -> g.utensils(p)
                Rig.MEDITATE -> g.meditate(p)
                Rig.RUN -> g.run(p)
                Rig.WATER -> g.water(p)
                Rig.BOOK -> g.book(p)
                Rig.LIFT -> g.lift(p)
                Rig.SLEEP -> g.sleep(p)
                Rig.SUN -> g.sun(p)
                Rig.CODE -> g.code(p)
                else -> Unit
            }
        }
    }
}

/** Material glyph + restrained transform/overlay; all motion read in layer/draw phase. */
@Composable
private fun GlyphRig(
    rig: Rig, iconName: String, tint: Color, glow: Color, glowAmp: Float,
    phase: State<Float>, host: Modifier, size: Dp,
) {
    val icon = iconFor(iconName)
    Box(
        host.drawBehind {
            // Shared faint halo that swells with the gesture.
            val p = phase.value
            val k = when (rig) {
                Rig.HEART -> heartScale(p) - 1f
                Rig.PAW -> bump(p, 0.05f, 0.2f, 0.12f, 0.25f) * 0.5f
                else -> 0f
            }
            if (k > 0.001f) {
                val r = this.size.minDimension * 0.6f
                drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.9f * k * glowAmp), Color.Transparent), center, r), r, center)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        // Back layer: a soft, enlarged translucent copy of the glyph gives it glass volume.
        Icon(icon, null, tint = tint.copy(alpha = tint.alpha * 0.34f), modifier = Modifier
            .size(size * 0.85f)
            .graphicsLayer {
                val k = 1.14f; scaleX = k; scaleY = k
                translationX = 0.6f * density; translationY = 0.9f * density
            })
        when (rig) {
            Rig.TRANSLATE -> {
                // Focus alternates between 文 (left) and A (right).
                for (left in listOf(true, false)) {
                    Icon(icon, null, tint = tint, modifier = Modifier
                        .size(size * 0.82f)
                        .graphicsLayer {
                            val p = phase.value
                            val toRight = bump(p, 0.05f, 0.18f, 0.3f, 0.18f)
                            alpha = if (left) 1f - 0.55f * toRight else 0.45f + 0.55f * toRight
                        }
                        .drawWithContent {
                            val w = this.size.width
                            clipRect(left = if (left) 0f else w * 0.5f, right = if (left) w * 0.5f else w) {
                                this@drawWithContent.drawContent()
                            }
                        })
                }
            }
            Rig.CAFE, Rig.SMOKE_FREE, Rig.PIGGY -> {
                val shrink = if (rig == Rig.PIGGY) 0.74f else 0.72f
                Icon(icon, null, tint = tint, modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleX = shrink; scaleY = shrink
                        if (rig == Rig.PIGGY) {
                            // Soft micro-bounce as the coin lands.
                            val land = swell(phase.value, 0.42f, 0.16f)
                            scaleY = shrink * (1f - 0.04f * land)
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        val u = this.size.minDimension / 24f
                        val p = phase.value
                        when (rig) {
                            Rig.CAFE -> for (i in 0 until 2) {
                                val t = ((p - i * 0.22f) / 0.7f)
                                if (t in 0f..1f) {
                                    val a = sin(t * PIF) * 0.85f
                                    val x0 = (9f + i * 4f) * u
                                    val y0 = (8.5f - 6f * ease(t)) * u
                                    val wisp = Path().apply {
                                        moveTo(x0, y0 + 3.2f * u)
                                        cubicTo(x0 - 1.2f * u, y0 + 2.1f * u, x0 + 1.2f * u, y0 + 1.1f * u, x0, y0)
                                    }
                                    drawPath(wisp, tint.copy(alpha = a), style = Stroke(1.5f * u, cap = StrokeCap.Round))
                                }
                            }
                            Rig.SMOKE_FREE -> {
                                val t = (p / 0.75f)
                                if (t in 0f..1f) {
                                    val a = sin(t * PIF) * 0.75f
                                    val x = 20.5f * u + 0.8f * u * sin(t * TAU)
                                    val y = (13f - 7f * ease(t)) * u
                                    drawCircle(tint.copy(alpha = a), (0.9f + 0.6f * t) * u, Offset(x, y))
                                }
                            }
                            else -> { // PIGGY: coin drops into the slot
                                val t = p / 0.45f
                                if (t in 0f..1f) {
                                    val y = (0.5f + 7.5f * t * t) * u
                                    val a = if (t < 0.85f) 1f else (1f - (t - 0.85f) / 0.15f)
                                    drawCircle(tint.copy(alpha = a), 1.4f * u, Offset(12.5f * u, y))
                                }
                            }
                        }
                    })
            }
            else -> Icon(icon, null, tint = tint, modifier = Modifier
                .size(size * 0.85f)
                .graphicsLayer {
                    val p = phase.value
                    when (rig) {
                        Rig.SPROUT -> { // rooted sway ±3°
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            rotationZ = 3f * sin(p * TAU)
                        }
                        Rig.HEART -> { val s = heartScale(p); scaleX = s; scaleY = s }
                        Rig.MUSIC -> {
                            val b = bump(p, 0.05f, 0.2f, 0.1f, 0.3f)
                            translationY = -1.5f * density * b
                            rotationZ = 4f * b * (if (p < 0.5f) 1f else -1f)
                        }
                        Rig.BRUSH -> { // deliberate arc from the handle tip
                            transformOrigin = TransformOrigin(0.15f, 0.85f)
                            rotationZ = 6f * sin(p * TAU) * (0.6f + 0.4f * ease(swell(p, 0f, 1f)))
                        }
                        Rig.PAW -> { val s = 1f + 0.06f * bump(p, 0.05f, 0.2f, 0.12f, 0.25f); scaleX = s; scaleY = s }
                        else -> Unit
                    }
                })
        }
    }
}

/** lub-dub: 1.0 → 1.12 → 1.02 → 1.08 → 1.0, then rest. */
private fun heartScale(p: Float): Float = when {
    p < 0.08f -> 1f + 0.12f * ease(p / 0.08f)
    p < 0.16f -> 1.12f - 0.10f * ease((p - 0.08f) / 0.08f)
    p < 0.24f -> 1.02f + 0.06f * ease((p - 0.16f) / 0.08f)
    p < 0.38f -> 1.08f - 0.08f * ease((p - 0.24f) / 0.14f)
    else -> 1f
}

/** Canvas rigs on a 24-unit grid ([u] px per unit), uniform ~1.9-unit round strokes. */
private class Painter(
    val ds: DrawScope, val u: Float, val c: Color, val glow: Color, val glowAmp: Float,
) {
    private val sw = 1.9f
    fun o(x: Float, y: Float) = Offset(x * u, y * u)
    private fun col(a: Float) = c.copy(alpha = c.alpha * a.coerceIn(0f, 1f))
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = sw, a: Float = 1f) =
        ds.drawLine(col(a), o(x1, y1), o(x2, y2), w * u, StrokeCap.Round)
    fun line(a1: Offset, a2: Offset, w: Float = sw, a: Float = 1f) =
        ds.drawLine(col(a), a1 * u, a2 * u, w * u, StrokeCap.Round)
    fun stroke(path: Path, w: Float = sw, a: Float = 1f) =
        ds.drawPath(path, col(a), style = Stroke(w * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    fun fill(path: Path, a: Float = 1f) = ds.drawPath(path, col(a))
    fun dot(x: Float, y: Float, r: Float, a: Float = 1f) = ds.drawCircle(col(a), r * u, o(x, y))
    fun path(block: Path.() -> Unit) = Path().apply(block)
    fun Path.m(x: Float, y: Float) = moveTo(x * u, y * u)
    fun Path.l(x: Float, y: Float) = lineTo(x * u, y * u)
    fun Path.q(x1: Float, y1: Float, x2: Float, y2: Float) = quadraticTo(x1 * u, y1 * u, x2 * u, y2 * u)
    fun halo(cx: Float, cy: Float, r: Float, a: Float) {
        if (a <= 0.003f) return
        ds.drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = a * glowAmp), Color.Transparent), o(cx, cy), r * u), r * u, o(cx, cy))
    }

    fun joint(root: Offset, end: Offset, l1: Float, l2: Float, bendSign: Float): Offset {
        val dx = end.x - root.x; val dy = end.y - root.y
        val d = hypot(dx, dy).coerceIn(0.01f, l1 + l2 - 0.01f)
        val alpha = acos(((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d)).coerceIn(-1f, 1f))
        val ang = atan2(dy, dx) + bendSign * alpha
        return Offset(root.x + l1 * cos(ang), root.y + l1 * sin(ang))
    }
    fun polar(from: Offset, len: Float, deg: Float): Offset {
        val r = deg * PIF / 180f
        return Offset(from.x + len * cos(r), from.y + len * sin(r))
    }

    // Check: ring still; tick draws in, shimmers, rests, then a soft halo breath.
    fun check(p: Float) {
        halo(12f, 12f, 11f, 0.22f * swell(p, 0.35f, 0.4f))
        // Back layer: glass orb that softly breathes.
        dot(12f, 12f, 8.6f + 0.4f * swell(p, 0.3f, 0.5f), 0.32f)
        ds.drawCircle(c, 9f * u, o(12f, 12f), style = Stroke(sw * u))
        val tick = path { m(7.8f, 12.3f); l(10.7f, 15.2f); l(16.4f, 9.2f) }
        val pm = PathMeasure().apply { setPath(tick, false) }
        val drawn = if (p < 0.85f) ease(p / 0.28f) else 1f - ease((p - 0.85f) / 0.15f) * 0.0f
        val seg = Path(); pm.getSegment(0f, pm.length * drawn, seg, true)
        stroke(seg, w = 2.1f)
        // Shimmer: a short bright highlight gliding along the finished tick.
        val sh = (p - 0.3f) / 0.25f
        if (sh in 0f..1f) {
            val hs = Path(); val at = pm.length * ease(sh)
            pm.getSegment((at - 2.2f * u).coerceAtLeast(0f), at, hs, true)
            ds.drawPath(hs, Color.White.copy(alpha = 0.55f * sin(sh * PIF)), style = Stroke(2.1f * u, cap = StrokeCap.Round))
        }
    }

    // Bike: frame and rider fixed; spokes and crank turn in one smooth circle per cycle.
    fun bike(p: Float) {
        val rear = Offset(5.6f, 17f); val front = Offset(18.4f, 17f)
        val bb = Offset(11.2f, 17f); val seat = Offset(9.4f, 11.2f); val head = Offset(16.2f, 10.6f)
        val wr = 4.1f
        for (w in listOf(rear, front)) {
            dot(w.x, w.y, wr, 0.3f) // frosted tyre volume
            ds.drawCircle(c, wr * u, w * u, style = Stroke(1.6f * u))
            ds.rotate(p * 360f, w * u) {
                for (k in 0 until 3) {
                    val a = k * 60f
                    line(polar(w, wr - 0.6f, a), polar(w, wr - 0.6f, a + 180f), w = 0.7f, a = 0.6f)
                }
            }
            dot(w.x, w.y, 0.6f)
            // Hub glint orbiting with the spokes.
            val ga = p * TAU
            dot(w.x + 1.2f * cos(ga), w.y + 1.2f * sin(ga), 0.35f, 0.9f)
        }
        val crank = p * TAU
        val pedalA = Offset(bb.x + 2f * cos(crank), bb.y + 2f * sin(crank))
        val pedalB = Offset(bb.x - 2f * cos(crank), bb.y - 2f * sin(crank))
        val hip = Offset(9.6f, 10.4f)
        leg(hip, pedalB, 0.45f)
        line(rear, bb, 1.6f); line(bb, seat, 1.6f); line(seat, rear, 1.4f)
        line(seat, head, 1.6f); line(head, front, 1.6f)
        line(head.x, head.y, head.x - 0.4f, head.y - 1.6f, 1.6f)
        line(head.x - 0.4f, head.y - 1.6f, head.x + 1.3f, head.y - 1.8f, 1.6f)
        line(pedalA, pedalB, 0.9f, 0.55f)
        val shoulder = Offset(13.3f, 6.4f)
        line(hip, shoulder, 2f)
        line(shoulder, Offset(head.x + 0.9f, head.y - 1.8f), 1.5f)
        dot(14.9f, 3.9f, 1.6f)
        leg(hip, pedalA, 1f)
    }
    private fun leg(hip: Offset, pedal: Offset, a: Float) {
        val knee = joint(hip, pedal, 4.3f, 4.4f, -1f)
        line(hip, knee, 1.7f, a); line(knee, pedal, 1.6f, a)
    }

    // Fork lifts gracefully (−1.5) and holds; knife makes a tiny opposing pivot.
    fun utensils(p: Float) {
        val lift = bump(p, 0.05f, 0.22f, 0.18f, 0.25f)
        ds.translate(0f, -1.5f * u * lift) {
            ds.rotate(-3f * lift, o(8f, 20.5f)) {
                line(6f, 3.4f, 6f, 8f, 1.5f); line(8f, 3.4f, 8f, 8f, 1.5f); line(10f, 3.4f, 10f, 8f, 1.5f)
                fill(path { m(5.4f, 3f); l(10.6f, 3f); l(10.6f, 8f); q(10f, 11.4f, 8f, 11.4f); q(6f, 11.4f, 5.4f, 8f); close() }, 0.34f)
                stroke(path { m(6f, 8f); q(6f, 11f, 8f, 11f); q(10f, 11f, 10f, 8f) }, 1.6f)
                line(8f, 11f, 8f, 20.5f, 2f)
            }
        }
        ds.rotate(2f * lift, o(16.2f, 20f)) {
            fill(path { m(16f, 3.2f); q(19.4f, 5f, 19f, 11.6f); l(16f, 12.4f); close() }, 0.4f)
            stroke(path { m(16f, 3.2f); q(19.4f, 5f, 19f, 11.6f); l(16f, 12.4f) }, 1.4f)
            // Metallic glint gliding down the blade.
            val gl = swell(p, 0.3f, 0.3f)
            if (gl > 0.01f) dot(17.6f, 5f + 5f * ((p - 0.3f) / 0.3f).coerceIn(0f, 1f), 0.6f, gl)
            line(16.2f, 12.4f, 16.2f, 20.5f, 2f)
        }
    }

    // Meditation: still figure; 4 s breath with an aura ring expanding/fading behind the chest.
    fun meditate(p: Float) {
        val b = 0.5f - 0.5f * cos(p * TAU)
        ds.drawCircle(glow.copy(alpha = (0.28f * (1f - p)) * glowAmp), (5f + 6f * ease(p)) * u, o(12f, 11.5f), style = Stroke(0.8f * u))
        halo(12f, 12f, 7f + 1.5f * b, 0.12f + 0.12f * b)
        fill(path { m(3.4f, 19.6f); q(12f, 14.8f, 20.6f, 19.6f); q(12f, 22f, 3.4f, 19.6f); close() })
        val sy = 10.2f - 0.3f * b
        val sw2 = 3.1f + 0.25f * b
        fill(path { m(9.8f, 16.6f); l(12f - sw2, sy); q(12f, sy - 0.9f, 12f + sw2, sy); l(14.2f, 16.6f); close() })
        for (side in listOf(-1f, 1f)) {
            val sh = Offset(12f + side * (sw2 - 0.3f), sy + 0.4f)
            val hand = Offset(12f + side * 6.3f, 17.6f)
            val elbow = joint(sh, hand, 3.9f, 3.4f, -side)
            line(sh, elbow, 1.6f); line(elbow, hand, 1.6f)
        }
        dot(12f, 6.4f - 0.35f * b, 2.1f)
    }

    // Run: steady torso; low-amplitude alternating stride, one smooth cadence per cycle.
    fun run(p: Float) {
        val s = sin(p * TAU)
        val hip = Offset(10.8f, 13.2f); val shoulder = Offset(12.6f, 7.6f)
        // Faint trailing motion arc behind the heel, strongest at full stride.
        val arcA = 0.35f * kotlin.math.abs(s)
        stroke(path { m(3.4f, 20.6f); q(4.6f, 17.4f, 7.2f, 16.4f) }, 1.1f, arcA)
        halo(12f, 10f, 8f, 0.14f)
        limbs(hip, shoulder, -s, 0.45f)
        line(hip, shoulder, 2.3f)
        dot(14f, 4.3f, 1.9f)
        limbs(hip, shoulder, s, 1f)
    }
    private fun limbs(hip: Offset, shoulder: Offset, s: Float, a: Float) {
        val thighDeg = 92f - 24f * s
        val knee = polar(hip, 4.4f, thighDeg)
        val foot = polar(knee, 4.3f, thighDeg + 14f + 36f * (0.5f - 0.5f * s))
        line(hip, knee, 1.9f, a); line(knee, foot, 1.8f, a)
        val upperDeg = 98f + 26f * s
        val elbow = polar(shoulder, 3.1f, upperDeg)
        line(shoulder, elbow, 1.7f, a); line(elbow, polar(elbow, 2.6f, upperDeg - 85f), 1.6f, a)
    }

    // Water: glass perfectly still; only a slow silky sine ripples across the surface.
    fun water(p: Float) {
        val inner = path { m(6.6f, 4.6f); l(8f, 19.8f); l(16f, 19.8f); l(17.4f, 4.6f); close() }
        fill(inner, 0.16f) // frosted glass body
        ds.clipPath(inner) {
            val shift = p * TAU
            val surface = Path(); surface.m(4f, 24f)
            var x = 4f
            while (x <= 20.01f) { surface.l(x, 10.2f + 0.55f * sin(x * 0.55f + shift)); x += 0.4f }
            surface.l(20f, 24f); surface.close()
            fill(surface, 0.82f)
            val back = Path(); back.m(4f, 24f); x = 4f
            while (x <= 20.01f) { back.l(x, 9.7f + 0.45f * sin(x * 0.42f - shift + 1.2f)); x += 0.4f }
            back.l(20f, 24f); back.close()
            fill(back, 0.34f)
            // Tiny rising micro-bubble.
            val bt = (p * 1.6f) % 1f
            dot(10.4f + 0.5f * sin(bt * TAU), 19f - 7.5f * bt, 0.45f, 0.9f * sin(bt * PIF))
        }
        stroke(path {
            m(5.8f, 3.6f); l(7.4f, 20.6f); q(7.5f, 21.2f, 8.2f, 21.2f)
            l(15.8f, 21.2f); q(16.5f, 21.2f, 16.6f, 20.6f); l(18.2f, 3.6f)
        }, 1.75f)
    }

    // Book: cover still; one inner page glides right → left with soft easing, then rests.
    fun book(p: Float) {
        val left = path { m(12f, 6.4f); q(7.5f, 4.6f, 3f, 5.6f); l(3f, 18.6f); q(7.5f, 17.4f, 12f, 19.4f) }
        val right = path { m(12f, 6.4f); q(16.5f, 4.6f, 21f, 5.6f); l(21f, 18.6f); q(16.5f, 17.4f, 12f, 19.4f) }
        fill(left, 0.34f); fill(right, 0.34f)
        stroke(left, 1.75f); stroke(right, 1.75f)
        line(12f, 6.4f, 12f, 19.4f, 1.4f)
        val t = (p - 0.08f) / 0.42f
        if (t in 0f..1f) {
            val e = ease(t)
            val ex = 12f + 8.6f * cos(e * PIF)
            val lift = 1.6f * sin(e * PIF)
            val mid = (12f + ex) / 2f
            val page = path {
                m(12f, 6.4f); q(mid, 4.8f - lift, ex, 5.8f - lift * 0.5f)
                l(ex, 18.4f - lift * 0.5f); q(mid, 17.6f - lift, 12f, 19.4f); close()
            }
            fill(page, 0.42f); stroke(page, 1.3f)
        }
    }

    // Dumbbell: clean vertical lift (−1.5), brief top hold, smooth descent. No tilt.
    fun lift(p: Float) {
        val h = bump(p, 0.08f, 0.22f, 0.14f, 0.26f)
        val y = 12f - 1.5f * h
        // Back layer: weighted glass plates.
        for (side in listOf(-1f, 1f)) {
            line(12f + side * 6.5f, y - 4.4f, 12f + side * 6.5f, y + 4.4f, 4.6f, 0.34f)
        }
        line(5.5f, y, 18.5f, y, 2f)
        for (side in listOf(-1f, 1f)) {
            line(12f + side * 7.6f, y - 2.8f, 12f + side * 7.6f, y + 2.8f, 2.4f)
            line(12f + side * 5.4f, y - 4.2f, 12f + side * 5.4f, y + 4.2f, 2.6f)
        }
        line(8f, 20.6f, 16f, 20.6f, 1.4f, 0.3f + 0.2f * (1f - h))
    }

    // Moon: still crescent; two micro-stars twinkle in and out at different moments.
    fun sleep(p: Float) {
        val moon = Path().apply {
            op(
                Path().apply { addOval(Rect(o(11f, 13.5f), 7.4f * u)) },
                Path().apply { addOval(Rect(o(14.8f, 10f), 6.4f * u)) },
                PathOperation.Difference,
            )
        }
        halo(10f, 13f, 8f, 0.16f)
        fill(moon, 0.38f)
        stroke(moon, 1.5f)
        // Two 4-point diamond stars twinkling out of step.
        for ((x, y, start) in listOf(Triple(18.6f, 5f, 0.1f), Triple(20.6f, 11f, 0.5f))) {
            val tw = swell(p, start, 0.32f)
            if (tw > 0.01f) {
                val r = 0.5f + 1.1f * tw; val k = r * 0.28f
                fill(path { m(x, y - r); l(x + k, y - k); l(x + r, y); l(x + k, y + k); l(x, y + r); l(x - k, y + k); l(x - r, y); l(x - k, y - k); close() }, tw)
            }
        }
    }

    // Sun: disc still; rays turn slowly (one turn per 12 s) with a faint warmth pulse.
    fun sun(p: Float) {
        halo(12f, 12f, 9f, 0.10f + 0.10f * (0.5f - 0.5f * cos(p * TAU * 3f)))
        val pulse = 0.5f - 0.5f * cos(p * TAU * 4f)
        dot(12f, 12f, 5.4f + 0.3f * pulse, 0.34f) // luminous glass corona
        dot(12f, 12f, 4.2f)
        ds.rotate(p * 360f, o(12f, 12f)) {
            for (k in 0 until 8) {
                val a = k * 45f
                line(polar(Offset(12f, 12f), 7f, a), polar(Offset(12f, 12f), 9.4f, a), 1.9f)
            }
        }
    }

    // Code: brackets ease outward (±1) and settle; a soft cursor blinks between them.
    fun code(p: Float) {
        val d = bump(p, 0.06f, 0.18f, 0.1f, 0.24f)
        stroke(path { m(9f - d, 6.8f); l(4f - d, 12f); l(9f - d, 17.2f) })
        stroke(path { m(15f + d, 6.8f); l(20f + d, 12f); l(15f + d, 17.2f) })
        // Back layer: soft glass tiles behind each bracket.
        fill(path { m(9.6f - d, 5.6f); l(3f - d, 12f); l(9.6f - d, 18.4f); close() }, 0.3f)
        fill(path { m(14.4f + d, 5.6f); l(21f + d, 12f); l(14.4f + d, 18.4f); close() }, 0.3f)
        // Luminous centre slash pulsing smoothly.
        line(13f, 9.4f, 11f, 14.6f, 1.6f, 0.35f + 0.6f * (0.5f - 0.5f * cos(p * TAU * 2f)))
    }
}
