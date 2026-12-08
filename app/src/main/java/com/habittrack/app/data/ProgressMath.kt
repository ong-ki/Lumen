package com.habittrack.app.data

/** Count and target for one habit, anchored to a selected day (pure, unit-tested). */
@androidx.compose.runtime.Immutable
data class DayProgress(val count: Int, val target: Int) {
    val ratio: Float get() = if (target <= 0) 0f else (count.toFloat() / target).coerceIn(0f, 1f)
    val done: Boolean get() = target > 0 && count >= target
}

/**
 * Daily habits: that day's log. Weekly habits: the sum across the ISO week (Mon–Sun)
 * containing [day], against the week's target.
 */
fun progressOn(habit: Habit, logs: Map<Long, HabitLog>, day: Long): DayProgress =
    if (habit.frequency == Frequency.WEEKLY) {
        val start = Frequency.WEEKLY.periodStart(day)
        val week = (start..start + 6).mapNotNull { logs[it] }
        DayProgress(week.sumOf { it.count }, week.maxByOrNull { it.epochDay }?.target ?: habit.targetCount)
    } else {
        val log = logs[day]
        DayProgress(log?.count ?: 0, log?.target ?: habit.targetCount)
    }

/** Fractional completion: sum(min(c/t, 1)) / active habits; 0 when nothing is active. */
fun dailyRatio(progress: List<DayProgress>): Float =
    if (progress.isEmpty()) 0f else progress.sumOf { it.ratio.toDouble() }.toFloat() / progress.size

/** Next count when a pill is tapped: 0 → 1 → … → target → 0. */
fun nextPillCount(count: Int, target: Int): Int = if (count >= target.coerceAtLeast(1)) 0 else count + 1

data class GoalProgress(val doneDays: Int, val goalDays: Int) {
    val ratio: Float get() = (doneDays.toFloat() / goalDays).coerceIn(0f, 1f)
    val isGoalCompleted: Boolean get() = doneDays >= goalDays
    val label: String get() = if (isGoalCompleted) "Goal Met ✓" else "$doneDays/${goalDays}d"
}

fun goalProgress(doneDays: Int, goalDays: Int?): GoalProgress? =
    goalDays?.takeIf { it > 0 }?.let { GoalProgress(doneDays.coerceAtLeast(0), it) }

/** Header mood bucket for the selected day's ratio. */
enum class DayMood { EMPTY, START, STEP, ALMOST, DONE }

fun moodFor(ratio: Float, activeHabits: Int, future: Boolean): DayMood = when {
    activeHabits == 0 || future -> DayMood.EMPTY
    ratio >= 0.999f -> DayMood.DONE
    ratio >= 0.5f -> DayMood.ALMOST
    ratio > 0f -> DayMood.STEP
    else -> DayMood.START
}
