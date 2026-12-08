package com.habittrack.app.ui.components

import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.habittrack.app.ui.theme.LocalGlassDark
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.habittrack.app.data.DayLevel
import com.habittrack.app.data.Habit
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.liquidGlass
import com.habittrack.app.ui.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class AppTab(val label: String, val icon: ImageVector) {
    TODAY("Home", Icons.Filled.Today),
}

/** Green used for "all done" days in the week strip and habit cards. */
val AllDoneGreen = Color(0xFF34C468)

/**
 * Centered screen title with optional icon slots on either side. Both slots take the same
 * width so the title stays truly centered.
 */
@Composable
fun CenteredHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
    onTitleClick: (() -> Unit)? = null,
    titleClickLabel: String = "Jump to today",
    titleFontFamily: FontFamily = FontFamily.Serif,
    titleFontStyle: FontStyle = FontStyle.Italic,
    titleColor: Color = Color.Unspecified,
    titleFontSize: TextUnit = 18.sp,
) {
    Box(modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp)) {
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically, content = leading)
        // Title is kept clear of the leading (1 icon) and trailing (2 icons) slots and crossfades
        // with a soft rise whenever the text changes.
        AnimatedContent(
            targetState = title,
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 40)) + slideInVertically(tween(220)) { it / 3 })
                    .togetherWith(fadeOut(tween(150)) + slideOutVertically(tween(220)) { -it / 3 })
                    .using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.Center,
            label = "headerTitle",
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 92.dp),
        ) { text ->
            // Short titles sit still; titles wider than the slot roll as a calm marquee with soft
            // faded edges. Each new title gets a fresh composable, so the marquee restarts cleanly.
            RollingReminderText(
                text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = titleFontSize,
                    fontFamily = titleFontFamily,
                    fontStyle = titleFontStyle,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp,
                    color = titleColor.takeOrElse { MaterialTheme.colorScheme.onBackground },
                ),
                modifier = Modifier
                    .clip(GlassShapes.Pill)
                    .then(
                        if (onTitleClick != null) {
                            Modifier.clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null, role = Role.Button, onClickLabel = titleClickLabel, onClick = onTitleClick,
                            )
                        } else Modifier
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

/** Subtle header icon button with tactile spring press; [spinOnTap] degrees of turn per tap. */
@Composable
fun HeaderIcon(icon: ImageVector, contentDescription: String, spinOnTap: Float = 0f, onClick: () -> Unit) {
    SpringIconButton(icon, contentDescription, onClick, spinOnTap = spinOnTap)
}

/**
 * Scrollable date strip with a fixed thick-glass lens at the centre: days slide underneath it and
 * magnify (~1.16×) as they pass through. A small dot under each past day shows its level (filled
 * = all done, ring = some). Tapping a past day opens the day log editor for that date.
 */
@Composable
fun WeekStrip(
    today: LocalDate,
    levels: Map<Long, DayLevel>,
    scrollToTodayTrigger: Int = 0,
    /** Reports the date under the lens while the strip moves (today again once it settles). */
    onCenteredDateChange: (LocalDate) -> Unit = {},
    onDayClick: (LocalDate) -> Unit,
) {
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    val halfRange = 180
    val totalDays = halfRange * 2 + 1
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = halfRange - 3)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centeredIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo.minByOrNull { item ->
                kotlin.math.abs((item.offset + item.size / 2) - viewportCenter)
            }?.index ?: halfRange
        }
    }

    LaunchedEffect(scrollToTodayTrigger) {
        if (scrollToTodayTrigger > 0) {
            haptics.tap()
            listState.animateScrollToItem(halfRange - 3)
        }
    }

    // True while the strip springs back to today: its passing ticks are muted.
    var snappingBack by remember { mutableStateOf(false) }
    val currentToday by rememberUpdatedState(today)
    val onCentered by rememberUpdatedState(onCenteredDateChange)

    LaunchedEffect(listState) {
        var first = true
        snapshotFlow { centeredIndex }
            .distinctUntilChanged()
            .collect { index ->
                onCentered(currentToday.plusDays((index - halfRange).toLong()))
                if (first) {
                    first = false
                } else if (!snappingBack) {
                    haptics.tap()
                }
            }
    }

    // Browse freely while the finger is down; on release, spring back to today and settle.
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(listState) {
        var wasDragged = false
        snapshotFlow { isDragged }.collect { dragged ->
            if (wasDragged && !dragged) {
                snappingBack = true
                try {
                    // Interrupts any fling; the default spring gives a smooth, natural return.
                    listState.animateScrollToItem(halfRange - 3)
                    haptics.heavy()
                } finally {
                    snappingBack = false
                }
            }
            wasDragged = dragged
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val itemWidth = ((maxWidth - 28.dp) / 7f).coerceAtLeast(42.dp)

        val dark = LocalGlassDark.current
        val density = LocalDensity.current
        val itemWidthPx = with(density) { itemWidth.toPx() }

        // Lens shadow sits under the dates so the glass appears raised above the strip.
        LensShadow(dark)

        LazyRow(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(totalDays, key = { it }) { index ->
                val day = today.plusDays((index - halfRange).toLong())
                val future = day.isAfter(today)
                val level = if (future) DayLevel.FUTURE else levels[day.toEpochDay()] ?: DayLevel.NONE
                val isCentered = index == centeredIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(itemWidth)
                        .heightIn(min = 44.dp)
                        // Magnify smoothly as the day slides under the lens. Layout info is read
                        // in the layer block, so scrolling never recomposes the strip.
                        .graphicsLayer {
                            val layout = listState.layoutInfo
                            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
                            val item = layout.visibleItemsInfo.firstOrNull { it.index == index }
                            val t = if (item == null) 0f else {
                                val d = kotlin.math.abs(item.offset + item.size / 2f - viewportCenter)
                                (1f - d / itemWidthPx).coerceIn(0f, 1f)
                            }
                            val eased = t * t * (3f - 2f * t) // smoothstep
                            val scale = 1f + 0.12f * eased
                            scaleX = scale
                            scaleY = scale
                            alpha = 0.62f + 0.38f * eased
                        }
                        .clip(GlassShapes.Pill)
                        .clickable(enabled = !future, role = Role.Button) {
                            haptics.tick()
                            onDayClick(day)
                        }
                        .semantics {
                            contentDescription = "${day.format(DateTimeFormatter.ofPattern("EEEE d"))}: " +
                                when (level) {
                                    DayLevel.ALL_DONE -> "all done. Tap to edit."
                                    DayLevel.SOME_DONE -> "some done. Tap to edit."
                                    DayLevel.FUTURE -> "upcoming"
                                    DayLevel.NONE -> "nothing logged. Tap to edit."
                                }
                        }
                ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(32.dp)
                    .padding(vertical = 3.dp),
            ) {
                Text(
                    day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2).uppercase(),
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        isCentered -> scheme.onBackground.copy(alpha = 0.9f)
                        future -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
                        else -> scheme.onSurfaceVariant
                    },
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    "${day.dayOfMonth}",
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isCentered -> scheme.onBackground // crisp white in dark, deep ink in light
                        future -> scheme.onSurface.copy(alpha = 0.4f)
                        else -> scheme.onSurface
                    },
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .then(
                            when (level) {
                                DayLevel.ALL_DONE -> Modifier.background(AllDoneGreen)
                                DayLevel.SOME_DONE -> Modifier.border(1.dp, AllDoneGreen, CircleShape)
                                else -> Modifier
                            }
                        )
                )
            }
            }
        }
        }
        // Thick glass lens over the centre day. Draw-only: taps pass through to the dates.
        GlassLens(dark, scheme.primary)
    }
}

