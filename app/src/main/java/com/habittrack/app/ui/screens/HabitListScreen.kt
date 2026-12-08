package com.habittrack.app.ui.screens

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import com.habittrack.app.data.DEFAULT_REMINDER_PHRASES
import com.habittrack.app.data.reminderPhraseFor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material.icons.filled.Close
import com.habittrack.app.data.ReminderFontStyle
import com.habittrack.app.data.ReminderTextSize
import com.habittrack.app.ui.components.ReminderPalette
import com.habittrack.app.ui.components.fontFamily
import com.habittrack.app.ui.components.fontStyle
import com.habittrack.app.ui.components.reminderTextColor
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding

import com.habittrack.app.data.DayProgress
import com.habittrack.app.data.goalProgress
import com.habittrack.app.data.nextPillCount
import com.habittrack.app.data.progressOn

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.habittrack.app.ui.theme.GlassPanel
import com.habittrack.app.ui.theme.glassRim
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.components.pressBounce
import com.habittrack.app.ui.components.SpringIconButton
import com.habittrack.app.ui.components.AnimatedHabitIcon
import androidx.compose.foundation.background
import com.habittrack.app.ui.components.popOnChange
import androidx.compose.runtime.key
import com.habittrack.app.ui.components.DayPoint
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.habittrack.app.ui.components.HeaderIcon
import com.habittrack.app.viewmodel.HabitUiState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.habittrack.app.ui.components.SeaFoam
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import com.habittrack.app.ui.components.AllDoneGreen
import com.habittrack.app.ui.components.CenteredHeader
import com.habittrack.app.ui.components.HeaderIcon
import com.habittrack.app.ui.components.HorizonScene
import com.habittrack.app.ui.components.WaveBand
import androidx.activity.compose.BackHandler
import androidx.compose.material3.TopAppBar
import com.habittrack.app.data.TimeOfDay
import com.habittrack.app.data.computeDayLevels
import com.habittrack.app.ui.components.AppTab
import com.habittrack.app.ui.components.DayLogDialog
import com.habittrack.app.ui.components.WeekStrip
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habittrack.app.data.GraphStyle
import com.habittrack.app.data.Habit
import com.habittrack.app.data.HabitLog
import com.habittrack.app.data.ThemeMode
import com.habittrack.app.data.createdEpochDay
import com.habittrack.app.ui.components.CelebrationOverlay
import com.habittrack.app.ui.components.CelebrationTrigger
import com.habittrack.app.ui.components.DayCountDialog
import androidx.compose.ui.platform.LocalView
import com.habittrack.app.ui.components.DayStrip
import com.habittrack.app.ui.components.GlassSnackbarHost
import com.habittrack.app.ui.components.colorFromHex
import com.habittrack.app.ui.theme.AuroraBackground
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.liquidGlass
import com.habittrack.app.ui.theme.tabular
import com.habittrack.app.viewmodel.HabitEvent
import com.habittrack.app.viewmodel.HabitFilter
import com.habittrack.app.viewmodel.HabitViewModel
import java.time.LocalDate
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Sheet state: null = closed, NEW_HABIT = creating, otherwise the id being edited. */
private const val NEW_HABIT = 0L

