package com.habittrack.app.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittrack.app.data.GraphStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Seafoam used for crest rims, curls and the card-edge ripple. */
val SeaFoam = Color(0xFFDDF7FF)

/** Full travel cycle (wave phase 0 → 2π) for the generative line scenes, in milliseconds. */
private const val WAVE_CYCLE_MS = 14_000
/** Rhythmic crest swell cycle, in milliseconds. */
private const val SURGE_CYCLE_MS = 5_500
private const val WAVE_SEGMENTS = 24
private const val MESH_LINES = 28

private const val HELIX_STRANDS = 11
private const val RINGS_PER_FOCUS = 7
private const val RING_SEGMENTS = 36
private const val AURORA_FILAMENTS = 32
private const val PI_F = PI.toFloat()
private const val TWO_PI = (2.0 * PI).toFloat()

/** One habit's color band in the horizon art, with [weight] (0..1) proportional to done days. */
data class WaveBand(
    val color: Color,
    /** Strength relative to the most-completed habit (0..1): drives amplitude and opacity. */
    val weight: Float = 0.5f,
    /** Share of the mesh (fractions sum to 1): how many strands / how much width it covers. */
    val share: Float = 0f,
)

/**
 * One calendar day of habit history used to modulate generative graph amplitude and envelopes.
 * [total] = habits that existed that day, [done] = habits completed. Future days are ignored.
 */
data class DayPoint(
    val date: java.time.LocalDate,
    val done: Int,
    val total: Int,
    val doneColors: List<Color>,
    val future: Boolean,
    /** Completed-day share of each habit in [doneColors] (same order, dominant first). */
    val doneWeights: List<Float> = emptyList(),
) {
    val rate: Float get() = if (total == 0 || future) 0f else done.toFloat() / total
}

/** Fallback luminous palette when no habits are present. */
private val MeshBaseColors = listOf(
    Color(0xFF8B5CF6), // Violet
    Color(0xFFD946EF), // Magenta
    Color(0xFF38BDF8), // Sky-blue
    Color(0xFF06B6D4), // Electric cyan
)

/**
 * Abstract generative fine-line art header for the Today screen, drawn straight on [background].
 *
 * Supports 4 cohesive luminous fine-line styles driven by habit colors, progress history, and
 * [waveSpeed]:
 * 1. [GraphStyle.WAVE_MESH] — layered 3D parallel undulating hairline ribbons (untouched original)
 * 2. [GraphStyle.SILK_HELIX] — counter-flowing braided multi-strand silk ribbons
 * 3. [GraphStyle.CONTOUR_RINGS] — dual-focal topographic harmonic ripple contours
 * 4. [GraphStyle.AURORA_FIELD] — swaying vertical-to-diagonal geomagnetic curtain filaments
 *
 * All [Path], [Brush], and [Stroke] objects are cached in [drawWithCache]; animated phases are
 * read strictly in the draw phase so nothing recomposes at 60–120fps.
 */
