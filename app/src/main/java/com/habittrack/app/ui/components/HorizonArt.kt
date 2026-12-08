package com.habittrack.app.ui.components

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.habittrack.app.data.GraphStyle
import kotlin.math.PI
import kotlin.math.sin

/** Seafoam used for crest rims, curls and the card-edge ripple. */
val SeaFoam = Color(0xFFDDF7FF)

/** Full travel cycle (wave phase 0 → 2π) for the 3D wave mesh, in milliseconds. */
private const val WAVE_CYCLE_MS = 14_000
/** Rhythmic crest swell cycle, in milliseconds. */
private const val SURGE_CYCLE_MS = 5_500
private const val WAVE_SEGMENTS = 24
private const val MESH_LINES = 28

/** One habit's color band in the 3D wave mesh, with [weight] (0..1) proportional to done days. */
data class WaveBand(
    val color: Color,
    /** Strength relative to the most-completed habit (0..1): drives amplitude and opacity. */
    val weight: Float = 0.5f,
    /** Share of the mesh (fractions sum to 1): how many strands / how much width it covers. */
    val share: Float = 0f,
)

/** Fallback 3D wave mesh palette when no habits are present. */
private val MeshBaseColors = listOf(
    Color(0xFF8B5CF6), // Violet
    Color(0xFFD946EF), // Magenta
    Color(0xFF38BDF8), // Sky-blue
    Color(0xFF06B6D4), // Electric cyan
)