/** A pending quick-adjust of one day's count on a multi-target habit. */
private data class DayEditRequest(val habitId: Long, val day: LocalDate, val count: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitListScreen(viewModel: HabitViewModel = viewModel(factory = HabitViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Keyed to the process: after process death these start fresh (always on Today).
    var editingId by rememberSaveable(com.habittrack.app.ui.NavSession.processToken) { mutableStateOf<Long?>(null) }
    var statsId by rememberSaveable(com.habittrack.app.ui.NavSession.processToken) { mutableStateOf<Long?>(null) }
    var dayEdit by remember { mutableStateOf<DayEditRequest?>(null) }
    var tab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
    var dayLogDate by remember { mutableStateOf<LocalDate?>(null) }
    val allLogs by viewModel.allLogs.collectAsStateWithLifecycle()
    val dayLevels = remember(state.allHabits, allLogs, state.today) {
        computeDayLevels(state.allHabits, allLogs, state.today.toEpochDay())
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            // Only deletions get a snackbar (with Undo); check-ins, day toggles, resets and
            // creates/edits apply silently with their haptics.
            if (event !is HabitEvent.Deleted) return@collect
            // A newer deletion replaces any snackbar still on screen.
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undo(event)
        }
    }

    // Full-screen celebration whenever a habit becomes completed.
    var celebration by remember { mutableStateOf<CelebrationTrigger?>(null) }
    val view = LocalView.current
    LaunchedEffect(viewModel) {
        var nextId = 0L
        viewModel.celebrations.collect { hex ->
            haptics.success()
            celebration = CelebrationTrigger(++nextId, colorFromHex(hex))
        }
    }

    // The date may have changed while the app was in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshDay() }

    /** Single-target habits toggle; multi-target habits open the quick-adjust dialog. */
    val onDayClick: (Habit, LocalDate, Int) -> Unit = { habit, day, count ->
        // Every pill cycles 0 → 1 → … → target → 0 (future days are ignored by the ViewModel).
        if (!day.isAfter(state.today)) viewModel.setDayCount(habit, day.toEpochDay(), nextPillCount(count, habit.targetCount))
    }

    /** Date under the strip's lens while the user drags it; null = today. */
    var previewDate by remember { mutableStateOf<LocalDate?>(null) }
    // selectedDate is the single source of truth for phrase, tabs, cards and graphs.
    val selectedDate = previewDate ?: state.today
    val logsByHabit = remember(allLogs) {
        allLogs.groupBy { it.habitId }.mapValues { (_, l) -> l.associateBy { it.epochDay } }
    }
    val progressById = remember(selectedDate, logsByHabit, state.allHabits) {
        val epoch = selectedDate.toEpochDay()
        state.allHabits.associate { it.id to progressOn(it, logsByHabit[it.id].orEmpty(), epoch) }
    }
    val visibleForDate = remember(state.allHabits, state.filter, progressById) {
        state.allHabits.filter { h ->
            val done = progressById[h.id]?.done == true
            when (state.filter) {
                HabitFilter.ALL -> true
                HabitFilter.PENDING -> !done
                HabitFilter.COMPLETED -> done
            }
        }
    }
    // Local copy of the list that is mutated live while dragging, then persisted on drop.
    var displayed by remember { mutableStateOf(visibleForDate) }
    var isDragging by remember { mutableStateOf(false) }
    LaunchedEffect(visibleForDate) {
        if (!isDragging) displayed = visibleForDate
    }

    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        displayed = displayed.toMutableList().apply {
            val fromIdx = indexOfFirst { it.id == from.key }
            val toIdx = indexOfFirst { it.id == to.key }
            if (fromIdx >= 0 && toIdx >= 0) add(toIdx, removeAt(fromIdx))
        }
        haptics.tap()
    }

    var showSettings by rememberSaveable(com.habittrack.app.ui.NavSession.processToken) { mutableStateOf(false) }
    // Leaving the app (not rotating / theme change / permission prompt) returns to Today.
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP &&
                activity?.isChangingConfigurations != true &&
                !com.habittrack.app.ui.NavSession.permissionPromptActive
            ) {
                editingId = null
                statsId = null
                showSettings = false
                dayEdit = null
                dayLogDate = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var scrollToTodayTrigger by remember { mutableIntStateOf(0) }
    AuroraBackground {
        val openStatsId = statsId
        if (openStatsId != null) {
            // Close stats if the habit is gone (e.g. deleted from the stats screen).
            if (!state.isLoading && state.allHabits.none { it.id == openStatsId }) {
                statsId = null
            } else {
                HabitStatsScreen(
                    habitId = openStatsId,
                    viewModel = viewModel,
                    snackbarHost = { GlassSnackbarHost(snackbarHostState) },
                    onBack = { statsId = null },
                    onEdit = { editingId = openStatsId },
                    onDayClick = onDayClick,
                )
            }
        } else if (showSettings) {
            BackHandler { showSettings = false }
            SettingsScreen(state = state, viewModel = viewModel, onBack = { showSettings = false })
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                snackbarHost = { GlassSnackbarHost(snackbarHostState) },
            ) { padding ->
                when (tab) {
                    AppTab.TODAY -> Column(
                        Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())
                            .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Horizontal))
                    ) {
                        // Each day starts on a fresh phrase; each tap advances to the next one.
                        var phraseShift by rememberSaveable { mutableIntStateOf(0) }
                        val customMessages by viewModel.customReminderMessages.collectAsStateWithLifecycle()
                        val reminderFont by viewModel.reminderFontStyle.collectAsStateWithLifecycle()
                        val reminderArgb by viewModel.reminderTextColorHex.collectAsStateWithLifecycle()
                        val reminderSize by viewModel.reminderTextSize.collectAsStateWithLifecycle()
                        val activePhrases = customMessages.ifEmpty { DEFAULT_REMINDER_PHRASES }
                        val phrase = reminderPhraseFor(activePhrases, selectedDate.toEpochDay(), phraseShift)
                        CenteredHeader(
                            phrase,
                            titleFontFamily = reminderFont.fontFamily,
                            titleFontStyle = reminderFont.fontStyle,
                            titleColor = reminderTextColor(reminderArgb),
                            titleFontSize = reminderSize.sizeSp.sp,
                            titleClickLabel = "Next phrase and jump to today",
                            onTitleClick = {
                                haptics.tick()
                                phraseShift++
                                // Still jumps back to the real current date, centred in the strip.
                                viewModel.refreshDay()
                                scrollToTodayTrigger++
                            },
                            leading = {
                                ThemeSwitcherMenu(themeMode = state.themeMode, onTheme = viewModel::setThemeMode)
                            },
                            trailing = {
                                HeaderIcon(Icons.Filled.Add, "New habit", spinOnTap = 90f) {
                                    haptics.tap()
                                    editingId = NEW_HABIT
                                }
                                HeaderIcon(Icons.Filled.Settings, "Settings", spinOnTap = 120f) { haptics.tap(); showSettings = true }
                            },
                        )
                        val cardDays = remember(selectedDate) { (4 downTo 0).map { selectedDate.minusDays(it.toLong()) } }
                        // Completed days per habit, from the logs, so toggles re-weight colours at once.
                        val completedDays = remember(logsByHabit, state.allHabits) {
                            state.allHabits.associate { h ->
                                h.id to (logsByHabit[h.id]?.values?.count { isDoneLog(h, it) } ?: 0)
                            }
                        }
                        val allCount = state.allHabits.size
                        val doneCount = state.allHabits.count { progressById[it.id]?.done == true }
                        val todoCount = allCount - doneCount
                        Box(Modifier.fillMaxSize()) {
                            Column(Modifier.fillMaxSize()) {
                        // Strip, graph and tabs scroll with the cards, so landscape and small
                        // screens can always reach every habit.
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 28.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                                item(key = "today-header") {
                                    Column(Modifier.padding(bottom = 2.dp)) {
                        // Drawn above the graph so the lens and its soft shadow float over the
                        // graph's feathered top instead of being covered by it.
                        Box(Modifier.zIndex(1f)) {
                            WeekStrip(
                                today = state.today,
                                levels = dayLevels,
                                scrollToTodayTrigger = scrollToTodayTrigger,
                                onCenteredDateChange = { previewDate = it.takeIf { d -> d != state.today } },
                            ) { dayLogDate = it }
                        }
                                Box {
                                HorizonBand(
                                    slot = TimeOfDay.ALL_DAY,
                                    habits = state.allHabits,
                                    doneDays = completedDays,
                                    waveSpeed = state.waveSpeed,
                                    graphStyle = state.graphStyle,
                                    history = remember(selectedDate, logsByHabit, state.allHabits, state.today, completedDays) {
                                        buildHistory(state.allHabits, logsByHabit, selectedDate, state.today, completedDays)
                                    },
                                    // Slight overlap so the graph flows up beneath the lens.
                                    modifier = Modifier.fillMaxWidth().height(176.dp),
                                    onGraphStyleChange = viewModel::setGraphStyle,
                                )
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = previewDate != null,
                                    enter = androidx.compose.animation.fadeIn(),
                                    exit = androidx.compose.animation.fadeOut(),
                                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                                ) {
                                    val shown = previewDate ?: state.today
                                    Text(
                                        shown.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d")) +
                                            if (shown.isAfter(state.today)) " · upcoming" else " · $doneCount of $allCount done",
                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .clip(GlassShapes.Capsule)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                                }
                                Box(Modifier.zIndex(1f)) { StatusFilterRow(
                                    selected = state.filter,
                                    allCount = allCount,
                                    todoCount = todoCount,
                                    doneCount = doneCount,
                                    onSelect = viewModel::setFilter,
                                ) }
                                    }
                                }
                                if (state.isLoading) {
                                    item(key = "loading") {
                                        Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
                                    }
                                } else if (state.allHabits.isEmpty()) {
                                    item(key = "no-habits") {
                                        EmptyState(
                                            title = "No habits yet",
                                            body = "Tap + at the top right to create your first habit.",
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        )
                                    }
                                } else
                                if (displayed.isEmpty()) {
                                    item(key = "filter-empty") {
                                        val label = when (state.filter) {
                                            HabitFilter.ALL -> "habits"
                                            HabitFilter.PENDING -> "to-do habits"
                                            HabitFilter.COMPLETED -> "completed habits"
                                        }
                                        EmptyState(
                                            title = "Nothing here",
                                            body = "No $label right now.",
                                        )
                                    }
                                }
                                items(displayed, key = { it.id }, contentType = { "habit" }) { habit ->
                                    ReorderableItem(reorderState, key = habit.id, modifier = Modifier.padding(horizontal = 16.dp), enabled = state.canReorder) { dragging ->
                                        SwipeToDeleteContainer(onDelete = { viewModel.deleteHabit(habit) }) {
                                            HabitRow(
                                                habit = habit,
                                                shoreline = habit.id == displayed.firstOrNull()?.id,
                                                progress = progressById[habit.id] ?: DayProgress(0, habit.targetCount),
                                                days = cardDays,
                                                today = state.today,
                                                logs = logsByHabit[habit.id].orEmpty(),
                                                onDayClick = { day, count -> onDayClick(habit, day, count) },
                                                doneDays = state.doneDays[habit.id] ?: 0,
                                                isNew = habit.createdEpochDay() == state.today.toEpochDay() &&
                                                    habit.currentCount == 0 && (state.doneDays[habit.id] ?: 0) == 0,
                                                lifted = dragging,
                                                onClick = { statsId = habit.id },
                                                onProgress = {
                                                    // Completion itself plays success() via the celebration stream.
                                                    haptics.tap()
                                                    if (habit.isCompleted) viewModel.resetProgress(habit)
                                                    else viewModel.incrementProgress(habit)
                                                },
                                                dragModifier = if (state.canReorder) {
                                                    Modifier.longPressDraggableHandle(
                                                        onDragStarted = {
                                                            isDragging = true
                                                            haptics.heavy()
                                                        },
                                                        onDragStopped = {
                                                            isDragging = false
                                                            viewModel.reorder(displayed.map { it.id })
                                                        },
                                                    )
                                                } else Modifier,
                                            )
                                        }
                                    }
                                }
                        }
                            }
                        }
                    }
                }
            }
        }

        editingId?.let { id ->
            val habit = if (id == NEW_HABIT) null else state.allHabits.find { it.id == id }
            // If the habit being edited vanished (e.g. deleted), close the sheet.
            if (id != NEW_HABIT && habit == null) {
                editingId = null
                return@let
            }
            HabitEditorSheet(
                habit = habit,
                onDismiss = { editingId = null },
                onSave = { viewModel.saveHabit(it); editingId = null },
                onDelete = { viewModel.deleteHabit(it); editingId = null },
            )
        }

        // Drawn last, above both screens; it has no pointer input so touches pass through.
        CelebrationOverlay(celebration)
    }

    dayLogDate?.let { date ->
        val epoch = date.toEpochDay()
        DayLogDialog(
            day = date,
            habits = state.allHabits,
            counts = allLogs.filter { it.epochDay == epoch }.associate { it.habitId to it.count },
            onSetCount = { habit, count -> viewModel.setDayCount(habit, epoch, count) },
            onDismiss = { dayLogDate = null },
        )
    }

    dayEdit?.let { req ->
        val habit = state.allHabits.find { it.id == req.habitId }
        if (habit == null) {
            dayEdit = null
            return@let
        }
        DayCountDialog(
            habitTitle = habit.title,
            day = req.day,
            initialCount = req.count,
            target = habit.targetCount,
            accent = colorFromHex(habit.colorHex),
            onDismiss = { dayEdit = null },
            onConfirm = { count ->
                viewModel.setDayCount(habit, req.day.toEpochDay(), count)
                dayEdit = null
            },
        )
    }
}