@Composable
fun HorizonScene(
    background: Color,
    modifier: Modifier = Modifier,
    seed: Int = 0,
    /** Active habit color bands weighted by done days. */
    bands: List<WaveBand> = emptyList(),
    /** Animation speed multiplier (0.25x..2.5x, default 1.0x). */
    waveSpeed: Float = 1.0f,
    /** Visual style for the habit-driven graph. */
    graphStyle: GraphStyle = GraphStyle.WAVE_MESH,
    /** Daily completion records, oldest first; the last entry is the selected date. */
    history: List<DayPoint> = emptyList(),
    /** Theme-aware ink and accent colours. */
    ink: Color = Color.White,
    accent: Color = Color(0xFF38BDF8),
    /** Extra canvas above and below the laid-out area that the art may bleed into. */
    bleed: Dp = 0.dp,
) {
    val currentSpeed by rememberUpdatedState(waveSpeed.coerceIn(0.25f, 2.5f))
    var wavePhase by remember { mutableFloatStateOf(0f) }
    var surgeClock by remember { mutableFloatStateOf(0f) }

    // One continuous frame clock shared across all 4 styles; speed changes smoothly without jumps.
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        val waveRate = TWO_PI / (WAVE_CYCLE_MS / 1000f)
        val surgeRate = TWO_PI / (SURGE_CYCLE_MS * 2f / 1000f)
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f) * currentSpeed
                    wavePhase = (wavePhase + waveRate * dt) % TWO_PI
                    surgeClock = (surgeClock + surgeRate * dt) % TWO_PI
                }
                lastNanos = nanos
            }
        }
    }

    Spacer(
        modifier
            // Offscreen layer so the edge fades mask the art via DstIn instead of painting solid
            // background over neighbouring UI — the art stays seamlessly translucent.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val dp = density
                val bleedPx = bleed.toPx()
                val dark = background.luminance() < 0.5f
                val seedPhase = seed * 1.15f

                // Reusable geometry buffers (zero per-frame allocations).
                val linePath = Path()
                val ys = FloatArray(WAVE_SEGMENTS + 1)
                val ringXs = FloatArray(RING_SEGMENTS)
                val ringYs = FloatArray(RING_SEGMENTS)

                // Habit color bands & cumulative share boundaries.
                val activeBands = if (bands.isNotEmpty()) bands
                else MeshBaseColors.map { WaveBand(it, 0.5f, 1f / MeshBaseColors.size) }
                val shareSum = activeBands.sumOf { it.share.toDouble() }.toFloat()
                val cum = FloatArray(activeBands.size + 1)
                activeBands.forEachIndexed { k, b ->
                    val sh = if (shareSum > 0f) b.share / shareSum else 1f / activeBands.size
                    cum[k + 1] = cum[k] + sh
                }

                // Extract smoothed progress curve (last 14 non-future days) + average momentum.
                val recentRates = history.takeLast(14).filter { !it.future }.map { it.rate }
                val trendSamples = if (recentRates.size >= 2) {
                    FloatArray(recentRates.size) { i -> 0.25f + 0.75f * recentRates[i].coerceIn(0f, 1f) }
                } else {
                    val base = recentRates.firstOrNull()?.let { 0.25f + 0.75f * it } ?: 0.50f
                    FloatArray(6) { base }
                }
                val momentum = trendSamples.average().toFloat().coerceIn(0.25f, 1f)

                fun bandColorAt(depth: Float): Color {
                    var b0 = 0
                    while (b0 < activeBands.lastIndex && depth >= cum[b0 + 1]) b0++
                    val span = (cum[b0 + 1] - cum[b0]).coerceAtLeast(1e-4f)
                    val within = ((depth - cum[b0]) / span).coerceIn(0f, 1f)
                    val b1 = (b0 + 1).coerceAtMost(activeBands.lastIndex)
                    val bFrac = ((within - 0.75f) / 0.25f).coerceIn(0f, 1f) * 0.5f
                    return lerp(activeBands[b0].color, activeBands[b1].color, bFrac)
                }

                // Subtle ambient glow behind the central composition.
                val glowR = h * 0.5f
                val glowCenter = Offset(w * 0.5f, h * 0.52f)
                val primaryBandColor = activeBands[activeBands.size / 2].color
                val glowBrush = Brush.radialGradient(
                    0f to primaryBandColor.copy(alpha = if (dark) 0.12f else 0.10f),
                    1f to Color.Transparent,
                    center = glowCenter,
                    radius = glowR,
                )

                // Soft, wide alpha mask (DstIn): seamless dissolve at top, bottom, and side edges.
                val bf = (bleedPx / h).coerceIn(0f, 0.4f)
                val verticalFade = Brush.verticalGradient(
                    0f to Color.Transparent,
                    (bf * 0.55f) to Color.Black.copy(alpha = 0.35f),
                    (bf * 1.25f).coerceAtMost(0.45f) to Color.Black,
                    (1f - bf * 1.25f).coerceAtLeast(0.55f) to Color.Black,
                    (1f - bf * 0.55f) to Color.Black.copy(alpha = 0.35f),
                    1f to Color.Transparent,
                )
                val horizontalFade = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.25f),
                    0.12f to Color.Black,
                    0.88f to Color.Black,
                    1f to Color.Black.copy(alpha = 0.25f),
                )

                // ── Cached resources for Page 2: Silk Helix ────────────────────────
                val contrastBoost = if (dark) 1.0f else 1.08f
                val helixWarmColor = activeBands.first().color
                val helixCoolColor = if (activeBands.size > 1) activeBands.last().color else lerp(accent, ink, 0.15f)
                val helixMidColor = lerp(helixWarmColor, helixCoolColor, 0.5f)
                val helixHighlight = lerp(helixMidColor, if (dark) Color.White else accent, 0.45f)

                val helixBundleABrushes = Array(HELIX_STRANDS) { i ->
                    val frac = i / (HELIX_STRANDS - 1f)
                    val env = sin(PI_F * (i + 0.5f) / HELIX_STRANDS)
                    val c0 = lerp(bandColorAt(frac), helixWarmColor, 0.25f)
                    val c1 = lerp(c0, helixHighlight, 0.35f)
                    val a = ((0.24f + 0.58f * env) * contrastBoost).coerceAtMost(0.92f)
                    Brush.horizontalGradient(
                        0.0f to c0.copy(alpha = a * 0.45f),
                        0.30f to c0.copy(alpha = a),
                        0.68f to c1.copy(alpha = a),
                        1.0f to c1.copy(alpha = a * 0.45f),
                        startX = 0f,
                        endX = w,
                    )
                }
                val helixBundleBBrushes = Array(HELIX_STRANDS) { i ->
                    val frac = 1f - i / (HELIX_STRANDS - 1f)
                    val env = sin(PI_F * (i + 0.5f) / HELIX_STRANDS)
                    val c0 = lerp(bandColorAt(frac), helixCoolColor, 0.35f)
                    val c1 = lerp(c0, helixHighlight, 0.30f)
                    val a = ((0.20f + 0.52f * env) * contrastBoost).coerceAtMost(0.86f)
                    Brush.horizontalGradient(
                        0.0f to c1.copy(alpha = a * 0.42f),
                        0.32f to c0.copy(alpha = a),
                        0.70f to c1.copy(alpha = a),
                        1.0f to c0.copy(alpha = a * 0.42f),
                        startX = 0f,
                        endX = w,
                    )
                }
                val helixStrokes = Array(HELIX_STRANDS) { i ->
                    val env = sin(PI_F * (i + 0.5f) / HELIX_STRANDS)
                    Stroke(width = (0.95f + 0.45f * env) * dp, cap = StrokeCap.Round)
                }
                val crossoverGlowRadius = h * 0.16f

                // ── Cached resources for Page 3: Contour Rings ─────────────────────
                val ringLeftBrush = Brush.horizontalGradient(
                    0.0f to helixWarmColor,
                    0.55f to helixMidColor,
                    1.0f to helixCoolColor,
                    startX = 0f,
                    endX = w,
                )
                val ringRightBrush = Brush.horizontalGradient(
                    0.0f to helixCoolColor,
                    0.50f to helixHighlight,
                    1.0f to helixWarmColor,
                    startX = 0f,
                    endX = w,
                )
                val ringStrokes = Array(RINGS_PER_FOCUS) { k ->
                    val env = sin(PI_F * (k + 0.5f) / RINGS_PER_FOCUS)
                    Stroke(width = (1.0f + 0.38f * env) * dp, cap = StrokeCap.Round)
                }

                // ── Cached resources for Page 4: Aurora Field ──────────────────────
                val auroraBrushes = Array(AURORA_FILAMENTS) { i ->
                    val u = i / (AURORA_FILAMENTS - 1f)
                    val baseCol = bandColorAt(u)
                    val crownCol = lerp(baseCol, if (dark) Color.White else accent, 0.38f)
                    val lowerCol = lerp(baseCol, helixCoolColor, 0.40f)
                    val env = sin(PI_F * (0.12f + 0.76f * u))
                    val alpha = ((0.26f + 0.56f * env) * contrastBoost).coerceAtMost(0.92f)
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.22f to crownCol.copy(alpha = alpha * 0.95f),
                        0.55f to baseCol.copy(alpha = alpha * 0.85f),
                        0.82f to lowerCol.copy(alpha = alpha * 0.45f),
                        1.0f to Color.Transparent,
                        startY = 0f,
                        endY = h,
                    )
                }
                val auroraStrokes = Array(AURORA_FILAMENTS) { i ->
                    val u = i / (AURORA_FILAMENTS - 1f)
                    val env = sin(PI_F * u)
                    Stroke(width = (1.0f + 0.40f * env) * dp, cap = StrokeCap.Round)
                }
                val auroraEnvelopeBrush = Brush.horizontalGradient(
                    0.0f to helixWarmColor.copy(alpha = 0.25f),
                    0.35f to helixHighlight.copy(alpha = 0.62f),
                    0.70f to helixCoolColor.copy(alpha = 0.58f),
                    1.0f to helixWarmColor.copy(alpha = 0.25f),
                    startX = 0f,
                    endX = w,
                )
                val auroraEnvelopeStroke = Stroke(width = 1.15f * dp, cap = StrokeCap.Round)

                onDrawBehind {
                    val t = wavePhase
                    val swell = 0.5f - 0.5f * cos(surgeClock)

                    drawCircle(glowBrush, radius = glowR, center = glowCenter)

                    when (graphStyle) {
                        // ── Page 1: Wave Mesh (untouched original) ───────────────────
                        GraphStyle.WAVE_MESH -> {
                            for (i in 0 until MESH_LINES) {
                                val depth = i / (MESH_LINES - 1f)
                                var b0 = 0
                                while (b0 < activeBands.lastIndex && depth >= cum[b0 + 1]) b0++
                                val span = (cum[b0 + 1] - cum[b0]).coerceAtLeast(1e-4f)
                                val within = ((depth - cum[b0]) / span).coerceIn(0f, 1f)
                                val b1 = (b0 + 1).coerceAtMost(activeBands.lastIndex)
                                val bFrac = ((within - 0.75f) / 0.25f).coerceIn(0f, 1f) * 0.5f
                                val bandColor = lerp(activeBands[b0].color, activeBands[b1].color, bFrac)
                                val bandWeight = activeBands[b0].weight + (activeBands[b1].weight - activeBands[b0].weight) * bFrac
                                val nextColor = activeBands[(b0 + 1).coerceAtMost(activeBands.lastIndex)].color

                                val yCenter = h * (0.16f + 0.70f * depth)
                                val envelope = sin(PI_F * depth)
                                val weightScale = 0.35f + 0.85f * bandWeight
                                val amp = h * (0.05f + 0.13f * envelope) * weightScale * (0.85f + 0.30f * swell)
                                val phaseOffset = i * 0.16f + seedPhase

                                buildMeshLine(linePath, ys, w) { x ->
                                    val u = x / w
                                    val p = TWO_PI * u * (1.25f + 0.20f * depth) + phaseOffset - t
                                    val arch = sin(PI_F * u) * amp * 0.35f * (0.5f + 0.5f * swell)
                                    yCenter -
                                        arch -
                                        amp * sin(p) -
                                        amp * 0.32f * sin(2.1f * TWO_PI * u + phaseOffset * 0.6f + t)
                                }

                                val lineAlpha = (0.22f + 0.58f * envelope) * (0.80f + 0.20f * sin(t + i * 0.25f)) *
                                    (0.50f + 0.50f * bandWeight)
                                val strokeW = (0.9f + 1.15f * envelope) * dp

                                drawPath(
                                    path = linePath,
                                    brush = Brush.horizontalGradient(
                                        0.0f to bandColor.copy(alpha = lineAlpha * 0.55f),
                                        0.35f to bandColor.copy(alpha = lineAlpha),
                                        0.68f to lerp(bandColor, nextColor, 0.45f).copy(alpha = lineAlpha),
                                        1.0f to nextColor.copy(alpha = lineAlpha * 0.55f),
                                        startX = 0f,
                                        endX = w,
                                    ),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                            }
                        }

                        // ── Page 2: Silk Helix ───────────────────────────────────────
                        GraphStyle.SILK_HELIX -> {
                            drawSilkHelix(
                                path = linePath,
                                ys = ys,
                                w = w,
                                h = h,
                                t = t,
                                swell = swell,
                                seedPhase = seedPhase,
                                trendSamples = trendSamples,
                                bundleABrushes = helixBundleABrushes,
                                bundleBBrushes = helixBundleBBrushes,
                                strokes = helixStrokes,
                                highlightColor = helixHighlight,
                                crossoverGlowRadius = crossoverGlowRadius,
                                dark = dark,
                            )
                        }

                        // ── Page 3: Contour Rings ────────────────────────────────────
                        GraphStyle.CONTOUR_RINGS -> {
                            drawContourRings(
                                path = linePath,
                                xs = ringXs,
                                ys = ringYs,
                                w = w,
                                h = h,
                                t = t,
                                swell = swell,
                                seedPhase = seedPhase,
                                momentum = momentum,
                                leftBrush = ringLeftBrush,
                                rightBrush = ringRightBrush,
                                strokes = ringStrokes,
                                dark = dark,
                            )
                        }

                        // ── Page 4: Aurora Field ─────────────────────────────────────
                        GraphStyle.AURORA_FIELD -> {
                            drawAuroraField(
                                path = linePath,
                                ys = ys,
                                w = w,
                                h = h,
                                t = t,
                                swell = swell,
                                seedPhase = seedPhase,
                                trendSamples = trendSamples,
                                filamentBrushes = auroraBrushes,
                                filamentStrokes = auroraStrokes,
                                envelopeBrush = auroraEnvelopeBrush,
                                envelopeStroke = auroraEnvelopeStroke,
                            )
                        }
                    }

                    drawRect(verticalFade, blendMode = BlendMode.DstIn)
                    drawRect(horizontalFade, blendMode = BlendMode.DstIn)
                }
            },
    )
}