private val LensShape = RoundedCornerShape(14.dp)
private val LensWidth = 44.dp
private val LensHeight = 54.dp

/** Soft drop shadow beneath the lens (drawn under the dates, outside the glass). */
@Composable
private fun LensShadow(dark: Boolean) {
    Spacer(
        Modifier
            .width(LensWidth)
            .height(LensHeight)
            .drawWithCache {
                val corner = 14.dp.toPx()
                // Soft, diffused float shadow biased downward so it melts into the graph glow.
                val base = if (dark) 0.34f else 0.10f
                val steps = 10
                val shade = Color.Black.copy(alpha = base / steps)
                val stepPx = 1.8.dp.toPx()
                val drop = 3.dp.toPx()
                onDrawBehind {
                    for (i in steps downTo 1) {
                        val spread = stepPx * i
                        drawRoundRect(
                            color = shade,
                            // Spread mostly sideways and only slightly down, so the shadow stays
                            // within the strip and is never cut by its lower edge.
                            topLeft = Offset(-spread * 0.5f, drop - spread * 0.25f),
                            size = Size(size.width + spread, size.height + spread * 0.9f),
                            cornerRadius = CornerRadius(corner + spread),
                        )
                    }
                }
            }
    )
}

/**
 * Raised thick-glass capsule: frosted refraction fill, a cool caustic glow at the base, an inner
 * top sheen, and a bevelled specular rim that is brightest along the top and bottom edges.
 */
