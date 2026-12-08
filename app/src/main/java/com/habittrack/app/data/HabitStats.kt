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
) {
    val goalDays: Int? get() = habit.goalDays
    val goalProgress: Float get() = goalDays?.let { (doneDays.toFloat() / it).coerceIn(0f, 1f) } ?: 0f

    val unit: String get() = if (habit.frequency == Frequency.DAILY) "day" else "week"
}

fun Habit.createdEpochDay(): Long =
    Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

/**
 * Derives statistics from the habit's logs. A period counts as completed when its check-ins
 * reach the target recorded for that period (falling back to the habit's current target).
 * The current, still-open period never breaks a streak or lowers the completion rate.
 */
fun computeStats(habit: Habit, logs: List<HabitLog>, today: Long): HabitStats {
    val createdDay = minOf(habit.createdEpochDay(), logs.minOfOrNull { it.epochDay } ?: Long.MAX_VALUE)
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

    val current = periods.lastOrNull()
    val closed = if (current != null && !current.done) periods.dropLast(1) else periods
    val completed = periods.count { it.done }

    var best = 0
    var run = 0
    periods.forEach { p ->
        run = if (p.done) run + 1 else 0
        best = maxOf(best, run)
    }
    val currentStreak = closed.asReversed().takeWhile { it.done }.count()

    return HabitStats(
        habit = habit,
        periods = periods,
        logsByDay = logs.associateBy { it.epochDay },
        today = today,
        createdDay = createdDay,
        completionRate = if (closed.isEmpty()) 0f else completed.toFloat() / closed.size,
        currentStreak = currentStreak,
        bestStreak = best,
        completedPeriods = completed,
        totalCheckIns = logs.sumOf { it.count },
        doneDays = logs.count { it.count > 0 && (habit.frequency == Frequency.WEEKLY || it.count >= it.target) },
    )
}
