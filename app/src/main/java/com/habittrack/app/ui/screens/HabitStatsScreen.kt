package com.habittrack.app.ui.screens

import com.habittrack.app.data.rollingDay
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.components.SpringIconButton
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittrack.app.data.Frequency
import com.habittrack.app.data.Habit
import com.habittrack.app.data.HabitStats
import com.habittrack.app.ui.components.GlassActionPill
import com.habittrack.app.ui.components.colorFromHex
import com.habittrack.app.ui.theme.GlassPanel
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.LocalGlassDark
import com.habittrack.app.ui.theme.liquidGlass
import com.habittrack.app.ui.theme.tabular
import com.habittrack.app.viewmodel.HabitViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private const val BAR_PERIODS_DAILY = 14
private const val BAR_PERIODS_WEEKLY = 12

/**
 * Full-screen statistics for a single habit, on the shared aurora background.
 * Edit and Delete live in the top-bar glass pill; history cells are tappable to edit past days.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitStatsScreen(
    habitId: Long,
    viewModel: HabitViewModel,
    snackbarHost: @Composable () -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDayClick: (Habit, LocalDate, Int) -> Unit,
) {
    val statsFlow = remember(habitId) { viewModel.statsFor(habitId) }
    val stats by statsFlow.collectAsStateWithLifecycle(initialValue = null)
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = snackbarHost,
        topBar = {
            TopAppBar(
                title = {
                    Text(stats?.habit?.title ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    Box(
                        Modifier.padding(start = 8.dp).size(40.dp).liquidGlass(GlassShapes.Capsule),
                        contentAlignment = Alignment.Center,
                    ) {
                        SpringIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack,
                            tint = MaterialTheme.colorScheme.onSurface, pressNudge = (-3).dp)
                    }
                },
                actions = {
                    GlassActionPill {
                        SpringIconButton(Icons.Filled.Edit, "Edit habit", onEdit,
                            tint = MaterialTheme.colorScheme.onSurface, enabled = stats != null, pressTilt = -14f)
                        SpringIconButton(Icons.Filled.Delete, "Delete habit",
                            onClick = { stats?.habit?.let(viewModel::deleteHabit) },
                            tint = MaterialTheme.colorScheme.error, enabled = stats != null, pressTilt = 10f)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
    ) { padding ->
        val s = stats
        if (s == null) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val accent = colorFromHex(s.habit.colorHex)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "cycle") {
                val now by viewModel.minuteTicker.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis())
                val cycle = s.habit.rollingDay(now)
                Text(
                    "Started ${formatStartTime(s.habit.startedAtMillis)} · ${cycle.remainingLabel} until next day",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            item(key = "tiles") { StatTiles(s, accent) }
            item(key = "history") {
                HistoryGridPanel(s, accent) { day, count -> onDayClick(s.habit, day, count) }
            }
            item(key = "bars") { BarChartPanel(s, accent) }
        }
    }
}

@Composable
private fun StatTiles(s: HabitStats, accent: Color) {
    fun plural(n: Int, unit: String) = "$n $unit${if (n == 1) "" else "s"}"
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Completion rate", "${(s.completionRate * 100).roundToInt()}%",
                "${s.completedPeriods} ${s.unit}s completed", accent, Modifier.weight(1f))
            StatTile("Current streak", plural(s.currentStreak, s.unit), "in a row", accent, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Best streak", plural(s.bestStreak, s.unit), "all-time", accent, Modifier.weight(1f))
            StatTile("Total check-ins", "${s.totalCheckIns}",
                "since ${LocalDate.ofEpochDay(s.createdDay).shortDate()}", accent, Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, caption: String, accent: Color, modifier: Modifier) {
    GlassPanel(modifier, contentPadding = 12.dp) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = accent,
        )
        Text(caption, style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Check-ins per period (last 14 days, or last 12 weeks), with each bar scaled to its target. */
