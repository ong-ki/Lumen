package com.habittrack.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittrack.app.data.Frequency
import com.habittrack.app.data.Habit
import com.habittrack.app.data.HabitStats
import com.habittrack.app.data.computeGoalOrMilestoneProgress
import com.habittrack.app.data.startEpochDay
import com.habittrack.app.ui.components.AppleEmoji
import com.habittrack.app.ui.components.LocalLumenHaptics
import com.habittrack.app.ui.components.LumenConfirmDialog
import com.habittrack.app.ui.components.SpringIconButton
import com.habittrack.app.ui.components.StartDateTimeDialog
import com.habittrack.app.ui.components.colorFromHex
import com.habittrack.app.ui.components.formatDateTimeWithSeconds
import com.habittrack.app.ui.components.pressBounce
import com.habittrack.app.ui.components.rememberScrollBackAction
import com.habittrack.app.ui.theme.GlassPanel
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.LocalGlassDark
import com.habittrack.app.ui.theme.glassRim
import com.habittrack.app.ui.theme.liquidGlass
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.theme.tabular
import com.habittrack.app.viewmodel.HabitViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val WEEKDAY_LABELS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val RESET_CORAL = Color(0xFFE54858)

/**
 * Focused, uncluttered Habit Detail screen featuring a 3-part layout:
 * 1. Hero full-month Sun–Sat calendar card with anchored full-width Reset Timer CTA
 * 2. Compact Start-Time bar with quick Edit start action
 * 3. Side-by-side Current Streak & Best Streak cards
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
    val haptics = LocalLumenHaptics.current
    var showStartPicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    BackHandler(onBack = onBack)
    // Registered after BackHandler(onBack): intercepts when scrolled down, falls through when at top.
    val handleBack = rememberScrollBackAction(listState) {
        haptics.tap()
        onBack()
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = snackbarHost,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        stats?.habit?.let { h ->
                            AppleEmoji(emojiKey = h.iconName, size = 24.dp)
                        }
                        Text(
                            text = stats?.habit?.title ?: "",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    SpringIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = handleBack,
                        tint = MaterialTheme.colorScheme.onSurface,
                        pressNudge = (-3).dp,
                    )
                },
                actions = {
                    SpringIconButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = "Edit habit",
                        onClick = {
                            haptics.tap()
                            onEdit()
                        },
                        tint = MaterialTheme.colorScheme.onSurface,
                        enabled = stats != null,
                        pressTilt = -12f,
                    )
                    SpringIconButton(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete habit",
                        onClick = {
                            haptics.tap()
                            showDeleteConfirm = true
                        },
                        tint = MaterialTheme.colorScheme.error,
                        enabled = stats != null,
                        pressTilt = 10f,
                    )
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
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Part 1: Hero Full-Month Calendar + Reset Timer CTA Card
            item(key = "hero-calendar") {
                HeroCalendarCard(
                    s = s,
                    accent = accent,
                    onDayClick = { day, count -> onDayClick(s.habit, day, count) },
                    onResetClick = {
                        haptics.tap()
                        showResetConfirm = true
                    },
                )
            }

            // Part 2: Compact Start-Time Bar (Single Slim Row)
            item(key = "start-time-bar") {
                val editPress = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Started",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatDateTimeWithSeconds(s.effectiveStartedAtMillis),
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .pressBounce(editPress, 0.92f)
                            .liquidGlassSurface(GlassShapes.Capsule, tint = accent, shadow = false)
                            .clickable(editPress, null) {
                                haptics.tap()
                                showStartPicker = true
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "Edit start",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                        )
                    }
                }
            }

            // Part 3: Essential 2-Card Streak Row (Current Streak & Best Streak)
            item(key = "streaks") {
                StreakRow(s = s, accent = accent)
            }
        }

        if (showStartPicker) {
            StartDateTimeDialog(
                initialMillis = s.habit.startedAtMillis,
                accent = accent,
                onDismiss = { showStartPicker = false },
                onConfirm = { newMillis ->
                    showStartPicker = false
                    viewModel.updateStartTime(s.habit, newMillis)
                },
            )
        }

        if (showResetConfirm) {
            LumenConfirmDialog(
                title = "Reset Timer",
                message = "Reset timer to 0s? This will set the start time to now and clear the current streak.",
                confirmLabel = "Reset",
                confirmColor = RESET_CORAL,
                onDismiss = { showResetConfirm = false },
                onConfirm = {
                    haptics.heavy()
                    showResetConfirm = false
                    viewModel.resetTimer(s.habit)
                },
            )
        }

        if (showDeleteConfirm) {
            LumenConfirmDialog(
                title = "Delete Habit",
                message = "Delete \"${s.habit.title}\" and all of its history? You can still undo right after deleting.",
                confirmLabel = "Delete",
                confirmColor = MaterialTheme.colorScheme.error,
                onDismiss = { showDeleteConfirm = false },
                onConfirm = {
                    haptics.heavy()
                    showDeleteConfirm = false
                    viewModel.deleteHabit(s.habit)
                },
            )
        }
    }
}

/**
 * Top Hero Card: 24.dp-radius HyperOS 4 Liquid Glass container housing a full 6-row Sun–Sat
 * calendar matrix with leading/trailing overflow days, start-anchor highlight, tap-to-edit
 * History sync, and a prominent full-width coral-red Reset Timer pill button.
 */
