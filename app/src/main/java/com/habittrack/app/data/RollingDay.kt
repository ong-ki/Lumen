package com.habittrack.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** One habit day: exactly 24 hours (86,400 seconds) from the habit's start instant, independent of midnight. */
const val HABIT_DAY_MILLIS = 86_400_000L

/** Upper bound on catch-up auto-done rows per habit to guard against extreme backdated timestamps. */
private const val MAX_AUTO_DONE_CYCLES = 3_650L

/** Exact number of completed 24-hour cycles elapsed since [startedAtMillis]. */
fun elapsedCycles(startedAtMillis: Long, nowMillis: Long): Long =
    ((nowMillis - startedAtMillis) / HABIT_DAY_MILLIS).coerceAtLeast(0L)

/** Position inside a habit's rolling 24-hour cycle at a given instant (pure, unit-tested). */
@androidx.compose.runtime.Immutable
data class RollingDay(
    val completed24HourDays: Int,
    val remainingMillisInCurrentDay: Long,
    val elapsedMillisInCurrentDay: Long = HABIT_DAY_MILLIS - remainingMillisInCurrentDay,
) {
    /** 1-based current cycle number (Day 1 during the first 24 hours, Day 2 after 24h, etc.). */
    val currentDayNumber: Int get() = completed24HourDays + 1

    /** "12h 30m", rounded up to the minute so it never reads "0m" before the boundary. */
    val remainingLabel: String
        get() {
            val minutes = (remainingMillisInCurrentDay + 59_999L) / 60_000L
            val h = minutes / 60
            val m = minutes % 60
            return if (h > 0) "${h}h ${m}m" else "${m}m"
        }

    /** Second-precision countdown within the current 24h cycle, e.g. "23:59:58". */
    val remainingClockLabel: String
        get() {
            val totalSeconds = ((remainingMillisInCurrentDay + 999L) / 1_000L).coerceIn(0L, 86_400L)
            return formatClockSeconds(totalSeconds)
        }

    /** Second-precision elapsed time within the current 24h cycle, e.g. "04:12:09". */
    val elapsedClockLabel: String
        get() {
            val totalSeconds = (elapsedMillisInCurrentDay / 1_000L).coerceIn(0L, 86_399L)
            return formatClockSeconds(totalSeconds)
        }
}

private fun formatClockSeconds(totalSeconds: Long): String {
    val h = totalSeconds / 3_600L
    val m = (totalSeconds % 3_600L) / 60L
    val s = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

/**
 * Formats continuous elapsed time from [startedAtMillis] cleanly as:
 * - "4d 19h 12m 3s" when >= 1 day
 * - "19h 12m 3s" when < 1 day and >= 1 hour
 * - "12m 3s" or "0m 45s" when < 1 hour
 * - "0s" if [startedAtMillis] is in the future or elapsed < 1 second.
 */
fun formatCompactElapsed(startedAtMillis: Long, nowMillis: Long): String {
    if (nowMillis <= startedAtMillis) return "0s"
    val totalSeconds = (nowMillis - startedAtMillis) / 1_000L
    if (totalSeconds <= 0L) return "0s"
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        days > 0L -> "${days}d ${hours}h ${minutes}m ${seconds}s"
        hours > 0L -> "${hours}h ${minutes}m ${seconds}s"
        else -> "${minutes}m ${seconds}s"
    }
}

@androidx.compose.runtime.Immutable
data class MilestoneTarget(val label: String, val durationMillis: Long)

val MILESTONE_TARGETS: List<MilestoneTarget> = listOf(
    MilestoneTarget("24 HOURS", 1L * HABIT_DAY_MILLIS),
    MilestoneTarget("3 DAYS", 3L * HABIT_DAY_MILLIS),
    MilestoneTarget("1 WEEK", 7L * HABIT_DAY_MILLIS),
    MilestoneTarget("2 WEEKS", 14L * HABIT_DAY_MILLIS),
    MilestoneTarget("1 MONTH", 30L * HABIT_DAY_MILLIS),
    MilestoneTarget("3 MONTHS", 90L * HABIT_DAY_MILLIS),
    MilestoneTarget("6 MONTHS", 180L * HABIT_DAY_MILLIS),
    MilestoneTarget("1 YEAR", 365L * HABIT_DAY_MILLIS),
    MilestoneTarget("2 YEARS", 730L * HABIT_DAY_MILLIS),
)