/** Samples [samples] smoothly at normalized horizontal coordinate [u] in `0f..1f`. */
private fun sampleTrend(samples: FloatArray, u: Float): Float {
    val last = samples.lastIndex
    if (last <= 0) return samples.firstOrNull() ?: 0.5f
    val pos = (u.coerceIn(0f, 1f)) * last
    val i0 = pos.toInt().coerceIn(0, last)
    val i1 = (i0 + 1).coerceAtMost(last)
    val frac = pos - i0
    val smooth = frac * frac * (3f - 2f * frac)
    return samples[i0] + (samples[i1] - samples[i0]) * smooth
}

/**
 * Page 2 — Silk Helix:
 * Two counter-flowing 11-strand fine-line silk ribbon bundles that weave, twist, and braid across
 * the horizon, with amplitude shaped by the user's progress curve and luminous emphasis where the
 * counter-flowing spines intersect.
 */
private fun DrawScope.drawSilkHelix(
    path: Path,
    ys: FloatArray,
    w: Float,
    h: Float,
    t: Float,
    swell: Float,
    seedPhase: Float,
    trendSamples: FloatArray,
    bundleABrushes: Array<Brush>,
    bundleBBrushes: Array<Brush>,
    strokes: Array<Stroke>,
    highlightColor: Color,
    crossoverGlowRadius: Float,
    dark: Boolean,
) {
    val midY = h * 0.50f
    val baseAmp = h * (0.14f + 0.05f * swell)
    val freq = 1.35f

    // Soft luminous emphasis at braided crossover nodes where Bundle A & Bundle B meet.
    val nodeAlpha = if (dark) 0.16f else 0.11f
    for (k in 0 until 3) {
        val uNode = ((k + 0.5f) / 3f + 0.04f * sin(t + k * 1.4f)).coerceIn(0.12f, 0.88f)
        val cx = w * uNode
        val cy = midY + h * 0.03f * sin(t * 1.2f + k)
        drawCircle(
            color = highlightColor.copy(alpha = nodeAlpha * (0.7f + 0.3f * swell)),
            radius = crossoverGlowRadius * (0.75f + 0.25f * sampleTrend(trendSamples, uNode)),
            center = Offset(cx, cy),
        )
    }

    // Bundle B (counter-flowing, drawn slightly behind Bundle A for braided depth).
    for (i in 0 until HELIX_STRANDS) {
        val norm = (i / (HELIX_STRANDS - 1f)) * 2f - 1f // -1..1
        val strandSpread = h * 0.13f * norm
        buildMeshLine(path, ys, w) { x ->
            val u = x / w
            val trend = sampleTrend(trendSamples, u)
            val amp = baseAmp * (0.65f + 0.60f * trend)
            val braidPhase = TWO_PI * freq * u + t * 0.92f + seedPhase
            val spine = midY - amp * sin(braidPhase)
            // Ribbon pinches at crossovers and fans open at crests.
            val twist = cos(braidPhase * 0.5f + norm * 0.38f)
            val harmonic = h * 0.025f * sin(TWO_PI * 2.4f * u - t + i * 0.22f)
            spine + strandSpread * twist * (0.55f + 0.45f * trend) + harmonic
        }
        drawPath(path = path, brush = bundleBBrushes[i], style = strokes[i])
    }

    // Bundle A (primary warm/habit flow weaving across Bundle B).
    for (i in 0 until HELIX_STRANDS) {
        val norm = (i / (HELIX_STRANDS - 1f)) * 2f - 1f
        val strandSpread = h * 0.13f * norm
        buildMeshLine(path, ys, w) { x ->
            val u = x / w
            val trend = sampleTrend(trendSamples, u)
            val amp = baseAmp * (0.68f + 0.62f * trend)
            val braidPhase = TWO_PI * freq * u - t + seedPhase
            val spine = midY + amp * sin(braidPhase)
            val twist = sin(braidPhase * 0.5f + norm * 0.42f)
            val harmonic = h * 0.022f * cos(TWO_PI * 2.2f * u + t * 0.85f + i * 0.20f)
            spine + strandSpread * twist * (0.55f + 0.45f * trend) + harmonic
        }
        drawPath(path = path, brush = bundleABrushes[i], style = strokes[i])
    }
}