/**
 * Abstract 3D flowing wave-line mesh header for the Today screen, drawn straight on [background].
 *
 * Renders a dense, layered bundle of [MESH_LINES] smooth contour/ribbon lines spanning the full
 * width and height of the canvas, undulating continuously with [rememberInfiniteTransition].
 * Each habit's colour owns a share of the strands proportional to its completed days. All
 * animated values are read in the draw phase only, so nothing recomposes while the mesh flows.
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
    /** Text/track colour and highlight colour for the data charts (theme-aware). */
    ink: Color = Color.White,
    accent: Color = Color(0xFF38BDF8),
    /** Extra canvas above and below the laid-out area that the art may bleed into. */
    bleed: androidx.compose.ui.unit.Dp = 0.dp,
) {
    // Glass Tubes alone labels 14 distinct strings each frame; the default 8-entry cache would
    // evict them all and re-run text layout every frame.
    val measurer = rememberTextMeasurer(cacheSize = 32)
    // Glass Tubes: each day's liquid level eases to its new value when a habit is toggled.
    val tubeTargets = history.takeLast(7)
    val tubeLevels = List(7) { i ->
        androidx.compose.animation.core.animateFloatAsState(
            targetValue = tubeTargets.getOrNull(i)?.rate ?: 0f,
            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 140f),
            label = "tube$i",
        )
    }
    // Data charts grow in briefly whenever the style is switched.
    val reveal = remember(graphStyle) { Animatable(0f) }
    LaunchedEffect(graphStyle) { reveal.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
    val currentSpeed by rememberUpdatedState(waveSpeed.coerceIn(0.25f, 2.5f))
    var wavePhase by remember { mutableFloatStateOf(0f) }
    var surgeClock by remember { mutableFloatStateOf(0f) }
    // Shared motion clock (seconds × Motion Speed) for the data charts' ambient effects.
    var motionT by remember { mutableFloatStateOf(0f) }

    // One frame clock for every style; speed changes only alter the rate, so nothing jumps.
    LaunchedEffect(graphStyle) {
        var lastNanos = 0L
        val twoPi = (2 * PI).toFloat()
        val waveRate = twoPi / (WAVE_CYCLE_MS / 1000f)
        val surgeRate = twoPi / (SURGE_CYCLE_MS * 2f / 1000f)
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f) * currentSpeed
                    wavePhase = (wavePhase + waveRate * dt) % twoPi
                    surgeClock = (surgeClock + surgeRate * dt) % twoPi
                    motionT = (motionT + dt) % 3600f
                }
                lastNanos = nanos
            }
        }
    }

    Spacer(
        modifier
            // Offscreen layer so the edge fades can mask the art (alpha) instead of painting
            // background over whatever sits above/below — the art stays see-through.
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val dp = density
                val bleedPx = bleed.toPx()
                val linePath = Path()
                val ys = FloatArray(WAVE_SEGMENTS + 1)
                val seedPhase = seed * 1.15f

                // Everything below depends only on size and the band list (a new list rebuilds
                // this cache), so it is computed once instead of on every frame.
                val activeBands = if (bands.isNotEmpty()) bands
                else MeshBaseColors.map { WaveBand(it, 0.5f, 1f / MeshBaseColors.size) }
                // Cumulative share boundaries: band k covers depths [cum[k], cum[k+1]).
                val shareSum = activeBands.sumOf { it.share.toDouble() }.toFloat()
                val cum = FloatArray(activeBands.size + 1)
                activeBands.forEachIndexed { k, b ->
                    val sh = if (shareSum > 0f) b.share / shareSum else 1f / activeBands.size
                    cum[k + 1] = cum[k] + sh
                }
                // Subtle ambient glow behind the central ribbon bundle. Radius kept inside the
                // canvas so the glow never meets an edge (no visible box).
                val glowR = h * 0.5f
                val glowCenter = Offset(w * 0.5f, h * 0.52f)
                val glowBrush = Brush.radialGradient(
                    0f to activeBands[activeBands.size / 2].color.copy(alpha = 0.12f),
                    1f to Color.Transparent,
                    center = glowCenter,
                    radius = glowR,
                )
                // Soft, wide alpha mask (DstIn): the art dissolves only at the extreme edges and
                // stays gentle where it passes behind the date strip and filter tabs.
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
                    0f to Color.Black.copy(alpha = 0.25f), 0.12f to Color.Black,
                    0.88f to Color.Black, 1f to Color.Black.copy(alpha = 0.25f),
                )
                val dark = background.luminance() < 0.5f

                onDrawBehind {
                    val t = wavePhase
                    val swell = 0.5f - 0.5f * kotlin.math.cos(surgeClock)
                    val twoPi = (2 * PI).toFloat()

                    drawCircle(glowBrush, radius = glowR, center = glowCenter)

                    when (graphStyle) {
                        GraphStyle.WAVE_MESH -> {
                            // Draw layered 3D contour/ribbon lines from back to front.
                            for (i in 0 until MESH_LINES) {
                                val depth = i / (MESH_LINES - 1f) // 0f..1f
                                // Strands are allotted by share: a habit with twice the completed
                                // days owns twice the lines. Blend softly only near band edges.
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
                                val envelope = sin(PI.toFloat() * depth)
                                val weightScale = 0.35f + 0.85f * bandWeight
                                val amp = h * (0.05f + 0.13f * envelope) * weightScale * (0.85f + 0.30f * swell)
                                val phaseOffset = i * 0.16f + seedPhase

                                buildMeshLine(linePath, ys, w) { x ->
                                    val u = x / w
                                    val p = twoPi * u * (1.25f + 0.20f * depth) + phaseOffset - t
                                    val arch = sin(PI.toFloat() * u) * amp * 0.35f * (0.5f + 0.5f * swell)
                                    yCenter -
                                        arch -
                                        amp * sin(p) -
                                        amp * 0.32f * sin(2.1f * twoPi * u + phaseOffset * 0.6f + t)
                                }

                                // More completed days → brighter, more opaque strands.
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

                        GraphStyle.GLASS_TUBES -> inset(0f, bleedPx, 0f, bleedPx) {
                            drawGlassTubes(history.takeLast(7), tubeLevels.map { it.value }, ink, accent, measurer, reveal.value, motionT, dark = dark) }
                        GraphStyle.TREND_LINE -> inset(0f, bleedPx, 0f, bleedPx) {
                            drawTrendLine(history.takeLast(14), bands, ink, accent, measurer, reveal.value, motionT) }
                        GraphStyle.LAYERED_AREA -> inset(0f, bleedPx, 0f, bleedPx) {
                            drawLayeredArea(history, bands, ink, accent, measurer, reveal.value, motionT) }
                    }

                    drawRect(verticalFade, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                    if (graphStyle == GraphStyle.WAVE_MESH) {
                        drawRect(horizontalFade, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                    }
                }
            }
    )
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


/**
 * One calendar day of habit history for the data charts.
 * [total] = habits that existed that day, [done] = habits completed, [doneColors] = the colours
 * of the completed habits (used to tint bars, nodes and tiles). Future days are never filled.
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
    /** Colour of this day: completed habits blended by their completed-day share. */
    fun tint(fallback: Color): Color = mixColors(doneColors, fallback, doneWeights)

    val rate: Float get() = if (total == 0 || future) 0f else done.toFloat() / total
}

/** Weighted average of [colors] (equal weights when [weights] is missing). */
private fun mixColors(colors: List<Color>, fallback: Color, weights: List<Float> = emptyList()): Color {
    if (colors.isEmpty()) return fallback
    val w = if (weights.size == colors.size && weights.sum() > 0f) weights else List(colors.size) { 1f }
    val total = w.sum()
    return Color(
        red = colors.indices.sumOf { (colors[it].red * w[it]).toDouble() }.toFloat() / total,
        green = colors.indices.sumOf { (colors[it].green * w[it]).toDouble() }.toFloat() / total,
        blue = colors.indices.sumOf { (colors[it].blue * w[it]).toDouble() }.toFloat() / total,
    )
}

private fun weekdayInitial(d: java.time.LocalDate) =
    d.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())