/**
 * Full-bleed wave scene drawn on the page background, so it blends into the date strip above
 * and the time-of-day row below. The tint follows the selected slot.
 */
@Composable
private fun HorizonBand(
    slot: TimeOfDay,
    habits: List<Habit>,
    doneDays: Map<Long, Int>,
    waveSpeed: Float,
    graphStyle: GraphStyle,
    history: List<DayPoint>,
    modifier: Modifier = Modifier,
    onGraphStyleChange: (GraphStyle) -> Unit = {},
) {
    // Horizontal swipe cycles styles (wrapping). Only a clearly horizontal drag is claimed, so
    // vertical list scrolling and the date strip above keep their own gestures.
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    val scope = rememberCoroutineScope()
    val drag = remember { androidx.compose.animation.core.Animatable(0f) }
    var pillVisible by remember { mutableStateOf(false) }
    var lastSwitch by remember { mutableIntStateOf(0) }
    LaunchedEffect(lastSwitch) {
        if (lastSwitch > 0) { kotlinx.coroutines.delay(1200); pillVisible = false }
    }
    val pillAlpha by animateFloatAsState(if (pillVisible) 1f else 0f, tween(if (pillVisible) 160 else 420), label = "stylePill")
    val swipe = Modifier.pointerInput(graphStyle) {
        val threshold = 56.dp.toPx()
        detectHorizontalDragGestures(
            onDragStart = { pillVisible = true },
            onDragEnd = {
                val d = drag.value
                if (kotlin.math.abs(d) > threshold) {
                    val n = GraphStyle.entries.size
                    val next = GraphStyle.entries[Math.floorMod(graphStyle.ordinal + if (d < 0) 1 else -1, n)]
                    onGraphStyleChange(next)
                    haptics.tick()
                }
                lastSwitch++
                scope.launch { drag.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 300f)) }
            },
            onDragCancel = { lastSwitch++; scope.launch { drag.animateTo(0f) } },
        ) { change, amount ->
            change.consume()
            scope.launch { drag.snapTo(drag.value + amount) }
        }
    }
    Box(swipe) {
    HorizonBandArt(slot, habits, doneDays, waveSpeed, graphStyle, history,
        modifier.graphicsLayer {
            translationX = drag.value * 0.35f
            alpha = 1f - (kotlin.math.abs(drag.value) / size.width.coerceAtLeast(1f)).coerceAtMost(0.4f)
        })
    if (pillAlpha > 0.01f) {
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                .graphicsLayer { alpha = pillAlpha }
                .liquidGlassSurface(GlassShapes.Capsule, shadow = false)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(graphStyle.label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            Spacer(Modifier.width(8.dp))
            GraphStyle.entries.forEach { st ->
                Box(Modifier.padding(horizontal = 2.dp).size(4.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (st == graphStyle) 0.85f else 0.25f)))
            }
        }
    }
    }
}

