package com.habittrack.app.data

import java.time.Instant
import java.time.ZoneId

/** One period (a day for daily habits, a Mon–Sun week for weekly ones). */
data class PeriodResult(val start: Long, val count: Int, val target: Int) {
    val done: Boolean get() = count >= target
}

data class HabitStats(
    val habit: Habit,
    /** Every period from the habit's creation up to and including the current one, oldest first. */
    val periods: List<PeriodResult>,
    /** epochDay -> log, for day-level charts. */
    val logsByDay: Map<Long, HabitLog>,
    val today: Long,
    val createdDay: Long,
    val completionRate: Float,
    val currentStreak: Int,
    val bestStreak: Int,
    val completedPeriods: Int,
    val totalCheckIns: Int,
    /** Days counted toward the day goal (see HabitDao.observeDoneDayCounts). */
    val doneDays: Int,
    /** Effective start instant synchronized with contiguous completed History logs. */
    val effectiveStartedAtMillis: Long = habit.startedAtMillis,
) {
    val goalDays: Int? get() = habit.goalDays
    val goalProgress: Float get() = goalDays?.let { (doneDays.toFloat() / it).coerceIn(0f, 1f) } ?: 0f

    val unit: String get() = if (habit.frequency == Frequency.DAILY) "day" else "week"
}

fun Habit.createdEpochDay(): Long =
    Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

fun Habit.startedEpochDay(zoneId: ZoneId = ZoneId.systemDefault()): Long =
    startEpochDay(if (startedAtMillis > 0L) startedAtMillis else createdAt, zoneId)

/**
 * Derives statistics from the habit's logs, anchored strictly to [Habit.startedAtMillis].
 * A period counts as completed when its check-ins reach the target recorded for that period
 * (falling back to the habit's current target).
 *
 * When [nowMillis] is provided for a daily habit, rolling 24-hour cycle boundaries determine which
 * days are closed (`startDay until startDay + elapsedCycles`) vs. still open (`>= openStart`).
 * Open periods never break a streak or lower the completion rate when unfinished, yet count if
 * the user manually completes them.
 */
fun computeStats(
    habit: Habit,
    logs: List<HabitLog>,
    today: Long,
    nowMillis: Long? = null,
    zoneId: ZoneId = ZoneId.systemDefault(),
): HabitStats {
    val startDay = habit.startedEpochDay(zoneId)
    val earliestActiveLogDay = logs.filter { it.count > 0 }.minOfOrNull { it.epochDay } ?: Long.MAX_VALUE
    val createdDay = minOf(startDay, earliestActiveLogDay)
    val step = if (habit.frequency == Frequency.DAILY) 1L else 7L
    val firstStart = habit.frequency.periodStart(createdDay)
    val currentStart = habit.frequency.periodStart(today)

    val byPeriod = logs.groupBy { habit.frequency.periodStart(it.epochDay) }
    val periods = generateSequence(firstStart) { it + step }
        .takeWhile { it <= currentStart }
        .map { start ->
            val periodLogs = byPeriod[start].orEmpty()
            PeriodResult(
                start = start,
                count = periodLogs.sumOf { it.count },
                target = periodLogs.maxByOrNull { it.epochDay }?.target ?: habit.targetCount,
            )
        }
        .toList()

    // Determine where the still-open rolling cycle starts so an unfinished in-progress 24h cycle
    // never breaks streaks or lowers completion rate even across midnight.
    val openStart = if (nowMillis != null && habit.frequency == Frequency.DAILY && habit.startedAtMillis > 0L) {
        startDay + elapsedCycles(habit.startedAtMillis, nowMillis)
    } else {
        currentStart
    }
    val evaluated = periods.filter { it.start < openStart || it.done }
    val completed = periods.count { it.done }
    val resetBoundaryDay = if (habit.resetAtMillis > 0L && habit.frequency == Frequency.DAILY) {
        startEpochDay(habit.resetAtMillis, zoneId)
    } else {
        Long.MIN_VALUE
    }

    var best = 0
    var run = 0
    periods.forEach { p ->
        // An explicit Reset Timer starts a fresh streak boundary while preserving pre-reset Best Streak.
        if (p.start == resetBoundaryDay) run = 0
        run = if (p.done) run + 1 else 0
        best = maxOf(best, run)
    }
    val currentStreak = evaluated
        .asReversed()
        .takeWhile { it.done && it.start >= resetBoundaryDay }
        .count()
    val effectiveStart = if (nowMillis != null) {
        effectiveStartedAtMillis(habit, logs, nowMillis, zoneId)
    } else {
        habit.startedAtMillis
    }

    return HabitStats(
        habit = habit,
        periods = periods,
        logsByDay = logs.associateBy { it.epochDay },
        today = today,
        createdDay = createdDay,
        completionRate = if (evaluated.isEmpty()) 0f else completed.toFloat() / evaluated.size,
        currentStreak = currentStreak,
        bestStreak = best,
        completedPeriods = completed,
        totalCheckIns = logs.sumOf { it.count },
        doneDays = logs.count { it.count > 0 && (habit.frequency == Frequency.WEEKLY || it.count >= it.target) },
        effectiveStartedAtMillis = effectiveStart,
    )
}
