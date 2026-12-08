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

open class HabitTrackApp : Application() {
    val repository: HabitRepository by lazy {
        HabitRepository(HabitDatabase.getInstance(this).habitDao())
    }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        // Any create/edit/delete/undo or master-switch change re-aligns the alarms.
        appScope.launch {
            var known = emptySet<Long>()
            // Keyed on reminder fields only, so check-ins don't reschedule every alarm.
            combine(repository.habits, settings.notificationsEnabled) { habits, on -> habits to on }
                .distinctUntilChanged { (a, onA), (b, onB) ->
                    onA == onB && a.map { it.reminderKey() } == b.map { it.reminderKey() }
                }.collect { (habits, on) ->
                ReminderScheduler.syncAll(this@HabitTrackApp, habits, on, known)
                known = habits.map { it.id }.toSet()
            }
        }
    }
}