@Composable
private fun HorizonBandArt(
    slot: TimeOfDay,
    habits: List<Habit>,
    doneDays: Map<Long, Int>,
    waveSpeed: Float,
    graphStyle: GraphStyle,
    history: List<DayPoint>,
    modifier: Modifier = Modifier,
) {
    // Colour prominence follows completed days: share of the mesh ∝ done days (with a small
    // floor so no habit vanishes), and strength relative to the most-completed habit.
    val maxDone = habits.maxOfOrNull { doneDays[it.id] ?: 0 }?.coerceAtLeast(1) ?: 1
    val rawShares = habits.map { (doneDays[it.id] ?: 0).coerceAtLeast(1).toFloat() }
    val minShare = if (habits.isEmpty()) 0f else 0.35f / habits.size
    val floored = rawShares.sum().let { sum -> rawShares.map { maxOf(it / sum, minShare) } }
    val shares = floored.sum().let { sum -> floored.map { it / sum } }
    val weighted = habits.mapIndexed { i, habit ->
        key(habit.id) {
            val share by animateFloatAsState(shares[i], tween(700, easing = FastOutSlowInEasing), label = "bandShare")
            val weight by animateFloatAsState(
                ((doneDays[habit.id] ?: 0).toFloat() / maxDone).coerceIn(0.2f, 1f),
                tween(700, easing = FastOutSlowInEasing),
                label = "bandWeight",
            )
            WaveBand(color = colorFromHex(habit.colorHex), weight = weight, share = share) to shares[i]
        }
    }
    // Dominant habit in the bold centre of the bundle, the rest alternating outward.
    val sorted = weighted.sortedByDescending { it.second }.map { it.first }
    val bands = ArrayDeque<WaveBand>().apply {
        sorted.forEachIndexed { i, b -> if (i % 2 == 0) addLast(b) else addFirst(b) }
    }.toList()
    HorizonScene(
        background = MaterialTheme.colorScheme.background,
        // Measure taller by the bleed on each side, but report the original size so the
        // surrounding layout is unchanged; the extra art draws behind the neighbours.
        modifier = modifier.layout { measurable, constraints ->
            val b = HorizonBleed.roundToPx()
            val h = constraints.maxHeight
            val placeable = measurable.measure(constraints.copy(minHeight = h + 2 * b, maxHeight = h + 2 * b))
            layout(placeable.width, h) { placeable.place(0, -b) }
        },
        seed = slot.ordinal,
        bands = bands,
        waveSpeed = waveSpeed,
        graphStyle = graphStyle,
        history = history,
        ink = MaterialTheme.colorScheme.onSurface,
        accent = MaterialTheme.colorScheme.primary,
        bleed = HorizonBleed,
    )
}

/** How far the graph art reaches up behind the date strip and down behind the filter tabs. */
private val HorizonBleed = 40.dp

/**
 * Per-day completion for the data graphs: the [days] days ending on [selected], oldest first.
 * A habit counts toward a day once it exists (created, or first logged, on/before that day); it
 * is done when its log reaches the target (any check-in for weekly habits).
 */
private fun buildHistory(
    habits: List<Habit>,
    logsByHabit: Map<Long, Map<Long, HabitLog>>,
    selected: LocalDate,
    today: LocalDate,
    completedDays: Map<Long, Int>,
    days: Int = 42,
): List<DayPoint> {
    val totalDone = completedDays.values.sum().coerceAtLeast(1)
    val starts = habits.associate { h ->
        h.id to minOf(h.createdEpochDay(), logsByHabit[h.id]?.keys?.minOrNull() ?: Long.MAX_VALUE)
    }
    val colors = habits.associate { it.id to colorFromHex(it.colorHex) }
    val todayEpoch = today.toEpochDay()
    return (days - 1 downTo 0).map { back ->
        val date = selected.minusDays(back.toLong())
        val epoch = date.toEpochDay()
        val existing = habits.filter { (starts[it.id] ?: Long.MAX_VALUE) <= epoch }
        val done = existing.filter { h ->
            val log = logsByHabit[h.id]?.get(epoch) ?: return@filter false
            isDoneLog(h, log)
        }.sortedByDescending { completedDays[it.id] ?: 0 } // dominant habit first (base of bars)
        DayPoint(
            date = date,
            done = done.size,
            total = existing.size,
            doneColors = done.map { colors.getValue(it.id) },
            future = epoch > todayEpoch,
            doneWeights = done.map { (completedDays[it.id] ?: 0).coerceAtLeast(1).toFloat() / totalDone },
        )
    }
}