private fun DrawScope.label(
    measurer: TextMeasurer, text: String, centerX: Float, top: Float, color: Color, bold: Boolean = false, sizeSp: Float = 10f,
) {
    val layout = measurer.measure(
        text,
        TextStyle(color = color, fontSize = sizeSp.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium),
    )
    drawText(layout, topLeft = Offset(centerX - layout.size.width / 2f, top))
}

/**
 * Trend Line: daily completion rate over the last 14 days as a smooth curve with a gradient
 * area fill, data nodes on each day and a highlighted node on the selected date.
 */
private fun DrawScope.drawTrendLine(
    points: List<DayPoint>, bands: List<WaveBand>, ink: Color, accent: Color, measurer: TextMeasurer, reveal: Float,
    t: Float = 0f,
) {
    if (points.isEmpty()) return
    val dp = density
    val padX = 26f * dp
    val top = size.height * 0.18f
    val bottom = size.height - 30f * dp
    val chartH = bottom - top
    val step = (size.width - padX * 2) / (points.size - 1).coerceAtLeast(1)
    // Gridlines at 0 / 50 / 100%.
    listOf(0f, 0.5f, 1f).forEach { g ->
        val y = bottom - chartH * g
        drawLine(ink.copy(alpha = if (g == 0f) 0.14f else 0.06f), Offset(padX, y), Offset(size.width - padX, y), 1f * dp)
    }
    label(measurer, "100%", padX - 2f * dp, top - 14f * dp, ink.copy(alpha = 0.4f), sizeSp = 9f)
    // Plot only up to the last non-future day.
    val plotted = points.indices.filter { !points[it].future }
    val pts = plotted.map { i -> Offset(padX + step * i, bottom - chartH * points[i].rate * reveal) }
    // Line gradient: each habit's colour spans a stretch proportional to its completed-day share.
    val lineColors = bands.map { it.color }.ifEmpty { listOf(accent) }
    val lineBrush = if (bands.size < 2) SolidColor(lineColors[0]) else {
        val total = bands.sumOf { it.share.toDouble() }.toFloat().coerceAtLeast(1e-4f)
        var acc = 0f
        val stops = bands.map { b ->
            val mid = acc + b.share / total / 2f
            acc += b.share / total
            mid to b.color
        }.toTypedArray()
        Brush.horizontalGradient(*stops, startX = padX, endX = size.width - padX)
    }
    if (pts.size >= 2) {
        val line = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 0 until pts.size - 1) {
                val p0 = pts[maxOf(i - 1, 0)]; val p1 = pts[i]; val p2 = pts[i + 1]; val p3 = pts[minOf(i + 2, pts.lastIndex)]
                // Catmull-Rom → cubic Bézier, y clamped so the curve never overshoots the chart.
                cubicTo(
                    p1.x + (p2.x - p0.x) / 6f, (p1.y + (p2.y - p0.y) / 6f).coerceIn(top, bottom),
                    p2.x - (p3.x - p1.x) / 6f, (p2.y - (p3.y - p1.y) / 6f).coerceIn(top, bottom),
                    p2.x, p2.y,
                )
            }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(pts.last().x, bottom)
            lineTo(pts.first().x, bottom)
            close()
        }
        val fillTint = mixColors(lineColors, accent, bands.map { it.share })
        drawPath(area, Brush.verticalGradient(0f to fillTint.copy(alpha = 0.32f), 1f to fillTint.copy(alpha = 0f), startY = top, endY = bottom))
        drawPath(line, lineBrush, style = Stroke(2.5f * dp, cap = StrokeCap.Round))
        // Luminous pulse gliding along the curve, left → right.
        val pm = androidx.compose.ui.graphics.PathMeasure().apply { setPath(line, false) }
        val len = pm.length
        if (len > 0f) {
            val f = (t * 0.18f) % 1f
            val head = len * f
            val seg = Path()
            pm.getSegment((head - 36f * dp).coerceAtLeast(0f), head, seg, true)
            drawPath(seg, Color.White.copy(alpha = 0.55f), style = Stroke(2.5f * dp, cap = StrokeCap.Round))
            val pos = pm.getPosition(head)
            drawCircle(Brush.radialGradient(0f to Color.White.copy(alpha = 0.6f), 1f to Color.Transparent, center = pos, radius = 10f * dp), 10f * dp, pos)
        }
    }
    plotted.forEachIndexed { k, i ->
        val p = points[i]
        val o = pts[k]
        val c = p.tint(accent)
        val r = (8f + 3f * (0.5f + 0.5f * sin(t * 2f + k * 0.7f))) * dp   // breathing node glow
        drawCircle(Brush.radialGradient(0f to c.copy(alpha = 0.45f), 1f to Color.Transparent, center = o, radius = r), r, o)
        drawCircle(c, 3f * dp, o)
    }
    // Selected date: crisp highlight (even if it is a future day with no value yet).
    val sel = points.last()
    val selX = padX + step * points.lastIndex
    if (!sel.future) {
        val o = Offset(selX, bottom - chartH * sel.rate * reveal)
        drawCircle(accent.copy(alpha = 0.25f), 11f * dp, o)
        drawCircle(Color.White, 5.5f * dp, o)
        drawCircle(accent, 3.5f * dp, o)
        label(measurer, "${(sel.rate * 100).toInt()}%", selX, (o.y - 26f * dp).coerceAtLeast(2f * dp), accent, bold = true)
    } else {
        drawLine(accent.copy(alpha = 0.5f), Offset(selX, top), Offset(selX, bottom), 1.5f * dp)
    }
    // First / selected date captions.
    label(measurer, points.first().date.dayOfMonth.toString(), padX, bottom + 8f * dp, ink.copy(alpha = 0.45f))
    label(measurer, weekdayInitial(sel.date) + " " + sel.date.dayOfMonth, selX - 6f * dp, bottom + 8f * dp, accent, bold = true)
}

