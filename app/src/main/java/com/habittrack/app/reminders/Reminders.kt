package com.habittrack.app.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.habittrack.app.HabitTrackApp
import com.habittrack.app.MainActivity
import com.habittrack.app.R
import com.habittrack.app.data.Frequency
import com.habittrack.app.data.Habit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date

/** Schedules one daily alarm per habit with a reminder; alarms are keyed by habit id. */
object ReminderScheduler {
    const val CHANNEL_ID = "habit_reminders"
    const val ACTION_FIRE = "com.habittrack.app.REMINDER_FIRE"
    const val ACTION_MARK_DONE = "com.habittrack.app.REMINDER_MARK_DONE"
    const val EXTRA_HABIT_ID = "habitId"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Habit Reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    private fun fireIntent(context: Context, habitId: Long, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context, habitId.toInt(),
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_HABIT_ID, habitId),
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    fun cancel(context: Context, habitId: Long) {
        fireIntent(context, habitId, PendingIntent.FLAG_NO_CREATE)?.let {
            context.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
    }

    /** Next occurrence of hour:minute strictly after now (tomorrow if [skipToday]). */
    fun nextTrigger(hour: Int, minute: Int, now: LocalDateTime = LocalDateTime.now(), skipToday: Boolean = false): LocalDateTime {
        val todayAt = now.toLocalDate().atTime(LocalTime.of(hour, minute))
        return if (skipToday || !todayAt.isAfter(now)) todayAt.plusDays(1) else todayAt
    }

    fun schedule(context: Context, habit: Habit, skipToday: Boolean = false) {
        val h = habit.reminderHour
        val m = habit.reminderMinute
        if (!habit.reminderEnabled || h == null || m == null) return cancel(context, habit.id)
        val at = nextTrigger(h, m, skipToday = skipToday).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = fireIntent(context, habit.id, PendingIntent.FLAG_UPDATE_CURRENT)!!
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) {
            // Exact-alarm access revoked between the check and the call: fall back to inexact.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /** Brings every alarm in line with the habits and the master switch. */
    fun syncAll(context: Context, habits: List<Habit>, masterOn: Boolean, previousIds: Set<Long> = emptySet()) {
        val ids = habits.map { it.id }.toSet()
        (previousIds - ids).forEach { cancel(context, it) }
        habits.forEach { if (masterOn) schedule(context, it) else cancel(context, it.id) }
    }
}

/** Handles alarm firing, the inline Mark Done action, and restoring alarms after reboot. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as HabitTrackApp
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED ->
                        ReminderScheduler.syncAll(context, app.repository.allHabitsOnce(), app.settings.notificationsEnabled.value)
                    ReminderScheduler.ACTION_FIRE -> onFire(context, app, intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1))
                    ReminderScheduler.ACTION_MARK_DONE -> {
                        val id = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1)
                        val habit = app.repository.findHabit(id)
                        if (habit != null) {
                            val today = LocalDate.now().toEpochDay()
                            if (habit.frequency == Frequency.DAILY) app.repository.setDayCount(id, today, habit.targetCount, today)
                            else app.repository.increment(id, today)
                        }
                        com.habittrack.app.ui.components.LumenHaptics(context) { app.settings.hapticStyle.value }.success()
                        NotificationManagerCompat.from(context).cancel(id.toInt())
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun onFire(context: Context, app: HabitTrackApp, id: Long) {
        val habit = app.repository.findHabit(id) ?: return
        // Always chain the next day's alarm first.
        if (app.settings.notificationsEnabled.value) ReminderScheduler.schedule(context, habit, skipToday = true)
        else return
        if (!habit.reminderEnabled) return
        app.repository.syncAll(LocalDate.now().toEpochDay())
        if (app.repository.isCompleted(id)) return // already done today: stay quiet
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ReminderScheduler.ensureChannel(context)
        val time = DateFormat.getTimeFormat(context).format(
            Date.from(LocalDate.now().atTime(habit.reminderHour ?: 0, habit.reminderMinute ?: 0).atZone(ZoneId.systemDefault()).toInstant())
        )
        val open = PendingIntent.getActivity(
            context, id.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val done = PendingIntent.getBroadcast(
            context, id.toInt(),
            Intent(context, ReminderReceiver::class.java).setAction(ReminderScheduler.ACTION_MARK_DONE)
                .putExtra(ReminderScheduler.EXTRA_HABIT_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val custom = app.settings.customReminderMessages.value
        val body = when {
            custom.isNotEmpty() ->
                custom[Math.floorMod(LocalDate.now().toEpochDay() + id, custom.size.toLong()).toInt()] +
                    "\nTime for ${habit.title}."
            id % 2 == 0L -> "Have you finished ${habit.title} yet? Keep your streak alive."
            else -> "Ready to check off ${habit.title} for today?"
        }
        val n = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("$time · ${habit.title}")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(0, "Mark Done", done)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id.toInt(), n)
        } catch (_: SecurityException) { /* permission revoked mid-flight */ }
    }
}
