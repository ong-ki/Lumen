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
import com.habittrack.app.data.HabitLog
import com.habittrack.app.data.QuoteCategory
import com.habittrack.app.data.effectiveStartedAtMillis
import com.habittrack.app.data.nextUpcomingMilestone
import com.habittrack.app.ui.components.appleEmojiUnicodeFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * Schedules background alarms for:
 * 1. Per-habit daily reminders (`habit_reminders`)
 * 2. Habit Progress & Milestone / 100% Goal notifications (`lumen_progress`)
 * 3. Daily Motivation quote-of-the-day notifications (`lumen_motivation`)
 */
object ReminderScheduler {
    const val CHANNEL_ID = "habit_reminders"
    const val CHANNEL_PROGRESS = "lumen_progress"
    const val CHANNEL_MOTIVATION = "lumen_motivation"

    const val ACTION_FIRE = "com.habittrack.app.REMINDER_FIRE"
    const val ACTION_MARK_DONE = "com.habittrack.app.REMINDER_MARK_DONE"
    const val ACTION_PROGRESS_FIRE = "com.habittrack.app.PROGRESS_FIRE"
    const val ACTION_MOTIVATION_FIRE = "com.habittrack.app.MOTIVATION_FIRE"

    const val EXTRA_HABIT_ID = "habitId"
    const val EXTRA_MILESTONE_LABEL = "milestoneLabel"
    const val EXTRA_IS_USER_GOAL = "isUserGoal"