/** Compact floating pill badge centred on [centerX], its bottom at [bottomY]. */
private fun DrawScope.pillBadge(
    measurer: TextMeasurer, text: String, centerX: Float, bottomY: Float, fill: Color, textColor: Color = Color.White,
) {
    val dp = density
    val layout = measurer.measure(text, TextStyle(color = textColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold))
    val w = layout.size.width + 12f * dp
    val h = layout.size.height + 4f * dp
    val left = (centerX - w / 2f).coerceIn(2f * dp, size.width - w - 2f * dp)
    val top = (bottomY - h).coerceAtLeast(1f * dp)
    drawRoundRect(fill.copy(alpha = 0.30f), Offset(left - 2f * dp, top - 1f * dp), Size(w + 4f * dp, h + 2f * dp), CornerRadius(h))
    drawRoundRect(fill, Offset(left, top), Size(w, h), CornerRadius(h / 2f))
    drawRoundRect(
        Brush.verticalGradient(0f to Color.White.copy(alpha = 0.30f), 1f to Color.Transparent, startY = top, endY = top + h * 0.6f),
        Offset(left, top), Size(w, h), CornerRadius(h / 2f),
    )
    drawText(layout, topLeft = Offset(left + 6f * dp, top + 2f * dp))
}

private fun pct(p: DayPoint) = "${(p.rate * 100).toInt()}%"