/**
 * Page 3 — Contour Rings:
 * 14 concentric topographic / acoustic harmonic ripple contours (7 radiating outward from each of
 * two gently drifting focal points), breathing smoothly in sync with habit momentum.
 */
private fun DrawScope.drawContourRings(
    path: Path,
    xs: FloatArray,
    ys: FloatArray,
    w: Float,
    h: Float,
    t: Float,
    swell: Float,
    seedPhase: Float,
    momentum: Float,
    leftBrush: Brush,
    rightBrush: Brush,
    strokes: Array<Stroke>,
    dark: Boolean,
) {
    val leftCx = w * (0.34f + 0.03f * cos(t * 0.7f + seedPhase))
    val leftCy = h * (0.50f + 0.05f * sin(t * 0.9f))
    val rightCx = w * (0.66f - 0.03f * cos(t * 0.75f + seedPhase))
    val rightCy = h * (0.50f - 0.05f * sin(t * 0.85f + 0.8f))

    val maxRx = w * (0.44f + 0.08f * momentum)
    val maxRy = h * (0.43f + 0.07f * momentum)
    val warpAmp = 0.08f + 0.06f * momentum
    val baseAlpha = if (dark) 0.78f else 0.72f

    fun drawFocusRings(cx: Float, cy: Float, brush: Brush, phaseDir: Float, phaseBias: Float) {
        for (k in 0 until RINGS_PER_FOCUS) {
            // Smooth continuous outward ripple progression in 0.06..1.0.
            val cycle = ((k.toFloat() / RINGS_PER_FOCUS) + (t / TWO_PI) * 0.55f + phaseBias) % 1f
            val radiusScale = 0.08f + 0.92f * cycle
            val rx = maxRx * radiusScale
            val ry = maxRy * radiusScale
            val alpha = (sin(PI_F * cycle) * baseAlpha * (0.82f + 0.18f * swell)).coerceIn(0f, 0.9f)
            if (alpha < 0.02f) continue

            val ringPhase = t * phaseDir + k * 0.62f + seedPhase
            buildClosedContour(path, xs, ys, cx, cy, rx, ry, warpAmp, ringPhase)
            drawPath(
                path = path,
                brush = brush,
                alpha = alpha,
                style = strokes[k],
            )
        }
    }

    drawFocusRings(leftCx, leftCy, leftBrush, phaseDir = 1.0f, phaseBias = 0.0f)
    drawFocusRings(rightCx, rightCy, rightBrush, phaseDir = -0.9f, phaseBias = 0.5f / RINGS_PER_FOCUS)
}

