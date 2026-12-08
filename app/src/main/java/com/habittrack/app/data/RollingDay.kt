package com.habittrack.app.data

/** One habit day: exactly 24 hours from the habit's start instant, independent of midnight. */
const val HABIT_DAY_MILLIS = 86_400_000L

/** Position inside a habit's rolling 24-hour cycle at a given instant (pure, unit-tested). */
@androidx.compose.runtime.Immutable
data class RollingDay(val completed24HourDays: Int, val remainingMillisInCurrentDay: Long) {
    /** "12h 30m", rounded up to the minute so it never reads "0m" before the boundary. */
    val remainingLabel: String
        get() {
            val minutes = (remainingMillisInCurrentDay + 59_999L) / 60_000L
            val h = minutes / 60
            val m = minutes % 60
            return if (h > 0) "${h}h ${m}m" else "${m}m"
        }
}

fun rollingDay(startedAtMillis: Long, nowMillis: Long): RollingDay {
    val elapsed = (nowMillis - startedAtMillis).coerceAtLeast(0L)
    return RollingDay(
        completed24HourDays = (elapsed / HABIT_DAY_MILLIS).toInt(),
        remainingMillisInCurrentDay = HABIT_DAY_MILLIS - (elapsed % HABIT_DAY_MILLIS),
    )
}

fun Habit.rollingDay(nowMillis: Long): RollingDay = rollingDay(startedAtMillis, nowMillis)

/**
 * Days counted toward the goal: logged done days, but never more than the number of full
 * 24-hour windows elapsed since start (a day counts once its window is fulfilled).
 */
fun countedGoalDays(loggedDoneDays: Int, startedAtMillis: Long, nowMillis: Long): Int =
    loggedDoneDays.coerceAtMost(rollingDay(startedAtMillis, nowMillis).completed24HourDays).coerceAtLeast(0)