/** Dominant (done-days weighted) colour of the habit set, used as the highlight accent. */
private fun dominant(bands: List<WaveBand>, accent: Color): Color =
    bands.maxByOrNull { it.share }?.color ?: accent

/**
 * Glass Tubes: 7 frosted glass capsules (last 7 days ending on the selected date) filled from
 * the bottom with liquid made of the exact colours of the habits completed that day. The
 * meniscus ripples and a caustic shimmer rises through the liquid (Graph Motion Speed).
 */
private fun DrawScope.drawGlassTubes(
    points: List<DayPoint>, levels: List<Float>, ink: Color, accent: Color, measurer: TextMeasurer,
    reveal: Float, t: Float, dark: Boolean,
) {
    if (points.isEmpty()) return
    val dp = density
    val padX = 22f * dp
    val slot = (size.width - padX * 2) / points.size
    val tw = (slot * 0.42f).coerceIn(12f * dp, 26f * dp)
    val top = 24f * dp
    val bottom = size.height - 22f * dp
    val th = bottom - top
    val r = tw / 2f
    points.forEachIndexed { i, p ->
        val cx = padX + slot * (i + 0.5f)
        val left = cx - r
        val selected = i == points.lastIndex
        val shell = Path().apply { addRoundRect(RoundRect(left, top, left + tw, bottom, CornerRadius(r))) }
        // Frosted empty vial.
        drawPath(shell, Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.07f else 0.55f),
            1f to Color.White.copy(alpha = if (dark) 0.03f else 0.30f), startY = top, endY = bottom))
        if (!dark) drawPath(shell, ink.copy(alpha = 0.03f))
        val level = (levels.getOrNull(i) ?: p.rate).coerceIn(0f, 1f) * reveal
        if (!p.future && level > 0.004f) {
            val inner = 2f * dp
            val fillTop = bottom - inner - (th - inner * 2) * level
            val colors = p.doneColors.ifEmpty { listOf(accent) }
            // Liquid: completed habits' colours layered bottom → top, blended.
            val stops = if (colors.size == 1) arrayOf(0f to lerp(colors[0], Color.White, 0.25f), 1f to colors[0])
            else colors.reversed().mapIndexed { k, c -> (k / (colors.size - 1f)) to c }.toTypedArray()
            clipPath(shell) {
                val wave = Path().apply {
                    moveTo(left, bottom)
                    var x = left
                    while (x <= left + tw + 0.5f) {
                        val y = fillTop + 1.4f * dp * sin((x - left) / tw * TAU_F + t * 2.4f + i * 0.9f) * (if (level >= 0.995f) 0f else 1f)
                        lineTo(x, y); x += 1.5f * dp
                    }
                    lineTo(left + tw, bottom); close()
                }
                // Ambient glow around the filled part.
                drawRect(Brush.radialGradient(listOf(colors[0].copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(cx, (fillTop + bottom) / 2f), radius = tw * 1.2f))
                drawPath(wave, Brush.verticalGradient(*stops, startY = fillTop, endY = bottom))
                // Rising caustic shimmer (staggered).
                val f = ((t * 0.32f + i * 0.11f) % 1.3f)
                if (f <= 1f) {
                    val y = bottom - (bottom - fillTop) * f
                    drawPath(wave, Brush.verticalGradient(
                        0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.30f), 1f to Color.Transparent,
                        startY = y - 9f * dp, endY = y + 9f * dp))
                }
                // Glossy curved meniscus.
                if (level < 0.995f) {
                    drawArc(Color.White.copy(alpha = 0.55f), 200f, 140f, false,
                        topLeft = Offset(left + 2f * dp, fillTop - 2.5f * dp), size = Size(tw - 4f * dp, 5f * dp),
                        style = Stroke(1.3f * dp, cap = StrokeCap.Round))
                }
            }
        }
        // Specular streak along the left glass edge + delicate border.
        drawLine(Color.White.copy(alpha = if (dark) 0.45f else 0.85f),
            Offset(left + tw * 0.24f, top + r * 0.9f), Offset(left + tw * 0.24f, bottom - r * 1.2f), 1.4f * dp, StrokeCap.Round)
        drawPath(shell, Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (dark) 0.40f else 0.95f), ink.copy(alpha = if (dark) 0.10f else 0.14f)),
            startY = top, endY = bottom), style = Stroke(1f * dp))
        if (selected) {
            drawRoundRect(accent.copy(alpha = 0.22f), Offset(left - 3f * dp, top - 3f * dp), Size(tw + 6f * dp, th + 6f * dp),
                CornerRadius(r + 3f * dp), style = Stroke(2f * dp))
        }
        if (!p.future && (p.done > 0 || selected)) {
            label(measurer, pct(p), cx, top - 15f * dp, if (selected) accent else ink.copy(alpha = 0.8f), bold = selected, sizeSp = 9.5f)
        }
        label(measurer, weekdayInitial(p.date), cx, bottom + 6f * dp,
            if (selected) accent else ink.copy(alpha = 0.55f), bold = selected, sizeSp = 9.5f)
    }
}