/**
 * Rebuilds [path] as a smooth closed cubic Catmull-Rom harmonic contour ring around ([cx], [cy]).
 */
private fun buildClosedContour(
    path: Path,
    xs: FloatArray,
    ys: FloatArray,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    warpAmp: Float,
    phase: Float,
) {
    val n = RING_SEGMENTS
    val step = TWO_PI / n
    for (i in 0 until n) {
        val theta = i * step
        val warp = 1f +
            warpAmp * sin(3f * theta + phase) +
            warpAmp * 0.52f * cos(5f * theta - phase * 0.8f)
        xs[i] = cx + rx * warp * cos(theta)
        ys[i] = cy + ry * warp * sin(theta)
    }
    path.rewind()
    path.moveTo(xs[0], ys[0])
    for (i in 0 until n) {
        val i0 = (i - 1 + n) % n
        val i1 = i
        val i2 = (i + 1) % n
        val i3 = (i + 2) % n
        val c1x = xs[i1] + (xs[i2] - xs[i0]) / 6f
        val c1y = ys[i1] + (ys[i2] - ys[i0]) / 6f
        val c2x = xs[i2] - (xs[i3] - xs[i1]) / 6f
        val c2y = ys[i2] - (ys[i3] - ys[i1]) / 6f
        path.cubicTo(c1x, c1y, c2x, c2y, xs[i2], ys[i2])
    }
    path.close()
}

