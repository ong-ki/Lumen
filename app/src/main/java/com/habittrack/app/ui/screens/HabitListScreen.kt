package com.habittrack.app.ui.screens

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import com.habittrack.app.data.MotivationQuotes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.text.style.TextAlign
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Close
import com.habittrack.app.data.ReminderFontStyle
import com.habittrack.app.data.ReminderTextSize
import com.habittrack.app.ui.components.ReminderPalette
import com.habittrack.app.ui.components.fontFamily
import com.habittrack.app.ui.components.fontStyle
import com.habittrack.app.ui.components.reminderTextColor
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
import com.habittrack.app.ui.components.AppleEmoji
import androidx.compose.foundation.background
import com.habittrack.app.ui.components.popOnChange
import androidx.compose.runtime.key
import com.habittrack.app.ui.components.DayPoint
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.habittrack.app.viewmodel.HabitUiState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.habittrack.app.ui.components.AllDoneGreen
import com.habittrack.app.ui.components.HorizonScene
import com.habittrack.app.ui.components.WaveBand
import androidx.activity.compose.BackHandler
import androidx.compose.material3.TopAppBar
import com.habittrack.app.data.TimeOfDay
import com.habittrack.app.data.computeDayLevels
import com.habittrack.app.ui.components.AppTab
import com.habittrack.app.ui.components.DayLogDialog
import com.habittrack.app.ui.components.WeekStrip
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.habittrack.app.data.effectiveStartedAtMillis
import com.habittrack.app.data.isGoalAchieved
import com.habittrack.app.ui.components.LiveElapsedTimeText
import com.habittrack.app.ui.components.LiveMilestoneArcGauge
import com.habittrack.app.ui.components.LumenConfirmDialog
import com.habittrack.app.ui.components.StartDateTimeDialog
import com.habittrack.app.ui.components.formatDateTimeWithSeconds
import com.habittrack.app.ui.components.rememberScrollBackAction
import com.habittrack.app.ui.theme.LocalGlassDark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventRepeat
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
import com.habittrack.app.data.startedEpochDay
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
    var startTimeEditHabit by remember { mutableStateOf<Habit?>(null) }
    var deleteConfirmHabit by remember { mutableStateOf<Habit?>(null) }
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
    val effectiveStartById = remember(state.allHabits, logsByHabit, state.nowMillis) {
        state.allHabits.associate { h ->
            h.id to effectiveStartedAtMillis(h, logsByHabit[h.id]?.values.orEmpty(), state.nowMillis)
        }
    }
    val achievedById = remember(state.allHabits, effectiveStartById, state.nowMillis) {
        state.allHabits.associate { h ->
            val effStart = effectiveStartById[h.id] ?: h.startedAtMillis
            h.id to isGoalAchieved(effStart, h.goalDays, state.nowMillis)
        }
    }
    // Local copy of the list that is mutated live while dragging, then persisted on drop.
    var displayed by remember { mutableStateOf(state.allHabits) }
    var isDragging by remember { mutableStateOf(false) }
    LaunchedEffect(state.allHabits) {
        if (!isDragging) displayed = state.allHabits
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
                        // Two-stage Back on Home: scroll to top first when scrolled down, exit when at top.
                        rememberScrollBackAction(listState)
                        // Daily quote state: draws from the 120+ MotivationQuotes library + custom messages.
                        var phraseShift by rememberSaveable { mutableIntStateOf(0) }
                        val customMessages by viewModel.customReminderMessages.collectAsStateWithLifecycle()
                        val motivationTopic by viewModel.motivationTopic.collectAsStateWithLifecycle()
                        val reminderFont by viewModel.reminderFontStyle.collectAsStateWithLifecycle()
                        val reminderArgb by viewModel.reminderTextColorHex.collectAsStateWithLifecycle()
                        val reminderSize by viewModel.reminderTextSize.collectAsStateWithLifecycle()
                        val quotePool = remember(motivationTopic, customMessages) {
                            MotivationQuotes.mergedPool(motivationTopic, customMessages)
                        }
                        val activeQuote = remember(quotePool, selectedDate, phraseShift) {
                            val idx = Math.floorMod(selectedDate.toEpochDay() + phraseShift.toLong(), quotePool.size.toLong()).toInt()
                            quotePool[idx]
                        }
                        val monthYearLabel = remember(selectedDate) {
                            selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
                        }
                        // Clean, balanced top bar: Month & Year left, Settings right.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .padding(start = 20.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = monthYearLabel,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(GlassShapes.Capsule)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClickLabel = "Jump to today",
                                    ) {
                                        haptics.tap()
                                        viewModel.refreshDay()
                                        scrollToTodayTrigger++
                                    }
                                    .padding(vertical = 4.dp),
                            )
                            PeriodicGearButton {
                                haptics.tap()
                                showSettings = true
                            }
                        }
                        // Completed days per habit, from the logs, so toggles re-weight colours at once.
                        val completedDays = remember(logsByHabit, state.allHabits) {
                            state.allHabits.associate { h ->
                                h.id to (logsByHabit[h.id]?.values?.count { isDoneLog(h, it) } ?: 0)
                            }
                        }
                        val allCount = state.allHabits.size
                        val doneCount = state.allHabits.count { progressById[it.id]?.done == true }
                        Box(Modifier.fillMaxSize()) {
                            Column(Modifier.fillMaxSize()) {
                        // Strip, graph and tabs scroll with the cards, so landscape and small
                        // screens can always reach every habit.
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 96.dp),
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
                                StaticDailyQuoteBlock(
                                    quoteText = activeQuote.text,
                                    fontFamily = reminderFont.fontFamily,
                                    fontStyle = reminderFont.fontStyle,
                                    fontSizeSp = reminderSize.sizeSp,
                                    textColor = reminderTextColor(reminderArgb),
                                    onTapNext = {
                                        haptics.tap()
                                        phraseShift++
                                    },
                                )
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
                                            body = "Tap + at the bottom right to create your first habit.",
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                                items(displayed, key = { it.id }, contentType = { "habit" }) { habit ->
                                    ReorderableItem(reorderState, key = habit.id, modifier = Modifier.padding(horizontal = 16.dp), enabled = true) { dragging ->
                                        SwipeToDeleteContainer(onDelete = { viewModel.deleteHabit(habit) }) {
                                            HabitRow(
                                                habit = habit,
                                                effectiveStartedAtMillis = effectiveStartById[habit.id] ?: habit.startedAtMillis,
                                                achieved = achievedById[habit.id] == true,
                                                secondTicker = viewModel.secondTicker,
                                                lifted = dragging,
                                                onClick = { statsId = habit.id },
                                                onEditStartTime = { startTimeEditHabit = habit },
                                                onResetTimer = {
                                                    haptics.tap()
                                                    viewModel.resetTimer(habit)
                                                },
                                                onEditHabit = { editingId = habit.id },
                                                onDelete = { deleteConfirmHabit = habit },
                                                dragModifier = Modifier.longPressDraggableHandle(
                                                    onDragStarted = {
                                                        isDragging = true
                                                        haptics.heavy()
                                                    },
                                                    onDragStopped = {
                                                        isDragging = false
                                                        viewModel.reorder(displayed.map { it.id })
                                                    },
                                                ),
                                            )
                                        }
                                    }
                                }
                        }
                            }
                            // Bottom-right HyperOS 4 Liquid Glass Add Habit FAB.
                            LiquidGlassAddFab(
                                onClick = {
                                    haptics.tap()
                                    editingId = NEW_HABIT
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 20.dp, bottom = 20.dp),
                            )
                        }
                    }
                }
            }
        }

        editingId?.let { id ->
            if (id == NEW_HABIT) {
                NewHabitWizardScreen(
                    onDismiss = { editingId = null },
                    onSave = { viewModel.saveHabit(it); editingId = null },
                )
                return@let
            }
            val habit = state.allHabits.find { it.id == id }
            // If the habit being edited vanished (e.g. deleted), close the sheet.
            if (habit == null) {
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

    deleteConfirmHabit?.let { habit ->
        LumenConfirmDialog(
            title = "Delete Habit",
            message = "Delete \"${habit.title}\" and all of its history? You can still undo right after deleting.",
            confirmLabel = "Delete",
            confirmColor = MaterialTheme.colorScheme.error,
            onDismiss = { deleteConfirmHabit = null },
            onConfirm = {
                haptics.heavy()
                deleteConfirmHabit = null
                viewModel.deleteHabit(habit)
            },
        )
    }

    startTimeEditHabit?.let { habit ->
        StartDateTimeDialog(
            initialMillis = habit.startedAtMillis,
            accent = colorFromHex(habit.colorHex),
            onDismiss = { startTimeEditHabit = null },
            onConfirm = { newMillis ->
                startTimeEditHabit = null
                viewModel.updateStartTime(habit, newMillis)
            },
        )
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
                .liquidGlassSurface(GlassShapes.Capsule, elevated = true)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(graphStyle.label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
            Spacer(Modifier.width(8.dp))
            GraphStyle.entries.forEach { st ->
                Box(Modifier.padding(horizontal = 2.dp).size(4.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(if (st == graphStyle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)))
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
        val earliestLog = logsByHabit[h.id]?.values?.filter { it.count > 0 }?.minOfOrNull { it.epochDay } ?: Long.MAX_VALUE
        h.id to minOf(h.startedEpochDay(), earliestLog)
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

/**
 * Calm, centered multi-line Static Daily Quote block positioned cleanly between the generative
 * graph and the habit cards. Styled by the user's Reminder Style preferences (font, size, color)
 * and tappable to cycle smoothly to another fresh quote from the 120+ MotivationQuotes library.
 */
@Composable
private fun StaticDailyQuoteBlock(
    quoteText: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontStyle: androidx.compose.ui.text.font.FontStyle,
    fontSizeSp: Int,
    textColor: Color,
    onTapNext: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = "Next daily quote",
                onClick = onTapNext,
            )
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = quoteText,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "staticDailyQuote",
        ) { text ->
            Text(
                text = text,
                fontFamily = fontFamily,
                fontStyle = fontStyle,
                fontSize = fontSizeSp.sp,
                lineHeight = maxOf(20, fontSizeSp + 5).sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Isolated Settings gear button with a subtle, GPU-only periodic mechanical notch rotation:
 * rests 2 seconds, then rotates +45° over 750ms with FastOutSlowInEasing without snapping back
 * or triggering any parent recompositions.
 */
@Composable
private fun PeriodicGearButton(onClick: () -> Unit) {
    val rotation = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(2_000L)
            rotation.animateTo(rotation.value + 45f, tween(750, easing = FastOutSlowInEasing))
            if (rotation.value >= 360f) rotation.snapTo(rotation.value % 360f)
        }
    }
    val press = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .pressBounce(press, 0.88f)
            .clip(CircleShape)
            .clickable(
                interactionSource = press,
                indication = ripple(bounded = false, radius = 22.dp),
                role = Role.Button,
                onClickLabel = "Settings",
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = "Settings",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { rotationZ = rotation.value },
        )
    }
}

/** Sleek circular matte FAB for adding a new habit, matching SettingsScreen's calm palette. */
@Composable
private fun LiquidGlassAddFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(58.dp)
            .pressBounce(press, 0.90f)
            .liquidGlassSurface(CircleShape, elevated = true, rimWidth = 0.8.dp)
            .border(0.8.dp, scheme.primary.copy(alpha = 0.32f), CircleShape)
            .clip(CircleShape)
            .clickable(
                interactionSource = press,
                indication = ripple(),
                role = Role.Button,
                onClickLabel = "New habit",
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "New habit",
            tint = scheme.primary,
            modifier = Modifier.size(26.dp),
        )
    }
}

/**
 * Pure Start-Date & User-Goal driven calm matte habit card:
 * Left side displays the layered duotone icon + bold title, prominent live count-up elapsed time
 * ("Xd Xh Xm Xs"), and a minimal bottom drag grip + start/goal caption.
 * Right side displays a 3-dot quick-actions menu and a 270° open horseshoe circular arc gauge
 * driven strictly by the user's Goal (or automatic progressive milestones if Ongoing).
 */
@Composable
private fun HabitRow(
    habit: Habit,
    /** Effective start instant synced with contiguous completed History logs. */
    effectiveStartedAtMillis: Long,
    /** True once elapsed time from [effectiveStartedAtMillis] has reached 100% of the user's Goal. */
    achieved: Boolean,
    secondTicker: kotlinx.coroutines.flow.Flow<Long>,
    lifted: Boolean,
    onClick: () -> Unit,
    onEditStartTime: () -> Unit,
    onResetTimer: () -> Unit,
    onEditHabit: () -> Unit,
    onDelete: () -> Unit,
    dragModifier: Modifier,
) {
    val accent = colorFromHex(habit.colorHex)
    val scheme = MaterialTheme.colorScheme
    val dark = LocalGlassDark.current
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = if (lifted) 1.03f else 1f
                scaleX = s
                scaleY = s
            }
            .liquidGlass(RoundedCornerShape(20.dp), elevated = lifted, tint = if (lifted) accent else Color.Unspecified)
            .then(dragModifier)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Column: Icon + Title, Elapsed Time block, flush-left Since / Goal Achieved caption
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppleEmoji(
                        emojiKey = habit.iconName,
                        size = 22.dp,
                    )
                    Text(
                        habit.title,
                        style = MaterialTheme.typography.bodyLarge.withScriptRoom(),
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    "Elapsed Time",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.5.sp,
                    color = scheme.onSurfaceVariant.copy(alpha = if (dark) 0.68f else 0.72f),
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                LiveElapsedTimeText(
                    startedAtMillis = effectiveStartedAtMillis,
                    secondTicker = secondTicker,
                    color = scheme.onSurface,
                )

                Spacer(Modifier.height(10.dp))

                // Flush-left Start Date or Goal Achieved caption aligned with Elapsed Time & timer
                if (achieved) {
                    Text(
                        text = "Goal Achieved ✓",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = lerp(AllDoneGreen, accent, 0.30f),
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = "Since ${formatDateTimeWithSeconds(effectiveStartedAtMillis)}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.58f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Right Side: Top-right 3-dot overflow menu, 270° circular arc gauge, and unobtrusive bottom-right drag grip
            Box {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box {
                        val morePress = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .pressBounce(morePress, 0.9f)
                                .clip(CircleShape)
                                .clickable(morePress, null) {
                                    haptics.tap()
                                    menuExpanded = true
                                },
                        ) {
                            Icon(
                                Icons.Filled.MoreVert,
                                contentDescription = "Habit options",
                                tint = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit Start Time") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    haptics.tap()
                                    menuExpanded = false
                                    onEditStartTime()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Reset Timer") },
                                leadingIcon = {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    menuExpanded = false
                                    onResetTimer()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Habit") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    haptics.tap()
                                    menuExpanded = false
                                    onEditHabit()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Stats") },
                                leadingIcon = {
                                    Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    haptics.tap()
                                    menuExpanded = false
                                    onClick()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = scheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = scheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    haptics.tap()
                                    menuExpanded = false
                                    onDelete()
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    LiveMilestoneArcGauge(
                        startedAtMillis = effectiveStartedAtMillis,
                        goalDays = habit.goalDays,
                        secondTicker = secondTicker,
                        accent = accent,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }

                DragGripDots(
                    color = scheme.onSurfaceVariant.copy(alpha = if (dark) 0.30f else 0.24f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 9.dp, bottom = 2.dp),
                )
            }
        }
    }
}

/** Subtle 2×3 dot-grid drag handle indicator. */
@Composable
private fun DragGripDots(color: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .size(width = 10.dp, height = 14.dp)
            .drawBehind {
                val r = 1.25.dp.toPx()
                val cols = floatArrayOf(size.width * 0.25f, size.width * 0.75f)
                val rows = floatArrayOf(size.height * 0.18f, size.height * 0.50f, size.height * 0.82f)
                for (y in rows) {
                    for (x in cols) {
                        drawCircle(color = color, radius = r, center = Offset(x, y))
                    }
                }
            },
    )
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

/** Start time with second precision in the user's 12h/24h preference, e.g. "7:49:08 PM" or "19:49:08". */
@Composable
internal fun formatStartTime(millis: Long): String =
    com.habittrack.app.ui.components.formatTimeWithSeconds(millis)