@androidx.compose.runtime.Immutable
data class MilestoneProgress(
    val label: String,
    val targetMillis: Long,
    val elapsedMillis: Long,
    val fraction: Float,
    val isUserGoal: Boolean = false,
) {
    /** True when a user-configured goal has reached 100% (`elapsedMillis >= targetMillis`). */
    val isAchieved: Boolean get() = isUserGoal && fraction >= 1f

    /** Formatted percentage value without '%': "67.1" while in progress, "100" when reached. */
    val percentNumber: String
        get() = if (fraction >= 1f) {
            "100"
        } else {
            String.format(Locale.US, "%.1f", (fraction * 100f).coerceIn(0f, 99.9f))
        }

    /** Full percentage label, e.g. "67.1%" or "100%". */
    val percentLabel: String get() = "$percentNumber%"
}

/** Uppercase label for a user-defined goal in days, e.g. "1 DAY", "7 DAYS", "30 DAYS". */
fun formatGoalLabel(goalDays: Int): String =
    if (goalDays == 1) "1 DAY" else "$goalDays DAYS"

/** True when a habit has a user goal (`goalDays > 0`) and elapsed time has reached 100% of it. */
fun isGoalAchieved(startedAtMillis: Long, goalDays: Int?, nowMillis: Long): Boolean {
    if (goalDays == null || goalDays <= 0 || startedAtMillis <= 0L) return false
    val elapsed = (nowMillis - startedAtMillis).coerceAtLeast(0L)
    return elapsed >= goalDays.toLong() * HABIT_DAY_MILLIS
}

/**
 * Selects the next progressive milestone strictly greater than total elapsed time from
 * [startedAtMillis] (capping at the 2 YEARS milestone at 100% once reached) and computes
 * exact progress fraction `0f..1f`.
 */
fun computeMilestoneProgress(startedAtMillis: Long, nowMillis: Long): MilestoneProgress {
    val elapsed = (nowMillis - startedAtMillis).coerceAtLeast(0L)
    val target = MILESTONE_TARGETS.firstOrNull { elapsed < it.durationMillis }
        ?: MILESTONE_TARGETS.last()
    val fraction = (elapsed.toDouble() / target.durationMillis.toDouble()).toFloat().coerceIn(0f, 1f)
    return MilestoneProgress(
        label = target.label,
        targetMillis = target.durationMillis,
        elapsedMillis = elapsed,
        fraction = fraction,
        isUserGoal = false,
    )
}

/**
 * Primary progress calculator for the 270° arc gauge and Focus/Achieved sync:
 * - When the user has set a Goal (`goalDays > 0`), progress is strictly
 *   `(elapsedMillis / (goalDays * 86_400_000L)).coerceIn(0f, 1f)` against that Goal.
 * - When no custom goal is set (`goalDays == null || goalDays <= 0`), falls back cleanly to
 *   [computeMilestoneProgress].
 */
fun computeGoalOrMilestoneProgress(
    startedAtMillis: Long,
    goalDays: Int?,
    nowMillis: Long,
): MilestoneProgress {
    if (goalDays == null || goalDays <= 0) {
        return computeMilestoneProgress(startedAtMillis, nowMillis)
    }
    val elapsed = (nowMillis - startedAtMillis).coerceAtLeast(0L)
    val goalMillis = goalDays.toLong() * HABIT_DAY_MILLIS
    val fraction = (elapsed.toDouble() / goalMillis.toDouble()).toFloat().coerceIn(0f, 1f)
    return MilestoneProgress(
        label = formatGoalLabel(goalDays),
        targetMillis = goalMillis,
        elapsedMillis = elapsed,
        fraction = fraction,
        isUserGoal = true,
    )
}

/** Next upcoming milestone or 100% User Goal notification instant for a habit. */
data class UpcomingMilestone(
    val triggerAtMillis: Long,
    val label: String,
    val isUserGoal: Boolean,
)

/**
 * Computes the soonest upcoming progress notification trigger strictly after [nowMillis] for a
 * habit anchored at [effectiveStartMillis], considering all progressive milestones plus the
 * habit's 100% User Goal (`goalDays * 86_400_000L`) when configured.
 */