@Composable
private fun HeroCalendarCard(
    s: HabitStats,
    accent: Color,
    onDayClick: (LocalDate, Int) -> Unit,
    onResetClick: () -> Unit,
) {
    val todayDate = LocalDate.ofEpochDay(s.today)
    var displayedMonth by remember { mutableStateOf(YearMonth.from(todayDate)) }
    val currentMonth = YearMonth.from(todayDate)
    val anchorEpochDay = remember(s.effectiveStartedAtMillis) { startEpochDay(s.effectiveStartedAtMillis) }
    val dark = LocalGlassDark.current
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalLumenHaptics.current

    val firstOfMonth = displayedMonth.atDay(1)
    val startOffset = firstOfMonth.dayOfWeek.value % 7
    val gridStart = firstOfMonth.minusDays(startOffset.toLong())
    val monthTitle = "${displayedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${displayedMonth.year}"

    val cardShape = RoundedCornerShape(24.dp)
    val cellShape = RoundedCornerShape(12.dp)
    val resetPress = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cardShape)
            .padding(20.dp),
    ) {
        // Month Header: <  December 2026  >
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .liquidGlassSurface(CircleShape, shadow = false),
                contentAlignment = Alignment.Center,
            ) {
                SpringIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous month",
                    onClick = {
                        haptics.tap()
                        displayedMonth = displayedMonth.minusMonths(1)
                    },
                    tint = scheme.onSurface,
                    iconSize = 20.dp,
                    pressNudge = (-3).dp,
                )
            }

            Text(
                text = monthTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 1,
            )

            val canNext = displayedMonth < currentMonth
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .then(if (canNext) Modifier.liquidGlassSurface(CircleShape, shadow = false) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                SpringIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next month",
                    onClick = {
                        haptics.tap()
                        displayedMonth = displayedMonth.plusMonths(1)
                    },
                    tint = scheme.onSurface,
                    enabled = canNext,
                    iconSize = 20.dp,
                    pressNudge = 3.dp,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // 7-Column Weekday Header: Sun Mon Tue Wed Thu Fri Sat
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            WEEKDAY_LABELS.forEach { dayName ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = dayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Full 6-Row (42-cell) Calendar Matrix including dimmed overflow days
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until 6) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (col in 0 until 7) {
                        val date = gridStart.plusDays((row * 7 + col).toLong())
                        val isCurrentMonth = date.month == displayedMonth.month && date.year == displayedMonth.year
                        val day = date.toEpochDay()
                        val log = s.logsByDay[day]
                        val count = log?.count ?: 0
                        val target = log?.target ?: s.habit.targetCount
                        val future = day > s.today
                        val isToday = day == s.today
                        val isAnchor = day == anchorEpochDay
                        val done = count > 0 && (s.habit.frequency == Frequency.WEEKLY || count >= target)

                        val bg = when {
                            future -> Color.Transparent
                            isAnchor && done -> accent
                            isAnchor -> accent.copy(alpha = if (dark) 0.28f else 0.20f)
                            done -> accent.copy(alpha = if (dark) 0.84f else 0.88f)
                            count > 0 -> accent.copy(alpha = 0.25f + 0.45f * (count.toFloat() / target.coerceAtLeast(1)))
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            future -> scheme.onSurface.copy(alpha = 0.28f)
                            done -> Color.White
                            isAnchor -> accent
                            else -> scheme.onSurface
                        }
                        val cellAlpha = if (isCurrentMonth) 1f else 0.32f

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .alpha(cellAlpha)
                                .then(
                                    when {
                                        isToday -> Modifier.border(
                                            1.4.dp,
                                            if (done) Color.White.copy(alpha = 0.7f) else accent.copy(alpha = 0.85f),
                                            cellShape,
                                        )
                                        isAnchor && !done -> Modifier.border(
                                            1.2.dp,
                                            accent.copy(alpha = 0.75f),
                                            cellShape,
                                        )
                                        else -> Modifier
                                    }
                                )
                                .clip(cellShape)
                                .background(bg)
                                .then(
                                    if (future) Modifier
                                    else Modifier
                                        .clickable(role = Role.Button) {
                                            haptics.tap()
                                            onDayClick(date, count)
                                        }
                                        .clearAndSetSemantics {
                                            val anchorTag = if (isAnchor) " Start date." else ""
                                            contentDescription = "${date.shortDate()}: $count of $target.$anchorTag Tap to toggle."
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
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                                fontSize = 13.5.sp,
                                fontWeight = if (isToday || done || isAnchor) FontWeight.SemiBold else FontWeight.Normal,
                                color = textColor,
                            )
                            if (isAnchor && !future) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = null,
                                    tint = if (done) Color.White.copy(alpha = 0.92f) else accent,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 3.dp, end = 3.dp)
                                        .size(9.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Full-Width Reset Timer Pill CTA anchored inside bottom of the calendar card
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .pressBounce(resetPress, 0.96f)
                .clip(CircleShape)
                .background(RESET_CORAL)
                .clickable(
                    interactionSource = resetPress,
                    indication = ripple(color = Color.White),
                    role = Role.Button,
                    onClickLabel = "Reset Timer",
                    onClick = onResetClick,
                ),
        ) {
            Text(
                text = "Reset Timer",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun StreakRow(s: HabitStats, accent: Color) {
    fun plural(n: Int, unit: String) = "$n $unit${if (n == 1) "" else "s"}"
    val goalProgress = remember(s.effectiveStartedAtMillis, s.habit.goalDays, s.today) {
        computeGoalOrMilestoneProgress(s.effectiveStartedAtMillis, s.habit.goalDays, System.currentTimeMillis())
    }
    val currentCaption = when {
        goalProgress.isAchieved -> "Goal achieved ✓"
        s.habit.goalDays != null && s.habit.goalDays > 0 -> "${goalProgress.percentLabel} of ${s.habit.goalDays}d goal"
        else -> "${goalProgress.percentLabel} of ${goalProgress.label.lowercase(Locale.US)}"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StreakTile(
            label = "Current streak",
            value = plural(s.currentStreak, s.unit),
            caption = currentCaption,
            accent = accent,
            modifier = Modifier.weight(1f),
        )
        StreakTile(
            label = "Best streak",
            value = plural(s.bestStreak, s.unit),
            caption = "all-time record",
            accent = accent,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StreakTile(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier,
) {
    GlassPanel(modifier, contentPadding = 16.dp) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun LocalDate.shortDate(): String =
    "${month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} $dayOfMonth"