@Composable
private fun GlassLens(dark: Boolean, tint: Color) {
    Spacer(
        Modifier
            .width(LensWidth)
            .height(LensHeight)
            .clip(LensShape)
            .drawWithCache {
                // The lens is static: every brush and stroke is built once per size/theme.
                val corner = CornerRadius(14.dp.toPx())
                // Body: light refracts brighter at the top, thinner through the middle.
                val body = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (dark) 0.14f else 0.42f),
                    0.45f to Color.White.copy(alpha = if (dark) 0.03f else 0.12f),
                    1f to Color.White.copy(alpha = if (dark) 0.08f else 0.26f),
                )
                // Cool caustic pooling at the lower edge.
                val caustic = Brush.verticalGradient(
                    0.55f to Color.Transparent,
                    1f to tint.copy(alpha = if (dark) 0.22f else 0.16f),
                )
                // Inner top sheen, inset from the rim.
                val inset = 3.dp.toPx()
                val sheen = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (dark) 0.30f else 0.70f),
                    1f to Color.Transparent,
                    startY = inset,
                    endY = size.height * 0.42f,
                )
                val sheenCorner = CornerRadius(13.dp.toPx())
                // Bevelled specular rim: bright top, dim flanks, bright bottom.
                val stroke = 1.75.dp.toPx()
                val rim = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.95f),
                    0.22f to Color.White.copy(alpha = if (dark) 0.28f else 0.55f),
                    0.70f to Color.White.copy(alpha = if (dark) 0.14f else 0.35f),
                    1f to lerp(Color.White, tint, 0.35f).copy(alpha = if (dark) 0.75f else 0.85f),
                )
                val rimStroke = Stroke(stroke)
                val rimCorner = CornerRadius(16.dp.toPx() - stroke / 2)
                val edgeStroke = Stroke(0.75.dp.toPx())
                onDrawBehind {
                    drawRoundRect(body, cornerRadius = corner)
                    drawRoundRect(caustic, cornerRadius = corner)
                    drawRoundRect(
                        sheen,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height * 0.42f - inset),
                        cornerRadius = sheenCorner,
                    )
                    drawRoundRect(
                        rim,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = rimCorner,
                        style = rimStroke,
                    )
                    // Thin outer edge so the lens reads against light backgrounds too.
                    if (!dark) drawRoundRect(Color.Black.copy(alpha = 0.10f), cornerRadius = corner, style = edgeStroke)
                }
            }
    )
}

/**
 * Edits every habit's record for one [day]: single-target habits toggle, multi-target habits
 * use a compact stepper. Each change is applied immediately (and is undoable via the Snackbar).
 */
@Composable
fun DayLogDialog(
    day: LocalDate,
    habits: List<Habit>,
    counts: Map<Long, Int>,
    onSetCount: (Habit, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .liquidGlass(GlassShapes.Card, elevated = true, fillAlpha = 0.94f)
                .padding(20.dp)
        ) {
            Text(
                day.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "Tap to mark done, or adjust counts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            if (habits.isEmpty()) {
                Text("No habits yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(
                Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(habits, key = { it.id }) { habit ->
                    DayLogRow(habit, counts[habit.id] ?: 0) { onSetCount(habit, it) }
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Done", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DayLogRow(habit: Habit, count: Int, onSet: (Int) -> Unit) {
    val accent = colorFromHex(habit.colorHex)
    val done = count >= habit.targetCount
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(GlassShapes.Pill)
            .then(if (habit.targetCount == 1) Modifier.clickable { onSet(if (count > 0) 0 else 1) } else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(32.dp).clip(GlassShapes.Pill).background(accent),
        ) { Icon(iconFor(habit.iconName), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
        Text(
            habit.title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
        )
        if (habit.targetCount == 1) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(GlassShapes.Capsule)
                    .background(if (done) accent else Color.Transparent)
                    .border(1.5.dp, accent, GlassShapes.Capsule)
                    .semantics { contentDescription = if (done) "Done" else "Not done" },
            ) { if (done) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
        } else {
            GlassCircleButton(onClick = { onSet((count - 1).coerceAtLeast(0)) }, enabled = count > 0, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
            }
            Text(
                "$count/${habit.targetCount}",
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = if (done) accent else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            GlassCircleButton(onClick = { onSet(count + 1) }, enabled = count < 99, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
            }
        }
    }
}
