package com.habittrack.app

import android.app.Application
import com.habittrack.app.data.HabitDatabase
import com.habittrack.app.data.HabitRepository
import com.habittrack.app.data.SettingsRepository
import com.habittrack.app.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private fun com.habittrack.app.data.Habit.reminderKey() = listOf(id, reminderEnabled, reminderHour, reminderMinute)
private fun com.habittrack.app.data.Habit.progressKey() = listOf(id, title, startedAtMillis, resetAtMillis, goalDays, frequency, targetCount)

open class HabitTrackApp : Application() {
    val repository: HabitRepository by lazy {
        HabitRepository(HabitDatabase.getInstance(this).habitDao())
    }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        // 1. Per-habit reminders: any create/edit/delete/undo or master-switch change re-aligns alarms.
        appScope.launch {
            var known = emptySet<Long>()
            combine(repository.habits, settings.notificationsEnabled) { habits, on -> habits to on }
                .distinctUntilChanged { (a, onA), (b, onB) ->
                    onA == onB && a.map { it.reminderKey() } == b.map { it.reminderKey() }
                }.collect { (habits, on) ->
                    ReminderScheduler.syncAll(this@HabitTrackApp, habits, on, known)
                    known = habits.map { it.id }.toSet()
                }
        }
        // 2. Progress & Milestone notifications: re-aligns whenever habits, History logs, or toggle change.
        appScope.launch {
            var knownProgress = emptySet<Long>()
            combine(
                repository.habits,
                repository.observeAllLogs(),
                settings.progressNotificationsEnabled,
            ) { habits, logs, enabled -> Triple(habits, logs, enabled) }
                .distinctUntilChanged { (hA, lA, eA), (hB, lB, eB) ->
                    eA == eB && hA.map { it.progressKey() } == hB.map { it.progressKey() } && lA == lB
                }.collect { (habits, logs, enabled) ->
                    ReminderScheduler.syncProgressAll(this@HabitTrackApp, habits, logs, enabled, knownProgress)
                    knownProgress = habits.map { it.id }.toSet()
                }
        }
        // 3. Daily Motivation notifications: re-aligns whenever toggle or chosen time changes.
        appScope.launch {
            combine(
                settings.dailyMotivationEnabled,
                settings.dailyMotivationHour,
                settings.dailyMotivationMinute,
            ) { enabled, hour, minute -> Triple(enabled, hour, minute) }
                .distinctUntilChanged()
                .collect { (enabled, hour, minute) ->
                    ReminderScheduler.scheduleDailyMotivation(this@HabitTrackApp, enabled, hour, minute)
                }
        }
    }
}