@Composable
private fun StatusFilterRow(
    selected: HabitFilter,
    allCount: Int,
    todoCount: Int,
    doneCount: Int,
    onSelect: (HabitFilter) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    val items = listOf(
        Triple(HabitFilter.ALL, "All", allCount),
        Triple(HabitFilter.PENDING, "Focus", todoCount),
        Triple(HabitFilter.COMPLETED, "Achieved", doneCount),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (filter, label, count) ->
            val active = filter == selected
            val textColor by animateColorAsState(
                if (active) scheme.primary else scheme.onSurfaceVariant,
                tween(200),
                label = "filterText",
            )
            val underline by animateColorAsState(
                if (active) scheme.primary else Color.Transparent,
                tween(200),
                label = "filterUnderline",
            )
            // Text-only tab: no background at rest; the ripple only shows on press.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    // Strictly text-only: no ripple/pill behind any tab.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                    ) {
                        if (!active) haptics.tap()
                        onSelect(filter)
                    }
                    .semantics {
                        this.selected = active
                        contentDescription = "$label, $count ${if (count == 1) "habit" else "habits"}"
                    },
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 14.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(18.dp)
                        .height(2.5.dp)
                        .clip(GlassShapes.Capsule)
                        .background(underline)
                )
            }
        }
    }
}

/** Full-screen settings with a back arrow to Today. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(state: HabitUiState, viewModel: HabitViewModel, onBack: () -> Unit) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    SpringIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back to Today", onBack,
                        tint = MaterialTheme.colorScheme.onSurface, pressNudge = (-3).dp)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        val scheme = MaterialTheme.colorScheme
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Daily Reminder
            DailyReminderPanel(viewModel)
            // 2. Appearance: theme + graph motion
            GlassPanel(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionLabel("Appearance")
                GlassSegments(
                    options = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark"),
                    selected = state.themeMode,
                    onSelect = viewModel::setThemeMode,
                )
                Hairline()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Graph Motion Speed", style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(String.format(java.util.Locale.US, "%.2gx", state.waveSpeed),
                        style = MaterialTheme.typography.labelLarge.tabular(), color = scheme.primary)
                }
                androidx.compose.material3.Slider(
                    value = state.waveSpeed,
                    onValueChange = viewModel::setWaveSpeed,
                    valueRange = 0.25f..2.5f,
                )
                val speeds = listOf(0.5f to "Slow", 1.0f to "Normal", 1.75f to "Fast")
                GlassSegments(
                    options = speeds,
                    selected = speeds.firstOrNull { kotlin.math.abs(state.waveSpeed - it.first) < 0.08f }?.first,
                    onSelect = { it?.let(viewModel::setWaveSpeed) },
                )
            }
            // 3. Notifications
            GlassPanel(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                val notifOn by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Notifications", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                        Text(if (notifOn) "Habit reminders are on" else "All reminders paused",
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                    androidx.compose.material3.Switch(checked = notifOn, onCheckedChange = viewModel::setNotificationsEnabled)
                }
            }
            // 4. Haptic Feedback
            GlassPanel(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                val hapticStyle by viewModel.hapticStyle.collectAsStateWithLifecycle()
                val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
                SectionLabel("Haptic Feedback")
                GlassSegments(
                    options = com.habittrack.app.data.HapticStyle.entries.map { it to it.label },
                    selected = hapticStyle,
                    onSelect = { viewModel.setHapticStyle(it); haptics.preview(it) },
                    compact = true,
                    tapHaptic = false,
                )
            }
            // 5. App Guide
            GlassPanel(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { viewModel.replayOnboarding() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("App Guide", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                        Text("Replay the walkthrough", style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = scheme.onSurfaceVariant)
                }
            }
            // 6. Version & License footer
            VersionLicenseFooter()
        }
    }
}

/** Slim footer: live app version plus a link to the license & credits dialog. */
@Composable
private fun VersionLicenseFooter() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    val version = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
    }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Lumen · v$version", style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant.copy(alpha = 0.7f))
        Text(
            "License & Legal",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = scheme.primary.copy(alpha = 0.9f),
            modifier = Modifier
                .padding(top = 2.dp)
                .clip(GlassShapes.Capsule)
                .clickable(onClickLabel = "Open license and legal notices") { haptics.tap(); showLicenses = true }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
    if (showLicenses) LicensesDialog(version) { showLicenses = false }
}

private val OpenSourceCredits = listOf(
    "Jetpack Compose" to "UI toolkit · The Android Open Source Project",
    "Material 3 for Compose" to "Design components · The Android Open Source Project",
    "Room" to "Local database · The Android Open Source Project",
    "AndroidX Core & Lifecycle" to "Platform support · The Android Open Source Project",
    "Kotlin & Coroutines" to "Language and concurrency · JetBrains",
)

