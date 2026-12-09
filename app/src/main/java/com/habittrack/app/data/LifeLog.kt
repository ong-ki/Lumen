package com.habittrack.app.data

/** Overall status of a calendar day across all habits. */
enum class DayLevel { ALL_DONE, SOME_DONE, NONE, FUTURE }

private fun HabitLog.isDoneDay(habit: Habit) =
    count > 0 && (habit.frequency == Frequency.WEEKLY || count >= target)

/**
 * Day level across habits for every day from the earliest habit/log up to [today]:
 * ALL_DONE when every daily habit that existed that day reached its target (weekly habits are
 * optional extras); SOME_DONE when anything was checked in; NONE otherwise.
 */
fun computeDayLevels(habits: List<Habit>, logs: List<HabitLog>, today: Long): Map<Long, DayLevel> {
    if (habits.isEmpty()) return emptyMap()
    val byId = habits.associateBy { it.id }
    val started = habits.associate { it.id to it.startedEpochDay() }
    val activeLogs = logs.filter { it.count > 0 }
    val logsByDay = activeLogs.groupBy { it.epochDay }
    val start = minOf(started.values.min(), activeLogs.minOfOrNull { it.epochDay } ?: today)

    val levels = HashMap<Long, DayLevel>()
    for (day in start..today) {
        val dayLogs = logsByDay[day].orEmpty()
        val eligible = habits.filter {
            it.frequency == Frequency.DAILY && (started.getValue(it.id) <= day || dayLogs.any { l -> l.habitId == it.id })
        }
        val done = dayLogs.filter { l -> byId[l.habitId]?.let { l.isDoneDay(it) } == true }.map { it.habitId }.toSet()
        levels[day] = when {
            eligible.isNotEmpty() && eligible.all { it.id in done } -> DayLevel.ALL_DONE
            dayLogs.any { it.count > 0 } -> DayLevel.SOME_DONE
            else -> DayLevel.NONE
        }
    }
    return levels
}