    private const val PROGRESS_RC_OFFSET = 100_000
    private const val MOTIVATION_RC = 900_001

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Habit Reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        if (nm.getNotificationChannel(CHANNEL_PROGRESS) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_PROGRESS,
                    "Progress & Milestones",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Notifications when you reach habit milestones and goals"
                }
            )
        }
        if (nm.getNotificationChannel(CHANNEL_MOTIVATION) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_MOTIVATION,
                    "Daily Motivation",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Daily quote of the day from your motivation list"
                }
            )
        }
    }

    private fun scheduleAlarm(context: Context, triggerAtMillis: Long, pi: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } catch (_: SecurityException) {
            // Exact-alarm access revoked between the check and the call: fall back to inexact.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    // ── Per-habit Reminders ──────────────────────────────────────────────────

    private fun fireIntent(context: Context, habitId: Long, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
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
        val pi = fireIntent(context, habit.id, PendingIntent.FLAG_UPDATE_CURRENT)!!
        scheduleAlarm(context, at, pi)
    }

    /** Brings every per-habit alarm in line with the habits and the master switch. */
    fun syncAll(context: Context, habits: List<Habit>, masterOn: Boolean, previousIds: Set<Long> = emptySet()) {
        val ids = habits.map { it.id }.toSet()
        (previousIds - ids).forEach { cancel(context, it) }
        habits.forEach { if (masterOn) schedule(context, it) else cancel(context, it.id) }
    }

    // ── Progress & Milestone Notifications ───────────────────────────────────

    private fun progressIntent(
        context: Context,
        habitId: Long,
        label: String = "",
        isUserGoal: Boolean = false,
        flags: Int,
    ): PendingIntent? = PendingIntent.getBroadcast(
        context,
        PROGRESS_RC_OFFSET + habitId.toInt(),
        Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_PROGRESS_FIRE)
            .putExtra(EXTRA_HABIT_ID, habitId)
            .putExtra(EXTRA_MILESTONE_LABEL, label)
            .putExtra(EXTRA_IS_USER_GOAL, isUserGoal),
        flags or PendingIntent.FLAG_IMMUTABLE,
    )

    fun cancelProgress(context: Context, habitId: Long) {
        progressIntent(context, habitId, flags = PendingIntent.FLAG_NO_CREATE)?.let {
            context.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
    }

    fun scheduleProgress(
        context: Context,
        habit: Habit,
        habitLogs: Collection<HabitLog>,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val effStart = effectiveStartedAtMillis(habit, habitLogs, nowMillis)
        val next = nextUpcomingMilestone(effStart, habit.goalDays, nowMillis)
        if (next == null) {
            cancelProgress(context, habit.id)
            return
        }
        val pi = progressIntent(
            context = context,
            habitId = habit.id,
            label = next.label,
            isUserGoal = next.isUserGoal,
            flags = PendingIntent.FLAG_UPDATE_CURRENT,
        )!!
        scheduleAlarm(context, next.triggerAtMillis, pi)
    }

    fun syncProgressAll(
        context: Context,
        habits: List<Habit>,
        allLogs: List<HabitLog>,
        enabled: Boolean,
        previousIds: Set<Long> = emptySet(),
    ) {
        val ids = habits.map { it.id }.toSet()
        (previousIds - ids).forEach { cancelProgress(context, it) }
        if (!enabled) {
            habits.forEach { cancelProgress(context, it.id) }
            return
        }
        val logsByHabit = allLogs.groupBy { it.habitId }
        val now = System.currentTimeMillis()
        habits.forEach { habit ->
            scheduleProgress(context, habit, logsByHabit[habit.id].orEmpty(), now)
        }
    }

    // ── Daily Motivation Notifications ───────────────────────────────────────

    private fun motivationIntent(context: Context, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context,
            MOTIVATION_RC,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_MOTIVATION_FIRE),
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    fun cancelDailyMotivation(context: Context) {
        motivationIntent(context, PendingIntent.FLAG_NO_CREATE)?.let {
            context.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
    }

    fun scheduleDailyMotivation(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        skipToday: Boolean = false,
    ) {
        if (!enabled) {
            cancelDailyMotivation(context)
            return
        }
        val at = nextTrigger(hour, minute, skipToday = skipToday)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val pi = motivationIntent(context, PendingIntent.FLAG_UPDATE_CURRENT)!!
        scheduleAlarm(context, at, pi)
    }

    internal fun formatPrettyMilestone(label: String): String =
        label.lowercase(Locale.US)
            .split(" ")
            .joinToString(" ") { word -> word.replaceFirstChar { it.titlecase(Locale.US) } }

    internal fun progressNotificationId(habitId: Long): Int = PROGRESS_RC_OFFSET + habitId.toInt()
    internal const val MOTIVATION_NOTIFICATION_ID = MOTIVATION_RC
}

/** Handles reminder alarms, milestone/goal progress alarms, daily motivation quotes, and boot restore. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as HabitTrackApp
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                        val habits = app.repository.allHabitsOnce()
                        val logs = app.repository.allLogsOnce()
                        ReminderScheduler.syncAll(context, habits, app.settings.notificationsEnabled.value)
                        ReminderScheduler.syncProgressAll(
                            context,
                            habits,
                            logs,
                            app.settings.progressNotificationsEnabled.value,
                        )
                        ReminderScheduler.scheduleDailyMotivation(
                            context,
                            app.settings.dailyMotivationEnabled.value,
                            app.settings.dailyMotivationHour.value,
                            app.settings.dailyMotivationMinute.value,
                        )
                    }
                    ReminderScheduler.ACTION_FIRE ->
                        onFire(context, app, intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1))
                    ReminderScheduler.ACTION_PROGRESS_FIRE ->
                        onProgressFire(
                            context = context,
                            app = app,
                            habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1),
                            label = intent.getStringExtra(ReminderScheduler.EXTRA_MILESTONE_LABEL).orEmpty(),
                            isUserGoal = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_USER_GOAL, false),
                        )
                    ReminderScheduler.ACTION_MOTIVATION_FIRE ->
                        onMotivationFire(context, app)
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

    private fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openAppIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private suspend fun onProgressFire(
        context: Context,
        app: HabitTrackApp,
        habitId: Long,
        label: String,
        isUserGoal: Boolean,
    ) {
        if (!app.settings.progressNotificationsEnabled.value) return
        val habit = app.repository.findHabit(habitId) ?: return
        val logs = app.repository.allLogsFor(habitId)
        // Chain the next upcoming milestone strictly after this trigger instant.
        ReminderScheduler.scheduleProgress(context, habit, logs, nowMillis = System.currentTimeMillis() + 1_500L)
        if (!hasNotificationPermission(context)) return

        ReminderScheduler.ensureChannel(context)
        val pretty = ReminderScheduler.formatPrettyMilestone(label.ifBlank { "Milestone" })
        val habitEmoji = appleEmojiUnicodeFor(habit.iconName)
        val title = if (isUserGoal) {
            "🏆 ${habit.title} · Goal Achieved!"
        } else {
            "$habitEmoji ${habit.title} · $pretty Milestone Reached!"
        }
        val body = if (isUserGoal) {
            "You reached your $pretty goal on ${habit.title}. Amazing consistency!"
        } else {
            "You've stayed consistent on ${habit.title} for $pretty. Keep going!"
        }
        val notifId = ReminderScheduler.progressNotificationId(habitId)
        val n = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context, notifId))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notifId, n)
        } catch (_: SecurityException) { /* permission revoked mid-flight */ }
    }

    private fun onMotivationFire(context: Context, app: HabitTrackApp) {
        if (!app.settings.dailyMotivationEnabled.value) return
        // Chain tomorrow's daily motivation alarm first.
        ReminderScheduler.scheduleDailyMotivation(
            context = context,
            enabled = true,
            hour = app.settings.dailyMotivationHour.value,
            minute = app.settings.dailyMotivationMinute.value,
            skipToday = true,
        )
        if (!hasNotificationPermission(context)) return

        ReminderScheduler.ensureChannel(context)
        val quote = app.settings.drawNextDailyMotivationQuote()
        val categoryEmoji = when (quote.category) {
            QuoteCategory.NOFAP -> "🛡️"
            QuoteCategory.MEDITATION -> "🧘"
            QuoteCategory.HEALTH -> "💪"
            QuoteCategory.CUSTOM -> "✨"
        }
        val title = "$categoryEmoji Daily Motivation · ${quote.category.notificationTag}"
        val notifId = ReminderScheduler.MOTIVATION_NOTIFICATION_ID
        val n = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_MOTIVATION)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(quote.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(quote.text))
            .setContentIntent(openAppIntent(context, notifId))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notifId, n)
        } catch (_: SecurityException) { /* permission revoked mid-flight */ }
    }

    private suspend fun onFire(context: Context, app: HabitTrackApp, id: Long) {
        val habit = app.repository.findHabit(id) ?: return
        // Always chain the next day's alarm first.
        if (app.settings.notificationsEnabled.value) ReminderScheduler.schedule(context, habit, skipToday = true)
        else return
        if (!habit.reminderEnabled) return
        app.repository.syncAll(LocalDate.now().toEpochDay())
        if (app.repository.isCompleted(id)) return // already done today: stay quiet
        if (!hasNotificationPermission(context)) return
        ReminderScheduler.ensureChannel(context)
        val time = DateFormat.getTimeFormat(context).format(
            Date.from(LocalDate.now().atTime(habit.reminderHour ?: 0, habit.reminderMinute ?: 0).atZone(ZoneId.systemDefault()).toInstant())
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
            .setContentTitle("${appleEmojiUnicodeFor(habit.iconName)} $time · ${habit.title}")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent(context, id.toInt()))
            .setAutoCancel(true)
            .addAction(0, "Mark Done", done)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id.toInt(), n)
        } catch (_: SecurityException) { /* permission revoked mid-flight */ }
    }
}