@Composable
private fun LicensesDialog(version: String, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onSurface) {
            Column(
                Modifier
                    .liquidGlass(GlassShapes.Card, elevated = true, fillAlpha = 0.94f)
                    .heightIn(max = 520.dp)
                    .padding(22.dp),
            ) {
                Text("License & Legal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Lumen · v$version", style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.75f))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(top = 14.dp)) {
                    Text(
                        "© ${java.time.Year.now().value} Lumen. All rights reserved. Your habits and logs stay on this device.",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    )
                    Hairline(vertical = 12.dp)
                    Text("Open-source software", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    OpenSourceCredits.forEach { (name, detail) ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("$detail · Apache License 2.0", style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.75f))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Licensed under the Apache License, Version 2.0. You may obtain a copy at " +
                            "apache.org/licenses/LICENSE-2.0. Distributed on an \"AS IS\" basis, without warranties " +
                            "or conditions of any kind.",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End) {
                    androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Close", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
private fun Hairline(vertical: androidx.compose.ui.unit.Dp = 14.dp) {
    androidx.compose.material3.HorizontalDivider(
        Modifier.padding(vertical = vertical), thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f),
    )
}


/** Left header icon: instant one-tap theme cycler (Dark → Light → System). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ThemeSwitcherMenu(themeMode: ThemeMode, onTheme: (ThemeMode) -> Unit) {
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    // Two states only: a stored "System" preference resolves to the current appearance, so the
    // first tap flips to the opposite theme and persists it explicitly.
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    // Sun while dark (tap for light), moon while light (tap for dark); long-press = follow system.
    var turns by remember { mutableFloatStateOf(0f) }
    val spin by androidx.compose.animation.core.animateFloatAsState(turns, label = "themeSpin")
    Box(
        Modifier
            .size(48.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .combinedClickable(
                onClickLabel = if (isDark) "Switch to light theme" else "Switch to dark theme",
                onLongClickLabel = "Follow system theme",
                onLongClick = {
                    haptics.heavy()
                    turns -= 180f
                    onTheme(ThemeMode.SYSTEM)
                },
            ) {
                haptics.tap()
                turns += 360f
                onTheme(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
            contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = spin },
        )
    }
}

/**
 * Flat habit row: tinted icon tile, title with a small status tag, and a right-aligned
 * accent target label ("0/5 glasses") that logs progress when tapped. Tap the row for stats;
 * long-press to reorder; swipe left to delete.
 */
@Composable
private fun HabitRow(
    habit: Habit,
    /** The first card: the front wave laps against its top edge. */
    shoreline: Boolean,
    /** Progress on the selected date (the ISO week for weekly habits). */
    progress: DayProgress,
    /** The 5 days shown in the card's mini row, oldest first, ending on the selected date. */
    days: List<LocalDate>,
    today: LocalDate,
    logs: Map<Long, HabitLog>,
    onDayClick: (LocalDate, Int) -> Unit,
    doneDays: Int,
    isNew: Boolean,
    lifted: Boolean,
    onClick: () -> Unit,
    onProgress: () -> Unit,
    dragModifier: Modifier,
) {
    val accent = colorFromHex(habit.colorHex)
    val scheme = MaterialTheme.colorScheme
    val count = progress.count
    val done = progress.done
    val goal = goalProgress(doneDays, habit.goalDays)
    // Liquid fill level: today's progress, flowing with a soft spring.
    val fill = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (done) 1f else progress.ratio,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 120f),
        label = "liquidFill",
    )
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = if (lifted) 1.03f else 1f
                scaleX = s
                scaleY = s
            }
            .liquidGlass(RoundedCornerShape(20.dp), tint = if (lifted) accent else Color.Unspecified)
            .drawWithCache {
                // Brushes built once per size/colour; each frame only moves the fill edge.
                val aura = Brush.horizontalGradient(0f to accent.copy(alpha = 0.10f), 1f to Color.Transparent,
                    startX = 0f, endX = size.width * 0.45f)
                val glowW = 18.dp.toPx()
                val glowExtra = 4.dp.toPx()
                // Leading-edge glow laid out at x = 0..glowW+extra, translated to the edge.
                val edgeGlow = Brush.horizontalGradient(
                    0f to Color.Transparent, 0.75f to accent.copy(alpha = 0.35f), 1f to Color.Transparent,
                    startX = 0f, endX = glowW + glowExtra,
                )
                val liquidLo = accent.copy(alpha = 0.20f)
                val liquidHi = accent.copy(alpha = 0.30f)
                onDrawBehind {
                    // Ambient aura on the left, then the translucent liquid up to the progress edge.
                    drawRect(aura)
                    val f = fill.value
                    if (f > 0.001f) {
                        val edge = size.width * f
                        drawRect(
                            Brush.horizontalGradient(0f to liquidLo, 1f to liquidHi, startX = 0f, endX = edge),
                            size = androidx.compose.ui.geometry.Size(edge, size.height),
                        )
                        if (f < 0.999f) {
                            translate(left = edge - glowW) {
                                drawRect(edgeGlow, size = androidx.compose.ui.geometry.Size(glowW + glowExtra, size.height))
                            }
                        }
                    }
                }
            }
            .then(if (shoreline) Modifier.shoreRipple() else Modifier)
            .then(dragModifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
    // Slim top line: title left, compact status right.
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 2.dp, end = 2.dp)) {
        Text(
            habit.title,
            style = MaterialTheme.typography.bodyLarge.withScriptRoom(),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            formatStartTime(habit.startedAtMillis),
            style = MaterialTheme.typography.labelSmall.tabular(),
            fontSize = 11.sp,
            color = scheme.onSurfaceVariant.copy(alpha = 0.5f),
            maxLines = 1,
            modifier = Modifier.padding(start = 8.dp),
        )
        Text(
            buildString {
                append(" · ")
                append(when {
                    done -> "Achieved"
                    habit.frequency == com.habittrack.app.data.Frequency.WEEKLY -> "$count/${progress.target} wk"
                    progress.target > 1 -> "$count / ${progress.target}"
                    else -> "Daily"
                })
                goal?.let { append(" · ").append(it.label) }
            },
            style = MaterialTheme.typography.labelMedium.tabular(),
            fontSize = 12.sp,
            letterSpacing = 0.2.sp,
            fontWeight = if (done) FontWeight.Medium else FontWeight.Normal,
            color = if (done) lerp(AllDoneGreen, accent, 0.35f) else scheme.onSurfaceVariant.copy(alpha = 0.75f),
            maxLines = 1,
            modifier = Modifier.popOnChange(count),
        )
    }
    Spacer(Modifier.height(8.dp))
    // Single row: icon badge + 5-day pills, vertically centred together.
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .popOnChange(done, glow = accent)
                .then(
                    if (done) Modifier.clip(RoundedCornerShape(12.dp)).background(accent)
                        .glassRim(RoundedCornerShape(12.dp))
                    else Modifier.liquidGlassSurface(RoundedCornerShape(12.dp), tint = accent, shadow = false)
                ),
        ) {
            AnimatedHabitIcon(
                iconName = habit.iconName,
                tint = if (done) Color.White else accent,
                glow = if (done) Color.White else accent,
                celebrate = count,
                calm = done,
            )
        }
        DayStrip(
            days = days,
            logs = logs,
            frequency = habit.frequency,
            target = habit.targetCount,
            accent = accent,
            // Days logged before the creation date (via past-day editing) count as existing.
            createdDay = remember(habit.createdAt, logs) {
                minOf(habit.createdEpochDay(), logs.keys.minOrNull() ?: Long.MAX_VALUE)
            },
            onDayClick = onDayClick,
            today = today,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
    }
}

