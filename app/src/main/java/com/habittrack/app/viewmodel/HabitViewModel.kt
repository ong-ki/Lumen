package com.habittrack.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.habittrack.app.HabitTrackApp
import com.habittrack.app.data.GraphStyle
import com.habittrack.app.data.Habit
import com.habittrack.app.data.HabitLog
import com.habittrack.app.data.HabitRepository
import com.habittrack.app.data.HabitStats
import com.habittrack.app.data.computeStats
import com.habittrack.app.data.SettingsRepository
import com.habittrack.app.data.ThemeMode
import com.habittrack.app.data.periodStart
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import com.habittrack.app.data.countedGoalDays
import com.habittrack.app.data.nextCycleBoundaryDelayMillis
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch


enum class HabitFilter(val label: String) { ALL("All"), PENDING("Pending"), COMPLETED("Completed") }

@androidx.compose.runtime.Immutable
data class HabitUiState(
    val allHabits: List<Habit> = emptyList(),
    /** habitId -> days counted toward its day goal. */
    val doneDays: Map<Long, Int> = emptyMap(),
    val today: LocalDate = LocalDate.now(),
    val filter: HabitFilter = HabitFilter.ALL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val waveSpeed: Float = 1.0f,
    val graphStyle: GraphStyle = GraphStyle.WAVE_MESH,
    val isLoading: Boolean = true,
    /** Wall clock, refreshed each minute while the UI is visible (rolling 24h cycles). */
    val nowMillis: Long = System.currentTimeMillis(),
) {
    /** Drag-to-reorder only makes sense when the full list is visible. */
    val canReorder: Boolean get() = filter == HabitFilter.ALL
}

/** One-off UI events. Each carries what Undo needs to restore the exact prior state. */
sealed interface HabitEvent {
    val message: String
    val snapshot: Habit

    data class Deleted(override val snapshot: Habit, val logs: List<HabitLog>) : HabitEvent {
        override val message get() = "\"${snapshot.title}\" deleted"
    }
    data class Completed(override val snapshot: Habit, val day: Long, val previousLog: HabitLog?) : HabitEvent {
        override val message get() = "\"${snapshot.title}\" completed!"
    }
    data class Reset(
        override val snapshot: Habit,
        val from: Long,
        val to: Long,
        val removedLogs: List<HabitLog>,
    ) : HabitEvent {
        override val message get() = "\"${snapshot.title}\" progress reset"
    }
    /** A specific day's record was changed from the strip or the history grid. */
    data class DayEdited(
        override val snapshot: Habit,
        val day: Long,
        val previousLog: HabitLog?,
        val newCount: Int,
    ) : HabitEvent {
        override val message: String
            get() {
                val date = LocalDate.ofEpochDay(day)
                val label = "${date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${date.dayOfMonth}"
                return when {
                    newCount <= 0 -> "$label cleared"
                    snapshot.targetCount == 1 -> "$label marked done"
                    else -> "$label set to $newCount/${snapshot.targetCount}"
                }
            }
    }
    data class Edited(override val snapshot: Habit) : HabitEvent {
        override val message get() = "Changes to \"${snapshot.title}\" saved"
    }
}