@Composable
private fun BarChartPanel(s: HabitStats, accent: Color) {
    val daily = s.habit.frequency == Frequency.DAILY
    val n = if (daily) BAR_PERIODS_DAILY else BAR_PERIODS_WEEKLY
    val step = if (daily) 1L else 7L
    val currentStart = s.periods.lastOrNull()?.start ?: s.today
    val byStart = s.periods.associateBy { it.start }
    val starts = (n - 1 downTo 0).map { currentStart - it * step }
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = if (LocalGlassDark.current) 0.10f else 0.06f)

    GlassPanel(Modifier.fillMaxWidth()) {
        Text(if (daily) "Last $n days" else "Last $n weeks", style = MaterialTheme.typography.titleMedium)
        Text("Check-ins vs. goal", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().height(132.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            starts.forEach { start ->
                val p = byStart[start]
                val count = p?.count ?: 0
                val target = p?.target ?: s.habit.targetCount
                val fraction = (count.toFloat() / target).coerceIn(0f, 1f)
                val label = if (daily) LocalDate.ofEpochDay(start).dayOfMonth.toString()
                else LocalDate.ofEpochDay(start).dayOfMonth.toString()
                val isCurrent = start == currentStart
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clearAndSetSemantics { contentDescription = "$label: $count of $target" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    // Track (full goal height) with the filled portion inside.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(GlassShapes.Capsule)
                            .background(if (p == null) Color.Transparent else track),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        if (fraction > 0f) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fraction)
                                    .clip(GlassShapes.Capsule)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(accent, accent.copy(alpha = if (count >= target) 0.85f else 0.45f))
                                        )
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = if (isCurrent) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Calendar heat map: one column per week (Mon at top), shaded by each day's progress.
 * Tapping a past or current day edits that day's record.
 */
@Composable
private fun HistoryGridPanel(s: HabitStats, accent: Color, onDayClick: (LocalDate, Int) -> Unit) {
    val todayDate = LocalDate.ofEpochDay(s.today)
    var displayedMonth by remember { mutableStateOf(java.time.YearMonth.from(todayDate)) }
    val currentMonth = java.time.YearMonth.from(todayDate)
    val muted = MaterialTheme.colorScheme.onSurface.copy(alpha = if (LocalGlassDark.current) 0.10f else 0.07f)
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current

    val firstOfMonth = displayedMonth.atDay(1)
    val startOffset = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val daysInMonth = displayedMonth.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
    val monthTitle = "${displayedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${displayedMonth.year}"

    GlassPanel(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("History", style = MaterialTheme.typography.titleMedium)
                Text(
                    "$monthTitle · tap a day to edit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    Modifier.size(30.dp).liquidGlassSurface(GlassShapes.Capsule, shadow = false),
                    contentAlignment = Alignment.Center,
                ) {
                    SpringIconButton(
                        Icons.AutoMirrored.Filled.ArrowBack, "Previous month",
                        onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                        tint = MaterialTheme.colorScheme.onSurface, iconSize = 15.dp, pressNudge = (-3).dp,
                    )
                }
                val canNext = displayedMonth < currentMonth
                Box(
                    Modifier.size(30.dp)
                        .then(if (canNext) Modifier.liquidGlassSurface(GlassShapes.Capsule, shadow = false) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    SpringIconButton(
                        Icons.AutoMirrored.Filled.ArrowForward, "Next month",
                        onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                        tint = MaterialTheme.colorScheme.onSurface, enabled = canNext,
                        iconSize = 15.dp, pressNudge = 3.dp,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            DayOfWeek.entries.forEach { dow ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (rowStart in 0 until totalCells step 7) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (col in 0 until 7) {
                        val cellIndex = rowStart + col
                        val dayNum = cellIndex - startOffset + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Spacer(Modifier.weight(1f).height(24.dp))
                        } else {
                            val date = displayedMonth.atDay(dayNum)
                            val day = date.toEpochDay()
                            val log = s.logsByDay[day]
                            val count = log?.count ?: 0
                            val target = log?.target ?: s.habit.targetCount
                            val future = day > s.today
                            val done = count > 0 && (s.habit.frequency == Frequency.WEEKLY || count >= target)
                            val bg = when {
                                future -> Color.Transparent
                                count <= 0 -> muted
                                done -> accent
                                else -> accent.copy(alpha = 0.25f + 0.5f * count / target)
                            }
                            val textColor = when {
                                future -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                done -> Color.White
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(24.dp)
                                    .then(
                                        if (day == s.today) Modifier.border(1.5.dp, accent, RoundedCornerShape(8.dp))
                                        else Modifier
                                    )
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .then(
                                        if (future) Modifier else Modifier
                                            .clickable(role = Role.Button) {
                                                haptics.tap()
                                                onDayClick(date, count)
                                            }
                                            .clearAndSetSemantics {
                                                contentDescription = "${date.shortDate()}: $count of $target. Tap to change."
                                                role = Role.Button
                                                onClick {
                                                    onDayClick(date, count)
                                                    true
                                                }
                                            }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    dayNum.toString(),
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    fontWeight = if (day == s.today || done) FontWeight.SemiBold else FontWeight.Normal,
                                    color = textColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LocalDate.shortDate(): String =
    "${month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} $dayOfMonth"