/**
 * Soft water-ripple highlight on a card's top edge: a foam rim that swells and fades with the
 * waves, plus a glint that slides along the edge. Animated values are read in the draw phase.
 */
private fun Modifier.shoreRipple(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shoreRipple")
    val lap = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "lap",
    )
    val glint = transition.animateFloat(
        initialValue = -0.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "glint",
    )
    drawWithCache {
        val corner = CornerRadius(20.dp.toPx())
        val span = size.width * 0.18f
        val glintY = 1.dp.toPx()
        val glintStroke = 1.5.dp.toPx()
        val rimStroke = Stroke(width = 2.dp.toPx())
        // Glint laid out around x = 0 once, then slid along the edge each frame.
        val glintBrush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to SeaFoam.copy(alpha = 0.55f),
            1f to Color.Transparent,
            startX = -span,
            endX = span,
        )
        onDrawWithContent {
        drawContent()
        val l = lap.value
        val reach = size.height * (0.16f + 0.10f * l)
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to SeaFoam.copy(alpha = 0.30f + 0.25f * l),
                1f to SeaFoam.copy(alpha = 0f),
                startY = 0f,
                endY = reach,
            ),
            cornerRadius = corner,
            style = rimStroke,
        )
        translate(left = size.width * glint.value) {
            drawLine(
                brush = glintBrush,
                start = Offset(-span, glintY),
                end = Offset(span, glintY),
                strokeWidth = glintStroke,
            )
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteContainer(
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            // Only visible while swiping, so it doesn't tint the translucent card at rest.
            if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(GlassShapes.Card)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
                            )
                        )
                        .padding(horizontal = 28.dp),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.White)
                }
            }
        },
    ) { content() }
}