fun nextUpcomingMilestone(
    effectiveStartMillis: Long,
    goalDays: Int?,
    nowMillis: Long,
): UpcomingMilestone? {
    if (effectiveStartMillis <= 0L) return null
    val candidates = ArrayList<UpcomingMilestone>(MILESTONE_TARGETS.size + 1)
    for (m in MILESTONE_TARGETS) {
        val triggerAt = effectiveStartMillis + m.durationMillis
        if (triggerAt > nowMillis) {
            candidates.add(UpcomingMilestone(triggerAt, m.label, isUserGoal = false))
        }
    }
    if (goalDays != null && goalDays > 0) {
        val goalTrigger = effectiveStartMillis + goalDays.toLong() * HABIT_DAY_MILLIS
        if (goalTrigger > nowMillis) {
            candidates.removeAll { it.triggerAtMillis == goalTrigger }
            candidates.add(UpcomingMilestone(goalTrigger, formatGoalLabel(goalDays), isUserGoal = true))
        }
    }
    return candidates.minByOrNull { it.triggerAtMillis }
}

fun rollingDay(startedAtMillis: Long, nowMillis: Long): RollingDay {
    val elapsed = (nowMillis - startedAtMillis).coerceAtLeast(0L)
    val inCurrent = elapsed % HABIT_DAY_MILLIS
    return RollingDay(
        completed24HourDays = (elapsed / HABIT_DAY_MILLIS).toInt(),
        remainingMillisInCurrentDay = HABIT_DAY_MILLIS - inCurrent,
        elapsedMillisInCurrentDay = inCurrent,
    )
}

fun Habit.rollingDay(nowMillis: Long): RollingDay = rollingDay(startedAtMillis, nowMillis)