private const val TAU_F = (2 * PI).toFloat()

/**
 * Layered Area: two translucent spline layers over the last 14 days.
 * Back (cool) layer = 7-day rolling consistency; front (warm/habit) layer = daily completion.
 * Floating pill badges mark the best day and the selected date; vertical dotted gridlines.
 */
private fun DrawScope.drawLayeredArea(
    history: List<DayPoint>, bands: List<WaveBand>, ink: Color, accent: Color, measurer: TextMeasurer, reveal: Float,
    t: Float = 0f,
) {
    val breathe = 0.5f + 0.5f * sin(t * 1.4f)
    if (history.isEmpty()) return
    val pts = history.takeLast(14)
    val offset = history.size - pts.size
    val dp = density
    val padX = 18f * dp
    val top = 34f * dp
    val bottom = size.height - 24f * dp
    val chartH = bottom - top
    val step = (size.width - padX * 2) / (pts.size - 1).coerceAtLeast(1)
    val front = pts.map { if (it.future) 0f else it.rate }
    val back = pts.indices.map { k ->
        val idx = offset + k
        val win = history.subList(maxOf(0, idx - 6), idx + 1).filter { !it.future && it.total > 0 }
        if (pts[k].future || win.isEmpty()) 0f else win.sumOf { it.rate.toDouble() }.toFloat() / win.size
    }
    // Vertical dotted gridlines on each day.
    pts.indices.forEach { k ->
        val gx = padX + step * k
        var y = top
        while (y < bottom) { drawCircle(ink.copy(alpha = 0.08f), 0.7f * dp, Offset(gx, y)); y += 5f * dp }
    }
    drawLine(ink.copy(alpha = 0.12f), Offset(padX, bottom), Offset(size.width - padX, bottom), 1f * dp)
    val last = pts.indexOfLast { !it.future }.coerceAtLeast(0)
    fun spline(values: List<Float>): Pair<Path, List<Offset>> {
        val o = (0..last).map { Offset(padX + step * it, bottom - chartH * values[it] * reveal) }
        val path = Path().apply {
            moveTo(o[0].x, o[0].y)
            for (i in 0 until o.size - 1) {
                val p0 = o[maxOf(i - 1, 0)]; val p1 = o[i]; val p2 = o[i + 1]; val p3 = o[minOf(i + 2, o.lastIndex)]
                cubicTo(
                    p1.x + (p2.x - p0.x) / 6f, (p1.y + (p2.y - p0.y) / 6f).coerceIn(top, bottom),
                    p2.x - (p3.x - p1.x) / 6f, (p2.y - (p3.y - p1.y) / 6f).coerceIn(top, bottom),
                    p2.x, p2.y,
                )
            }
        }
        return path to o
    }
    fun area(line: Path, o: List<Offset>) = Path().apply {
        addPath(line); lineTo(o.last().x, bottom); lineTo(o.first().x, bottom); close()
    }
    val cool = Color(0xFF22D3EE)
    val warmA = dominant(bands, accent)
    val warmB = lerp(warmA, Color(0xFFFF2D87), 0.55f)
    val (backLine, backPts) = spline(back)
    // Fill depth breathes (the curve itself stays on the data).
    drawPath(area(backLine, backPts), Brush.verticalGradient(0f to cool.copy(alpha = 0.24f + 0.10f * (1f - breathe)), 1f to cool.copy(alpha = 0.02f), startY = top, endY = bottom - chartH * 0.15f * breathe))
    drawPath(backLine, cool.copy(alpha = 0.65f), style = Stroke(1.5f * dp, cap = StrokeCap.Round))
    val (frontLine, frontPts) = spline(front)
    val warm = Brush.horizontalGradient(0f to warmA, 1f to warmB, startX = padX, endX = size.width - padX)
    val frontArea = area(frontLine, frontPts)
    drawPath(frontArea, Brush.verticalGradient(0f to warmB.copy(alpha = 0.36f + 0.10f * breathe), 0.6f to warmA.copy(alpha = 0.14f), 1f to warmA.copy(alpha = 0f), startY = top, endY = bottom))
    // Soft diagonal sheen travelling across both fills.
    val sx = (((t * 0.16f) % 1.6f) - 0.3f) * size.width
    val sheenBrush = Brush.linearGradient(
        0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.16f), 1f to Color.Transparent,
        start = Offset(sx - 40f * dp, bottom), end = Offset(sx + 40f * dp, top),
    )
    drawPath(frontArea, sheenBrush)
    drawPath(area(backLine, backPts), sheenBrush, alpha = 0.6f)
    drawPath(frontLine, warm, style = Stroke(2.2f * dp, cap = StrokeCap.Round))
    // Glowing dots + pill badges: best day and the selected date.
    val sel = pts.lastIndex
    val best = (0..last).filter { front[it] > 0f }.maxByOrNull { front[it] }
    val marks = listOfNotNull(best?.takeIf { it != sel }, sel.takeIf { !pts[sel].future })
    marks.forEach { k ->
        val o = frontPts[k]
        val c = if (k == sel) warmB else warmA
        val gr = (9f + 3f * breathe) * dp
        drawCircle(Brush.radialGradient(0f to c.copy(alpha = 0.5f), 1f to Color.Transparent, center = o, radius = gr), gr, o)
        drawCircle(Color.White, 3.6f * dp, o)
        drawCircle(c, 2.4f * dp, o)
        pillBadge(measurer, pct(pts[k]), o.x, o.y - 8f * dp, c)
    }
    if (pts[sel].future) drawLine(warmB.copy(alpha = 0.5f), Offset(padX + step * sel, top), Offset(padX + step * sel, bottom), 1.5f * dp)
    if (pts.all { it.future || it.done == 0 }) {
        label(measurer, "No completions yet", size.width / 2f, top + chartH * 0.35f, ink.copy(alpha = 0.45f))
    }
    label(measurer, pts.first().date.dayOfMonth.toString(), padX + 4f * dp, bottom + 6f * dp, ink.copy(alpha = 0.45f), sizeSp = 9f)
    label(measurer, weekdayInitial(pts[sel].date) + " " + pts[sel].date.dayOfMonth, padX + step * sel - 8f * dp,
        bottom + 6f * dp, warmB, bold = true, sizeSp = 9f)
}