/**
 * Page 4 — Aurora Field:
 * 32 slender vertical-to-diagonal geomagnetic curtain filaments swaying smoothly like northern
 * lights, with upper and lower envelope contours following the user's progress trend curve.
 */
private fun DrawScope.drawAuroraField(
    path: Path,
    ys: FloatArray,
    w: Float,
    h: Float,
    t: Float,
    swell: Float,
    seedPhase: Float,
    trendSamples: FloatArray,
    filamentBrushes: Array<Brush>,
    filamentStrokes: Array<Stroke>,
    envelopeBrush: Brush,
    envelopeStroke: Stroke,
) {
    val swayBase = w * (0.032f + 0.012f * swell)
    val diagonalLean = w * 0.028f

    // 1. Delicate upper & lower aurora horizon envelopes tracing the habit progress trend.
    buildMeshLine(path, ys, w) { x ->
        val u = x / w
        val prog = sampleTrend(trendSamples, u)
        h * (0.14f + (1f - prog) * 0.22f) + h * 0.035f * sin(TWO_PI * 1.4f * u - t + seedPhase)
    }
    drawPath(path = path, brush = envelopeBrush, alpha = 0.55f, style = envelopeStroke)

    buildMeshLine(path, ys, w) { x ->
        val u = x / w
        val prog = sampleTrend(trendSamples, u)
        h * (0.86f - (1f - prog) * 0.12f) + h * 0.028f * cos(TWO_PI * 1.2f * u + t * 0.85f + seedPhase)
    }
    drawPath(path = path, brush = envelopeBrush, alpha = 0.38f, style = envelopeStroke)

    // 2. 32 swaying vertical-to-diagonal luminous curtain filaments between upper and lower crowns.
    for (i in 0 until AURORA_FILAMENTS) {
        val u = i / (AURORA_FILAMENTS - 1f)
        val baseX = w * (0.04f + 0.92f * u)
        val prog = sampleTrend(trendSamples, u)
        val waveA = sin(TWO_PI * 1.65f * u - t * 1.1f + i * 0.14f + seedPhase)
        val waveB = cos(TWO_PI * 1.15f * u + t * 0.85f + i * 0.19f)

        val yTop = h * (0.13f + (1f - prog) * 0.22f) + h * 0.042f * waveA
        val yBot = h * (0.87f - (1f - prog) * 0.12f) + h * 0.032f * waveB
        val spanY = yBot - yTop

        val topX = baseX + diagonalLean * 0.55f + swayBase * waveA * 0.65f
        val botX = baseX - diagonalLean * 0.55f + swayBase * waveB * 0.55f
        val c1x = baseX + swayBase * (1.15f * waveA + 0.35f * waveB)
        val c1y = yTop + spanY * 0.34f
        val c2x = baseX - swayBase * (0.85f * waveB - 0.30f * waveA)
        val c2y = yTop + spanY * 0.68f

        path.rewind()
        path.moveTo(topX, yTop)
        path.cubicTo(c1x, c1y, c2x, c2y, botX, yBot)

        val shimmer = (0.72f + 0.28f * (0.5f + 0.5f * sin(t * 1.5f + i * 0.37f))).coerceIn(0.45f, 1f)
        drawPath(
            path = path,
            brush = filamentBrushes[i],
            alpha = shimmer,
            style = filamentStrokes[i],
        )
    }
}

/**
 * Rebuilds [path] as a smooth open cubic Bézier curve (Catmull-Rom through [WAVE_SEGMENTS] + 1
 * sampled points) across width [w].
 */
private inline fun buildMeshLine(path: Path, ys: FloatArray, w: Float, ridge: (Float) -> Float) {
    val n = WAVE_SEGMENTS
    val dx = w / n
    for (i in 0..n) ys[i] = ridge(dx * i)
    path.rewind()
    path.moveTo(0f, ys[0])
    for (i in 0 until n) {
        val y0 = ys[maxOf(i - 1, 0)]
        val y1 = ys[i]
        val y2 = ys[i + 1]
        val y3 = ys[minOf(i + 2, n)]
        val x0 = dx * maxOf(i - 1, 0)
        val x1 = dx * i
        val x2 = dx * (i + 1)
        val x3 = dx * minOf(i + 2, n)
        val c1x = x1 + (x2 - x0) / 6f
        val c1y = y1 + (y2 - y0) / 6f
        val c2x = x2 - (x3 - x1) / 6f
        val c2y = y2 - (y3 - y1) / 6f
        path.cubicTo(c1x, c1y, c2x, c2y, x2, y2)
    }
}