/** Calendar epochDay of [startedAtMillis] in [zoneId]. */
fun startEpochDay(startedAtMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(startedAtMillis).atZone(zoneId).toLocalDate().toEpochDay()

/** Maps a 0-based rolling 24-hour cycle index to its unique epochDay key in `habit_logs`. */
fun cycleEpochDay(startedAtMillis: Long, cycleIndex: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long =
    startEpochDay(startedAtMillis, zoneId) + cycleIndex

/** Builds an epoch-millisecond timestamp on [epochDay] preserving the `HH:mm:ss` time-of-day of [referenceMillis]. */
fun anchorMillisOnDay(epochDay: Long, referenceMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
    val refTime = Instant.ofEpochMilli(referenceMillis).atZone(zoneId).toLocalTime()
    return LocalDate.ofEpochDay(epochDay).atTime(refTime).atZone(zoneId).toInstant().toEpochMilli()
}

/**
 * Computes the effective start instant for [habit] by combining [Habit.startedAtMillis] with its
 * contiguous completed run in [logs] up to the active rolling cycle at [nowMillis].
 *
 * - Walks backward from the active rolling cycle (`openCycleDay`) across all contiguous completed
 *   days (`count > 0`, meeting target for daily habits), keeping the in-progress cycle connected
 *   when the immediately preceding cycle day is completed.
 * - Preserves the exact `HH:mm:ss` time-of-day from [Habit.startedAtMillis].
 * - Extends backward when earlier contiguous days are marked in History; advances after a gap
 *   when a middle day is unmarked so elapsed time and Goal % never over-count.
 * - Falls back cleanly to [Habit.startedAtMillis] when no logs exist or no extension/break applies.
 */
fun effectiveStartedAtMillis(
    habit: Habit,
    logs: Collection<HabitLog>,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): Long {
    val rawStart = habit.startedAtMillis
    if (rawStart <= 0L || logs.isEmpty()) return rawStart

    val rawStartDay = startEpochDay(rawStart, zoneId)
    val completedCycles = elapsedCycles(rawStart, nowMillis)
    val openCycleDay = rawStartDay + completedCycles
    val minAnchorDay = if (habit.resetAtMillis > 0L) {
        startEpochDay(habit.resetAtMillis, zoneId)
    } else {
        Long.MIN_VALUE
    }

    val doneDays = HashSet<Long>(logs.size)
    var hasManualUndone = false
    for (log in logs) {
        if (log.count > 0 && (habit.frequency == Frequency.WEEKLY || log.count >= log.target)) {
            doneDays.add(log.epochDay)
        } else if (log.status == LogStatus.MANUAL_UNDONE) {
            hasManualUndone = true
        }
    }

    val anchorDay = when {
        openCycleDay >= minAnchorDay && openCycleDay in doneDays -> {
            var d = openCycleDay
            while ((d - 1L) >= minAnchorDay && (d - 1L) in doneDays) d -= 1L
            d
        }
        (openCycleDay - 1L) >= minAnchorDay && (openCycleDay - 1L) in doneDays -> {
            var d = openCycleDay - 1L
            while ((d - 1L) >= minAnchorDay && (d - 1L) in doneDays) d -= 1L
            d
        }
        openCycleDay > rawStartDay && (hasManualUndone || doneDays.isNotEmpty()) -> openCycleDay
        else -> rawStartDay
    }.coerceAtLeast(minAnchorDay)

    if (anchorDay == rawStartDay) return rawStart
    return anchorMillisOnDay(anchorDay, rawStart, zoneId)
}

/**
 * Computes new [LogStatus.AUTO_DONE] logs for every completed 24-hour cycle of [habit] up to
 * [nowMillis]. Strictly respects any existing log (including [LogStatus.MANUAL_UNDONE] and
 * [LogStatus.MANUAL_DONE]) so manual overrides are never overwritten.
 */
fun computeAutoDoneLogs(
    habit: Habit,
    existingLogsByDay: Map<Long, HabitLog>,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<HabitLog> {
    if (habit.startedAtMillis <= 0L) return emptyList()
    val completed = elapsedCycles(habit.startedAtMillis, nowMillis).coerceAtMost(MAX_AUTO_DONE_CYCLES)
    if (completed <= 0L) return emptyList()
    val baseDay = startEpochDay(habit.startedAtMillis, zoneId)
    val target = habit.targetCount.coerceAtLeast(1)
    val toInsert = ArrayList<HabitLog>()
    for (cycleIndex in 0L until completed) {
        val day = baseDay + cycleIndex
        if (existingLogsByDay.containsKey(day)) continue
        toInsert.add(
            HabitLog(
                habitId = habit.id,
                epochDay = day,
                count = target,
                target = target,
                status = LogStatus.AUTO_DONE,
            )
        )
    }
    return toInsert
}

/**
 * Result of reconciling a habit's logs against its current [Habit.startedAtMillis] at [nowMillis]:
 * - [staleAutoDoneDays]: `AUTO_DONE` epochDays that now fall before [Habit.startedAtMillis] or
 *   in an uncompleted/future cycle and must be removed. Manual logs (`MANUAL_DONE`,
 *   `MANUAL_UNDONE`) are never included.
 * - [missingAutoDoneLogs]: newly completed 24-hour cycles with no existing log to insert as
 *   `AUTO_DONE`.
 */
data class CycleReconciliation(
    val staleAutoDoneDays: List<Long>,
    val missingAutoDoneLogs: List<HabitLog>,
)

fun reconcileAutoDoneLogs(
    habit: Habit,
    existingLogs: List<HabitLog>,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): CycleReconciliation {
    if (habit.startedAtMillis <= 0L) {
        val stale = existingLogs.filter { it.status == LogStatus.AUTO_DONE }.map { it.epochDay }
        return CycleReconciliation(stale, emptyList())
    }
    val completed = elapsedCycles(habit.startedAtMillis, nowMillis).coerceAtMost(MAX_AUTO_DONE_CYCLES)
    val baseDay = startEpochDay(habit.startedAtMillis, zoneId)
    val validEndExclusive = baseDay + completed

    val staleDays = existingLogs
        .filter { it.status == LogStatus.AUTO_DONE && (it.epochDay < baseDay || it.epochDay >= validEndExclusive) }
        .map { it.epochDay }

    val staleSet = staleDays.toHashSet()
    val remainingByDay = existingLogs
        .filter { it.epochDay !in staleSet }
        .associateBy { it.epochDay }

    val missing = computeAutoDoneLogs(habit, remainingByDay, nowMillis, zoneId)
    return CycleReconciliation(staleAutoDoneDays = staleDays, missingAutoDoneLogs = missing)
}

/**
 * Returns the exact milliseconds until the soonest 24-hour cycle boundary across [habits],
 * or null if [habits] is empty.
 */
fun nextCycleBoundaryDelayMillis(habits: List<Habit>, nowMillis: Long): Long? =
    habits
        .filter { it.startedAtMillis > 0L }
        .minOfOrNull { habit ->
            if (nowMillis < habit.startedAtMillis) {
                (habit.startedAtMillis - nowMillis) + HABIT_DAY_MILLIS
            } else {
                rollingDay(habit.startedAtMillis, nowMillis).remainingMillisInCurrentDay
            }
        }

/**
 * Days counted toward the goal: logged done days, but never more than the number of full
 * 24-hour windows elapsed since start (a day counts once its window is fulfilled).
 */
fun countedGoalDays(loggedDoneDays: Int, startedAtMillis: Long, nowMillis: Long): Int =
    loggedDoneDays.coerceAtMost(rollingDay(startedAtMillis, nowMillis).completed24HourDays).coerceAtLeast(0)