@Composable
private fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        ) {
            Icon(
                Icons.Filled.EventRepeat,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Gives a text style a 1.5em, untrimmed, centred line box so tall scripts (e.g. Myanmar)
 * keep their ascenders/descenders inside the line instead of being clipped.
 */
private fun TextStyle.withScriptRoom(): TextStyle = copy(
    lineHeight = 1.5.em,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)

/** A day's log counts as completed when it reaches its target (any check-in for weekly habits). */
private fun isDoneLog(habit: Habit, log: HabitLog): Boolean =
    log.count > 0 && (habit.frequency == com.habittrack.app.data.Frequency.WEEKLY || log.count >= log.target)

/** Start time in the user's 12h/24h preference, e.g. "7:49 PM" or "19:49". */
@Composable
internal fun formatStartTime(millis: Long): String {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(millis, context) {
        android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(millis))
    }
}

/** Equal-width liquid-glass capsule segments that always fit the card width (no scrolling). */
@Composable
private fun <T> GlassSegments(
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
    compact: Boolean = false,
    tapHaptic: Boolean = true,
    fontFor: (T) -> Pair<androidx.compose.ui.text.font.FontFamily?, androidx.compose.ui.text.font.FontStyle?> = { null to null },
) {
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)) {
        options.forEach { (value, label) ->
            val active = value == selected
            val press = remember { MutableInteractionSource() }
            val (family, fStyle) = fontFor(value)
            Box(
                Modifier
                    .weight(1f)
                    .height(if (compact) 36.dp else 38.dp)
                    .pressBounce(press, 0.92f)
                    .popOnChange(active)
                    .liquidGlassSurface(
                        GlassShapes.Capsule,
                        tint = if (active) MaterialTheme.colorScheme.primary else Color.Unspecified,
                        shadow = false,
                    )
                    .clickable(press, ripple()) { if (tapHaptic) haptics.tap(); onSelect(value) }
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = if (compact) 11.sp else 13.sp,
                    letterSpacing = if (compact) 0.sp else 0.1.sp,
                    fontFamily = family,
                    fontStyle = fStyle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Unified liquid-glass segmented bar: one subtle track with a glowing pill that slides to the
 * active segment. Labels are sized uniformly so every option keeps breathing room.
 */
@Composable
private fun <T> GlassSegmentedBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    fontFor: (T) -> Pair<androidx.compose.ui.text.font.FontFamily?, androidx.compose.ui.text.font.FontStyle?> = { null to null },
    modifier: Modifier = Modifier.fillMaxWidth(),
    height: androidx.compose.ui.unit.Dp = 34.dp,
    labelSizeFor: (T) -> androidx.compose.ui.unit.TextUnit = { 12.sp },
    tickHaptic: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    // Read only in the offset lambda (layout phase): the sliding pill never recomposes the bar.
    val pos = animateFloatAsState(index.toFloat(), androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 500f), label = "segPill")
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.height(height)
            .clip(GlassShapes.Capsule)
            .background(scheme.onSurface.copy(alpha = 0.05f))
            .border(0.5.dp, scheme.onSurface.copy(alpha = 0.10f), GlassShapes.Capsule)
            .padding(3.dp),
    ) {
        val segW = maxWidth / options.size
        Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset((segW * pos.value).roundToPx(), 0) }.width(segW).fillMaxHeight()
                .liquidGlassSurface(GlassShapes.Capsule, tint = scheme.primary, shadow = false),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEach { (value, label) ->
                val active = value == selected
                val (family, fStyle) = fontFor(value)
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(GlassShapes.Capsule)
                        .clickable { if (!active) { if (tickHaptic) haptics.tick() else haptics.tap(); onSelect(value) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, fontSize = labelSizeFor(value), fontFamily = family, fontStyle = fStyle,
                        maxLines = 1, softWrap = false,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

/** Settings: custom reminder lines, their font and color, with a live preview. */
@Composable
private fun DailyReminderPanel(viewModel: HabitViewModel) {
    val messages by viewModel.customReminderMessages.collectAsStateWithLifecycle()
    val font by viewModel.reminderFontStyle.collectAsStateWithLifecycle()
    val argb by viewModel.reminderTextColorHex.collectAsStateWithLifecycle()
    val textSize by viewModel.reminderTextSize.collectAsStateWithLifecycle()
    val previewSize by animateFloatAsState(textSize.sizeSp.toFloat(), tween(220), label = "reminderPreviewSize")
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    var draft by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableIntStateOf(-1) }
    var editDraft by rememberSaveable { mutableStateOf("") }
    fun add() { if (draft.isNotBlank()) { viewModel.addReminderMessage(draft); draft = ""; haptics.tap() } }
    val previewColor = reminderTextColor(argb)
    GlassPanel(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Text("Daily Reminder", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp))
        // Borderless preview strip: soft tint + ambient glow in the chosen color. Tap to cycle.
        var previewShift by rememberSaveable { mutableIntStateOf(0) }
        val previewPhrases = messages.ifEmpty { DEFAULT_REMINDER_PHRASES }
        val previewText = reminderPhraseFor(previewPhrases, java.time.LocalDate.now().toEpochDay(), previewShift)
        Box(
            Modifier.fillMaxWidth().height(36.dp).clip(GlassShapes.Capsule)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                    onClickLabel = "Next phrase",
                ) { haptics.tick(); previewShift++ }
                .drawBehind {
                    drawRect(scheme.onSurface.copy(alpha = 0.04f))
                    drawRect(Brush.radialGradient(
                        listOf(previewColor.copy(alpha = 0.16f), Color.Transparent),
                        center = center, radius = size.width * 0.45f,
                    ))
                }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedContent(
                Triple(previewText, font, argb),
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 })
                        .togetherWith(fadeOut(tween(160)) + slideOutVertically(tween(220)) { -it / 4 })
                },
                label = "reminderPreview",
            ) { (text, f, c) ->
                com.habittrack.app.ui.components.RollingReminderText(
                    text,
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = previewSize.sp, fontFamily = f.fontFamily, fontStyle = f.fontStyle,
                        fontWeight = FontWeight.Medium, color = reminderTextColor(c),
                    ),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        // Slim input with a tucked-in circular add button.
        Row(
            Modifier.fillMaxWidth().height(40.dp).clip(GlassShapes.Capsule)
                .background(scheme.onSurface.copy(alpha = 0.04f))
                .border(0.5.dp, scheme.onSurface.copy(alpha = 0.12f), GlassShapes.Capsule)
                .padding(start = 14.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (draft.isEmpty()) {
                    Text("Add reminder...", fontSize = 14.sp, color = scheme.onSurfaceVariant.copy(alpha = 0.5f), maxLines = 1)
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = draft, onValueChange = { draft = it }, singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { add() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val press = remember { MutableInteractionSource() }
            val enabled = draft.isNotBlank()
            Box(
                Modifier.size(30.dp).pressBounce(press, 0.85f).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(if (enabled) scheme.primary.copy(alpha = 0.22f) else scheme.onSurface.copy(alpha = 0.06f))
                    .clickable(press, ripple(), enabled = enabled) { add() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add reminder", modifier = Modifier.size(18.dp),
                    tint = if (enabled) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
        }
        if (messages.isEmpty()) {
            Text("No custom messages yet. Lumen's built-in phrases are shown.",
                fontSize = 12.sp, color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 6.dp, start = 4.dp))
        } else {
            Spacer(Modifier.height(4.dp))
            messages.forEachIndexed { i, msg ->
                Row(
                    Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp))
                        .clickable { editing = i; editDraft = msg }
                        .padding(start = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (editing == i) {
                        androidx.compose.foundation.text.BasicTextField(
                            value = editDraft, onValueChange = { editDraft = it }, singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface, fontSize = 14.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = {
                                viewModel.updateReminderMessage(i, editDraft); editing = -1
                            }),
                            modifier = Modifier.weight(1f),
                        )
                        MiniIcon(Icons.Filled.Check, "Save", scheme.primary) { viewModel.updateReminderMessage(i, editDraft); editing = -1 }
                    } else {
                        Text(msg, fontSize = 14.sp, color = scheme.onSurface, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        MiniIcon(Icons.Filled.Close, "Delete reminder", scheme.onSurfaceVariant.copy(alpha = 0.5f)) {
                            haptics.heavy(); viewModel.removeReminderMessage(i); if (editing > i) editing--
                        }
                    }
                }
            }
        }
        Hairline(vertical = 10.dp)
        GlassSegmentedBar(
            options = ReminderFontStyle.entries.map { it to it.label },
            selected = font,
            onSelect = viewModel::setReminderFontStyle,
            fontFor = { it.fontFamily to it.fontStyle },
        )
        Spacer(Modifier.height(10.dp))
        // Compact size row: inline label + 3-segment pill bar with progressively sized labels.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Size", fontSize = 12.sp, color = scheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(start = 4.dp, end = 10.dp))
            GlassSegmentedBar(
                options = ReminderTextSize.entries.map { it to it.label },
                selected = textSize,
                onSelect = viewModel::setReminderTextSize,
                modifier = Modifier.weight(1f),
                height = 32.dp,
                labelSizeFor = { when (it) { ReminderTextSize.SMALL -> 11.sp; ReminderTextSize.MEDIUM -> 12.sp; ReminderTextSize.LARGE -> 13.sp } },
                tickHaptic = true,
            )
        }
        Spacer(Modifier.height(10.dp))
        // Compact color row: inline label + 22dp swatches.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Color", fontSize = 12.sp, color = scheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(start = 4.dp, end = 10.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                (listOf<Long?>(null) + ReminderPalette).forEach { c ->
                    val active = c == argb
                    val ring = androidx.compose.animation.animateColorAsState(
                        if (active) scheme.primary else Color.Transparent, label = "swatchRing")
                    Box(
                        Modifier.size(28.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable(onClickLabel = if (c == null) "Auto color" else "Choose color") {
                                haptics.tap(); viewModel.setReminderTextColor(c)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(26.dp)
                                .border(1.5.dp, ring.value, androidx.compose.foundation.shape.CircleShape)
                                .padding(2.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                .background(
                                    if (c == null) Brush.linearGradient(listOf(Color.White, Color(0xFF101B2A)))
                                    else androidx.compose.ui.graphics.SolidColor(Color(c))
                                ),
                        )
                    }
                }
            }
        }
    }
}

/** Minimal 28dp tap target with a small icon, for compact list rows. */
@Composable
private fun MiniIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(15.dp)) }
}