class HabitViewModel(
    private val repository: HabitRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(HabitFilter.ALL)
    private val today = MutableStateFlow(LocalDate.now())
    private val boundaryTick = MutableStateFlow(0L)

    /**
     * Second-precision ticker for live cycle timers. Cold: only runs while collected inside
     * isolated timer composables, avoiding full-screen recompositions.
     */
    val secondTicker: Flow<Long> = flow {
        while (currentCoroutineContext().isActive) {
            val now = System.currentTimeMillis()
            emit(now)
            delay((1_000L - (now % 1_000L)).coerceAtLeast(50L) + 15L)
        }
    }

    /**
     * Minute ticker for rolling 24-hour cycles. Cold: it only runs while collected, and the
     * collectors (WhileSubscribed / collectAsStateWithLifecycle) stop when the app is backgrounded.
     */
    val minuteTicker: Flow<Long> = flow {
        while (currentCoroutineContext().isActive) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    val uiState: StateFlow<HabitUiState> =
        combine(
            combine(repository.habits, repository.observeDoneDayCounts(), ::Pair),
            today, filter, combine(settings.themeMode, settings.waveSpeed, settings.graphStyle, ::Triple),
            combine(minuteTicker, boundaryTick) { m, b -> maxOf(m, b) },
        ) { (habits, done), day, f, (theme, speed, gStyle), now ->
            val effectiveNow = maxOf(now, System.currentTimeMillis())
            HabitUiState(
                allHabits = habits,
                // A logged day only counts toward the goal once its 24-hour window has elapsed.
                doneDays = habits.associate { h -> h.id to countedGoalDays(done[h.id] ?: 0, h.startedAtMillis, effectiveNow) },
                nowMillis = effectiveNow,
                today = day,
                filter = f,
                themeMode = theme,
                waveSpeed = speed,
                graphStyle = gStyle,
                isLoading = false,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HabitUiState(),
        )

    private val _events = Channel<HabitEvent>(Channel.BUFFERED)
    val events: Flow<HabitEvent> = _events.receiveAsFlow()

    /**
     * Emits a habit's colorHex each time it transitions from not-completed to completed through
     * a progress action. Never emitted for resets, toggling a day off, or Undo.
     */
    private val _celebrations = Channel<String>(Channel.CONFLATED)
    val celebrations: Flow<String> = _celebrations.receiveAsFlow()

    init {
        // Re-derive every habit's progress and catch up elapsed 24h cycles at launch and on date change.
        viewModelScope.launch {
            today.collect { day ->
                val epochDay = day.toEpochDay()
                repository.autoCompleteElapsedCycles(System.currentTimeMillis(), epochDay)
                repository.syncAll(epochDay)
            }
        }
        // Live Auto-Done scheduler: wakes at the exact second the soonest 24-hour boundary crosses.
        viewModelScope.launch {
            repository.habits.collectLatest { habits ->
                if (habits.isEmpty()) return@collectLatest
                while (currentCoroutineContext().isActive) {
                    val now = System.currentTimeMillis()
                    val delayMs = nextCycleBoundaryDelayMillis(habits, now) ?: break
                    delay(delayMs + 50L)
                    val triggeredAt = System.currentTimeMillis()
                    repository.autoCompleteElapsedCycles(triggeredAt, currentDay())
                    boundaryTick.value = triggeredAt
                }
            }
        }
        // Tick over at local midnight while the app stays open.
        viewModelScope.launch {
            while (true) {
                val now = LocalDateTime.now()
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                delay(Duration.between(now, nextMidnight).toMillis() + 1_000)
                refreshDay()
            }
        }
    }

    /** Live statistics for one habit anchored strictly to startedAtMillis; emits null once deleted. */
    fun statsFor(habitId: Long): Flow<HabitStats?> =
        combine(
            repository.observeHabit(habitId),
            repository.observeLogsFor(habitId),
            today,
            minuteTicker,
        ) { habit, logs, day, now ->
            val effectiveNow = maxOf(now, System.currentTimeMillis())
            habit?.let { computeStats(it, logs, day.toEpochDay(), nowMillis = effectiveNow) }
        }

    /** Call when the app returns to the foreground: catch up any 24h cycles and date changes. */
    fun refreshDay() {
        val current = LocalDate.now()
        today.value = current
        val now = System.currentTimeMillis()
        boundaryTick.value = now
        viewModelScope.launch {
            repository.autoCompleteElapsedCycles(now, current.toEpochDay())
        }
    }

    /** Current day, also nudging [today] forward if midnight passed unnoticed. */
    private fun currentDay(): Long {
        refreshDay()
        return today.value.toEpochDay()
    }

    fun setFilter(value: HabitFilter) {
        filter.value = value
    }

    /** Every daily record, for the Today week strip, cards and graphs. */
    val allLogs: StateFlow<List<HabitLog>> = repository.observeAllLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    val hapticStyle: StateFlow<com.habittrack.app.data.HapticStyle> = settings.hapticStyle
    fun setHapticStyle(style: com.habittrack.app.data.HapticStyle) = settings.setHapticStyle(style)

    val customReminderMessages: StateFlow<List<String>> = settings.customReminderMessages
    val reminderTextColorHex: StateFlow<Long?> = settings.reminderTextColorHex
    val reminderFontStyle: StateFlow<com.habittrack.app.data.ReminderFontStyle> = settings.reminderFontStyle
    val reminderTextSize: StateFlow<com.habittrack.app.data.ReminderTextSize> = settings.reminderTextSize

    fun addReminderMessage(text: String) {
        if (text.isBlank()) return
        settings.setCustomReminderMessages(customReminderMessages.value + text.trim())
    }
    fun updateReminderMessage(index: Int, text: String) {
        val list = customReminderMessages.value.toMutableList()
        if (index !in list.indices) return
        if (text.isBlank()) list.removeAt(index) else list[index] = text.trim()
        settings.setCustomReminderMessages(list)
    }
    fun removeReminderMessage(index: Int) = updateReminderMessage(index, "")
    fun setReminderTextColor(argb: Long?) = settings.setReminderTextColorHex(argb)
    fun setReminderFontStyle(style: com.habittrack.app.data.ReminderFontStyle) = settings.setReminderFontStyle(style)
    fun setReminderTextSize(size: com.habittrack.app.data.ReminderTextSize) = settings.setReminderTextSize(size)

    fun setWaveSpeed(speed: Float) = settings.setWaveSpeed(speed)

    fun setGraphStyle(style: GraphStyle) = settings.setGraphStyle(style)

    fun replayOnboarding() = settings.setOnboardingDone(false)

    fun setNotificationsEnabled(on: Boolean) = settings.setNotificationsEnabled(on)

    val notificationsEnabled: StateFlow<Boolean> = settings.notificationsEnabled

    val progressNotificationsEnabled: StateFlow<Boolean> = settings.progressNotificationsEnabled
    fun setProgressNotificationsEnabled(on: Boolean) = settings.setProgressNotificationsEnabled(on)

    val dailyMotivationEnabled: StateFlow<Boolean> = settings.dailyMotivationEnabled
    fun setDailyMotivationEnabled(on: Boolean) = settings.setDailyMotivationEnabled(on)

    val dailyMotivationHour: StateFlow<Int> = settings.dailyMotivationHour
    val dailyMotivationMinute: StateFlow<Int> = settings.dailyMotivationMinute
    fun setDailyMotivationTime(hour: Int, minute: Int) = settings.setDailyMotivationTime(hour, minute)

    val motivationTopic: StateFlow<com.habittrack.app.data.MotivationTopic> = settings.motivationTopic
    fun setMotivationTopic(topic: com.habittrack.app.data.MotivationTopic) = settings.setMotivationTopic(topic)

    /** Inserts when id == 0; otherwise updates and offers Undo back to the pre-edit values. */
    fun saveHabit(habit: Habit) = viewModelScope.launch {
        if (habit.title.isBlank()) return@launch
        val sanitized = habit.copy(targetCount = habit.targetCount.coerceAtLeast(1))
        val now = System.currentTimeMillis()
        val day = currentDay()
        if (sanitized.id == 0L) {
            val startAnchor = if (sanitized.startedAtMillis > 0L) sanitized.startedAtMillis else now
            repository.addHabit(sanitized.copy(createdAt = now, startedAtMillis = startAnchor), now, day)
            return@launch
        }
        val previous = uiState.value.allHabits.find { it.id == sanitized.id }
        if (previous != null && previous.sameMetadataAs(sanitized)) return@launch // nothing changed
        repository.updateHabit(sanitized, day, now)
        if (previous != null) _events.send(HabitEvent.Edited(previous))
    }

    /** Direct update of a habit's exact start instant (e.g. from Habit Detail). */
    fun updateStartTime(habit: Habit, startedAtMillis: Long) {
        if (habit.startedAtMillis == startedAtMillis) return
        saveHabit(habit.copy(startedAtMillis = startedAtMillis))
    }

    /** Resets a habit's timer to now (0s) and clears the current active streak cleanly. */
    fun resetTimer(habit: Habit) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        val day = currentDay()
        repository.resetTimer(habit.id, now, day)
        boundaryTick.value = now
    }

    fun deleteHabit(habit: Habit) = viewModelScope.launch {
        val logs = repository.deleteHabit(habit.id)
        _events.send(HabitEvent.Deleted(habit, logs))
    }

    /** Adds one check-in for today; emits Completed when it reaches the period's target. */
    fun incrementProgress(habit: Habit) = viewModelScope.launch {
        if (habit.isCompleted) return@launch
        val day = currentDay()
        val (previousLog, completed) = repository.increment(habit.id, day)
        if (completed) {
            _celebrations.send(habit.colorHex)
            _events.send(HabitEvent.Completed(habit, day, previousLog))
        }
    }

    /**
     * Sets the check-in count for a specific day (from the strip or the history grid).
     * Future days are ignored. Emits an undoable DayEdited event.
     */
    fun setDayCount(habit: Habit, day: Long, count: Int) = viewModelScope.launch {
        val today = currentDay()
        if (day > today) return@launch
        val clamped = count.coerceIn(0, 99)
        val wasCompleted = habit.isCompleted
        val previous = repository.setDayCount(habit.id, day, clamped, today)
        if ((previous?.count ?: 0) == clamped) return@launch // no change
        if (!wasCompleted && repository.isCompleted(habit.id)) _celebrations.send(habit.colorHex)
        _events.send(HabitEvent.DayEdited(habit, day, previous, clamped))
    }

    /** Clears the current period's check-ins (today, or this week for weekly habits). */
    fun resetProgress(habit: Habit) = viewModelScope.launch {
        if (habit.currentCount == 0 && !habit.isCompleted) return@launch
        val day = currentDay()
        val from = habit.frequency.periodStart(day)
        val removed = repository.resetPeriod(habit.id, day)
        _events.send(HabitEvent.Reset(habit, from, day, removed))
    }

    /** Persists the user's drag-and-drop order. */
    fun reorder(orderedIds: List<Long>) = viewModelScope.launch {
        repository.reorder(orderedIds)
    }

    fun undo(event: HabitEvent) = viewModelScope.launch {
        val day = currentDay()
        when (event) {
            is HabitEvent.Deleted -> repository.restoreDeleted(event.snapshot, event.logs, day)
            is HabitEvent.Completed -> repository.restoreLogs(
                event.snapshot.id, event.day, event.day, listOfNotNull(event.previousLog), day,
            )
            is HabitEvent.DayEdited -> repository.restoreLogs(
                event.snapshot.id, event.day, event.day, listOfNotNull(event.previousLog), day,
            )
            is HabitEvent.Reset -> repository.restoreLogs(
                event.snapshot.id, event.from, event.to, event.removedLogs, day,
            )
            // Reverts only metadata; progress and sortOrder changed since are kept, and cycles reconcile.
            is HabitEvent.Edited -> repository.revertMetadata(event.snapshot, day, System.currentTimeMillis())
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HabitTrackApp
                HabitViewModel(app.repository, app.settings)
            }
        }
    }
}

private fun Habit.sameMetadataAs(other: Habit) =
    title == other.title && description == other.description && iconName == other.iconName &&
        colorHex == other.colorHex && frequency == other.frequency && targetCount == other.targetCount &&
        goalDays == other.goalDays && timeOfDay == other.timeOfDay &&
        reminderEnabled == other.reminderEnabled && reminderHour == other.reminderHour &&
        reminderMinute == other.reminderMinute && startedAtMillis == other.startedAtMillis
