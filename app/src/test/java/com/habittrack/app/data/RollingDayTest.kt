package com.habittrack.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class RollingDayTest {
    private val start = 1_700_000_000_000L
    private val h = 3_600_000L
    private val sec = 1_000L
    private val utc = ZoneOffset.UTC

    @Test fun startInstantIsDayZeroWithFullWindow() {
        val r = rollingDay(start, start)
        assertEquals(0, r.completed24HourDays)
        assertEquals(1, r.currentDayNumber)
        assertEquals(HABIT_DAY_MILLIS, r.remainingMillisInCurrentDay)
        assertEquals("24:00:00", r.remainingClockLabel)
        assertEquals("00:00:00", r.elapsedClockLabel)
    }

    @Test fun oneMillisBeforeBoundaryStillDayZero() {
        val r = rollingDay(start, start + HABIT_DAY_MILLIS - 1)
        assertEquals(0, r.completed24HourDays)
        assertEquals(1L, r.remainingMillisInCurrentDay)
        assertEquals("1m", r.remainingLabel)
        assertEquals("00:00:01", r.remainingClockLabel)
        assertEquals("23:59:59", r.elapsedClockLabel)
    }

    @Test fun exactBoundaryCompletesDay() {
        val r = rollingDay(start, start + HABIT_DAY_MILLIS)
        assertEquals(1, r.completed24HourDays)
        assertEquals(2, r.currentDayNumber)
        assertEquals(HABIT_DAY_MILLIS, r.remainingMillisInCurrentDay)
    }

    @Test fun secondPrecisionClockLabels() {
        val r = rollingDay(start, start + 2 * sec)
        assertEquals("23:59:58", r.remainingClockLabel)
        assertEquals("00:00:02", r.elapsedClockLabel)

        val r2 = rollingDay(start, start + 4 * h + 12 * 60 * sec + 9 * sec)
        assertEquals("04:12:09", r2.elapsedClockLabel)
        assertEquals("19:47:51", r2.remainingClockLabel)
    }

    @Test fun fortyEightHoursIsTwoDays() {
        assertEquals(2, rollingDay(start, start + 48 * h).completed24HourDays)
        assertEquals(2, rollingDay(start, start + 71 * h).completed24HourDays)
    }

    @Test fun clockBeforeStartClampsToZero() {
        val r = rollingDay(start, start - 5 * h)
        assertEquals(0, r.completed24HourDays)
        assertEquals(HABIT_DAY_MILLIS, r.remainingMillisInCurrentDay)
    }

    @Test fun remainingLabel() {
        assertEquals("12h 30m", rollingDay(start, start + 11 * h + 30 * 60_000L).remainingLabel)
    }

    @Test fun goalDaysCappedByElapsedWindows() {
        assertEquals(0, countedGoalDays(1, start, start + 23 * h))
        assertEquals(1, countedGoalDays(1, start, start + 24 * h))
        assertEquals(2, countedGoalDays(2, start, start + 100 * h))
        assertEquals(1, countedGoalDays(1, start, start + 100 * h))
    }

    @Test fun autoDoneTriggersAtExactly86400Seconds() {
        val habit = Habit(id = 7L, title = "Read", targetCount = 2, startedAtMillis = start)

        // 86,399 seconds: cycle 0 is NOT complete yet
        val beforeBoundary = computeAutoDoneLogs(habit, emptyMap(), start + 86_399L * sec, utc)
        assertTrue(beforeBoundary.isEmpty())

        // Exactly 86,400 seconds: cycle 0 completes and is marked AUTO_DONE
        val atBoundary = computeAutoDoneLogs(habit, emptyMap(), start + 86_400L * sec, utc)
        assertEquals(1, atBoundary.size)
        val log = atBoundary.single()
        assertEquals(7L, log.habitId)
        assertEquals(cycleEpochDay(start, 0L, utc), log.epochDay)
        assertEquals(2, log.count)
        assertEquals(2, log.target)
        assertEquals(LogStatus.AUTO_DONE, log.status)
    }

    @Test fun autoDoneRespectsManualUndoneOverride() {
        val habit = Habit(id = 9L, title = "Run", targetCount = 1, startedAtMillis = start)
        val day0 = cycleEpochDay(start, 0L, utc)
        val day1 = cycleEpochDay(start, 1L, utc)
        val day2 = cycleEpochDay(start, 2L, utc)

        // User manually unchecked day 0 and manually completed day 1; 3 full cycles have elapsed
        val existing = mapOf(
            day0 to HabitLog(9L, day0, count = 0, target = 1, status = LogStatus.MANUAL_UNDONE),
            day1 to HabitLog(9L, day1, count = 1, target = 1, status = LogStatus.MANUAL_DONE),
        )
        val toInsert = computeAutoDoneLogs(habit, existing, start + 3L * HABIT_DAY_MILLIS, utc)

        // Only day 2 should be auto-completed; day 0 (MANUAL_UNDONE) and day 1 (MANUAL_DONE) stay untouched
        assertEquals(1, toInsert.size)
        assertEquals(day2, toInsert.single().epochDay)
        assertEquals(LogStatus.AUTO_DONE, toInsert.single().status)
    }

    @Test fun nextCycleBoundaryDelayPicksSoonestHabit() {
        val h1 = Habit(id = 1L, title = "A", startedAtMillis = start)
        val h2 = Habit(id = 2L, title = "B", startedAtMillis = start + 10 * sec)
        val now = start + HABIT_DAY_MILLIS - 5 * sec
        assertEquals(5 * sec, nextCycleBoundaryDelayMillis(listOf(h1, h2), now))
    }

    @Test fun compactElapsedFormatsAllRangesAndClampsFuture() {
        assertEquals("0s", formatCompactElapsed(start, start - 5 * sec))
        assertEquals("0s", formatCompactElapsed(start, start))
        assertEquals("0m 45s", formatCompactElapsed(start, start + 45 * sec))
        assertEquals("12m 3s", formatCompactElapsed(start, start + 12 * 60 * sec + 3 * sec))
        assertEquals("19h 12m 3s", formatCompactElapsed(start, start + 19 * h + 12 * 60 * sec + 3 * sec))
        assertEquals(
            "4d 19h 12m 3s",
            formatCompactElapsed(start, start + 4L * HABIT_DAY_MILLIS + 19 * h + 12 * 60 * sec + 3 * sec),
        )
    }

    @Test fun progressiveMilestonesAdvanceAndComputeExactPercentage() {
        // 12 hours -> 50.0% of 24 HOURS
        val m0 = computeMilestoneProgress(start, start + 12 * h)
        assertEquals("24 HOURS", m0.label)
        assertEquals("50.0%", m0.percentLabel)
        assertEquals(0.5f, m0.fraction, 1e-4f)

        // 4d 19h 12m 3s -> 68.6% of 1 WEEK (7d)
        val mWeek = computeMilestoneProgress(
            start,
            start + 4L * HABIT_DAY_MILLIS + 19 * h + 12 * 60 * sec + 3 * sec,
        )
        assertEquals("1 WEEK", mWeek.label)
        assertEquals("68.6%", mWeek.percentLabel)

        // Exactly 7 days -> rolls into 2 WEEKS at 50.0%
        val mTwoWeeks = computeMilestoneProgress(start, start + 7L * HABIT_DAY_MILLIS)
        assertEquals("2 WEEKS", mTwoWeeks.label)
        assertEquals("50.0%", mTwoWeeks.percentLabel)

        // Beyond 2 YEARS -> caps at 2 YEARS and 100%
        val mMax = computeMilestoneProgress(start, start + 800L * HABIT_DAY_MILLIS)
        assertEquals("2 YEARS", mMax.label)
        assertEquals("100%", mMax.percentLabel)
        assertEquals(1f, mMax.fraction, 0f)
    }

    @Test fun userGoalDrivesProgressPercentageAndAchievementAt100Percent() {
        // 7-day goal after 4d 16h 44m 0s -> ~67.1% of 7 DAYS, not yet achieved
        val elapsed671 = 4L * HABIT_DAY_MILLIS + 16 * h + 44 * 60 * sec
        val p = computeGoalOrMilestoneProgress(start, goalDays = 7, nowMillis = start + elapsed671)
        assertEquals("7 DAYS", p.label)
        assertEquals("67.1%", p.percentLabel)
        assertEquals(true, p.isUserGoal)
        assertEquals(false, p.isAchieved)
        assertEquals(false, isGoalAchieved(start, 7, start + 7L * HABIT_DAY_MILLIS - sec))

        // At exact 7 days -> 100% achieved
        val achieved = computeGoalOrMilestoneProgress(start, goalDays = 7, nowMillis = start + 7L * HABIT_DAY_MILLIS)
        assertEquals("7 DAYS", achieved.label)
        assertEquals("100%", achieved.percentLabel)
        assertEquals(1f, achieved.fraction, 0f)
        assertEquals(true, achieved.isAchieved)
        assertEquals(true, isGoalAchieved(start, 7, start + 7L * HABIT_DAY_MILLIS))

        // Beyond 7 days (e.g. 10 days elapsed) -> still capped cleanly at 100%
        val beyond = computeGoalOrMilestoneProgress(start, goalDays = 7, nowMillis = start + 10L * HABIT_DAY_MILLIS)
        assertEquals("100%", beyond.percentLabel)
        assertEquals(1f, beyond.fraction, 0f)
        assertEquals(true, beyond.isAchieved)

        // 1-day goal uses singular "1 DAY"
        val singleDay = computeGoalOrMilestoneProgress(start, goalDays = 1, nowMillis = start + 12 * h)
        assertEquals("1 DAY", singleDay.label)
        assertEquals("50.0%", singleDay.percentLabel)

        // No custom goal (null or <= 0) falls back to progressive milestones and never auto-achieves
        val ongoing = computeGoalOrMilestoneProgress(start, goalDays = null, nowMillis = start + 12 * h)
        assertEquals("24 HOURS", ongoing.label)
        assertEquals("50.0%", ongoing.percentLabel)
        assertEquals(false, ongoing.isUserGoal)
        assertEquals(false, isGoalAchieved(start, null, start + 100L * HABIT_DAY_MILLIS))
        assertEquals(false, isGoalAchieved(start, 0, start + 100L * HABIT_DAY_MILLIS))
    }

    @Test fun pastStartTimeProducesMatchingAutoDoneAndStatsWithoutOffByOne() {
        // Started Dec 6 21:00 UTC; now is Dec 9 20:00 UTC -> 2d 23h elapsed (2 full cycles, Day 3 open)
        val started = java.time.LocalDateTime.of(2026, 12, 6, 21, 0, 0).toInstant(utc).toEpochMilli()
        val now = java.time.LocalDateTime.of(2026, 12, 9, 20, 0, 0).toInstant(utc).toEpochMilli()
        val today = java.time.LocalDate.of(2026, 12, 9).toEpochDay()
        val habit = Habit(id = 11L, title = "Focus", targetCount = 1, createdAt = now, startedAtMillis = started)

        val rec = reconcileAutoDoneLogs(habit, emptyList(), now, utc)
        assertTrue(rec.staleAutoDoneDays.isEmpty())
        assertEquals(2, rec.missingAutoDoneLogs.size)
        assertEquals(listOf(LogStatus.AUTO_DONE, LogStatus.AUTO_DONE), rec.missingAutoDoneLogs.map { it.status })

        // Stats anchored to startedAtMillis + nowMillis must report 2 completed, streak 2, 100% rate
        // (the still-open 23-hour cycle 2 must NOT break the streak or lower the completion rate).
        val stats = computeStats(habit, rec.missingAutoDoneLogs, today, nowMillis = now, zoneId = utc)
        assertEquals(2, stats.completedPeriods)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.bestStreak)
        assertEquals(1f, stats.completionRate, 1e-4f)
        assertEquals(2, stats.doneDays)
        assertEquals(3, rollingDay(started, now).currentDayNumber)
    }

    @Test fun movingStartTimeForwardCleansStaleAutoDoneAndUpdatesStats() {
        val oldStart = java.time.LocalDateTime.of(2026, 12, 4, 10, 0, 0).toInstant(utc).toEpochMilli()
        val newStart = java.time.LocalDateTime.of(2026, 12, 8, 10, 0, 0).toInstant(utc).toEpochMilli()
        val now = java.time.LocalDateTime.of(2026, 12, 9, 12, 0, 0).toInstant(utc).toEpochMilli()
        val today = java.time.LocalDate.of(2026, 12, 9).toEpochDay()

        val initialHabit = Habit(id = 12L, title = "Walk", targetCount = 1, startedAtMillis = oldStart)
        val initialAuto = reconcileAutoDoneLogs(initialHabit, emptyList(), now, utc).missingAutoDoneLogs
        assertEquals(5, initialAuto.size) // Dec 4, 5, 6, 7, 8

        // Move start time forward to Dec 8 10:00 (only 1 full cycle: Dec 8)
        val movedHabit = initialHabit.copy(startedAtMillis = newStart)
        val rec = reconcileAutoDoneLogs(movedHabit, initialAuto, now, utc)

        // Dec 4, 5, 6, 7 are stale AUTO_DONE and removed; Dec 8 stays; no missing logs
        assertEquals(4, rec.staleAutoDoneDays.size)
        assertTrue(rec.missingAutoDoneLogs.isEmpty())

        val staleSet = rec.staleAutoDoneDays.toSet()
        val finalLogs = initialAuto.filter { it.epochDay !in staleSet } + rec.missingAutoDoneLogs
        assertEquals(1, finalLogs.size)
        assertEquals(cycleEpochDay(newStart, 0L, utc), finalLogs.single().epochDay)

        val stats = computeStats(movedHabit, finalLogs, today, nowMillis = now, zoneId = utc)
        assertEquals(1, stats.completedPeriods)
        assertEquals(1, stats.currentStreak)
        assertEquals(1f, stats.completionRate, 1e-4f)
    }

    @Test fun movingStartTimeBackwardAddsElapsedAutoDoneWhileRespectingManualUndone() {
        val oldStart = java.time.LocalDateTime.of(2026, 12, 8, 10, 0, 0).toInstant(utc).toEpochMilli()
        val newStart = java.time.LocalDateTime.of(2026, 12, 5, 10, 0, 0).toInstant(utc).toEpochMilli()
        val now = java.time.LocalDateTime.of(2026, 12, 9, 12, 0, 0).toInstant(utc).toEpochMilli()
        val today = java.time.LocalDate.of(2026, 12, 9).toEpochDay()

        // User had manually unchecked Dec 8 (MANUAL_UNDONE)
        val dec8 = java.time.LocalDate.of(2026, 12, 8).toEpochDay()
        val existing = listOf(HabitLog(13L, dec8, count = 0, target = 1, status = LogStatus.MANUAL_UNDONE))

        // Move start time backward to Dec 5 10:00 (4 full cycles: Dec 5, 6, 7, 8)
        val movedHabit = Habit(id = 13L, title = "Study", targetCount = 1, startedAtMillis = newStart)
        val rec = reconcileAutoDoneLogs(movedHabit, existing, now, utc)

        // Manual override on Dec 8 is NOT deleted and NOT overwritten; Dec 5, 6, 7 are added as AUTO_DONE
        assertTrue(rec.staleAutoDoneDays.isEmpty())
        assertEquals(3, rec.missingAutoDoneLogs.size)
        assertTrue(rec.missingAutoDoneLogs.none { it.epochDay == dec8 })

        val finalLogs = existing + rec.missingAutoDoneLogs
        val stats = computeStats(movedHabit, finalLogs, today, nowMillis = now, zoneId = utc)
        assertEquals(3, stats.completedPeriods)
        assertEquals(0, stats.currentStreak) // Dec 8 was manually undone
        assertEquals(3, stats.bestStreak)    // Dec 5, 6, 7
        assertEquals(0.75f, stats.completionRate, 1e-4f)
    }

    @Test fun effectiveStartExtendsBackwardForContiguousHistoryLogs() {
        // startedAtMillis = Dec 8 00:00:00 UTC, now = Dec 9 20:39:53 UTC
        val dec8Start = java.time.LocalDateTime.of(2026, 12, 8, 0, 0, 0).toInstant(utc).toEpochMilli()
        val dec1Start = java.time.LocalDateTime.of(2026, 12, 1, 0, 0, 0).toInstant(utc).toEpochMilli()
        val now = java.time.LocalDateTime.of(2026, 12, 9, 20, 39, 53).toInstant(utc).toEpochMilli()
        val today = java.time.LocalDate.of(2026, 12, 9).toEpochDay()

        val habit = Habit(id = 20L, title = "Habit", targetCount = 1, goalDays = 14, startedAtMillis = dec8Start)
        val dec1 = java.time.LocalDate.of(2026, 12, 1).toEpochDay()
        val dec8 = java.time.LocalDate.of(2026, 12, 8).toEpochDay()
        val logs = (dec1..dec8).map { day ->
            HabitLog(20L, day, count = 1, target = 1, status = if (day == dec8) LogStatus.AUTO_DONE else LogStatus.MANUAL_DONE)
        }

        val effStart = effectiveStartedAtMillis(habit, logs, now, utc)
        assertEquals(dec1Start, effStart)
        assertEquals("8d 20h 39m 53s", formatCompactElapsed(effStart, now))
        assertEquals(9, rollingDay(effStart, now).currentDayNumber)

        val goalProg = computeGoalOrMilestoneProgress(effStart, habit.goalDays, now)
        assertEquals("14 DAYS", goalProg.label)
        assertEquals("63.3%", goalProg.percentLabel)

        val stats = computeStats(habit, logs, today, nowMillis = now, zoneId = utc)
        assertEquals(dec1, stats.createdDay)
        assertEquals(dec1Start, stats.effectiveStartedAtMillis)
        assertEquals(8, stats.currentStreak)
        assertEquals(1f, stats.completionRate, 1e-4f)
    }

    @Test fun effectiveStartIgnoresNonContiguousOlderDayWithGap() {
        val dec8Start = java.time.LocalDateTime.of(2026, 12, 8, 0, 0, 0).toInstant(utc).toEpochMilli()
        val now = java.time.LocalDateTime.of(2026, 12, 9, 20, 39, 53).toInstant(utc).toEpochMilli()
        val habit = Habit(id = 21L, title = "Habit", targetCount = 1, startedAtMillis = dec8Start)

        val dec1 = java.time.LocalDate.of(2026, 12, 1).toEpochDay()
        val dec8 = java.time.LocalDate.of(2026, 12, 8).toEpochDay()
        // Gap on Dec 2..7 -> Dec 1 must NOT inflate the current run
        val logs = listOf(
            HabitLog(21L, dec1, count = 1, target = 1, status = LogStatus.MANUAL_DONE),
            HabitLog(21L, dec8, count = 1, target = 1, status = LogStatus.AUTO_DONE),
        )

        val effStart = effectiveStartedAtMillis(habit, logs, now, utc)
        assertEquals(dec8Start, effStart)
        assertEquals("1d 20h 39m 53s", formatCompactElapsed(effStart, now))
    }

    @Test fun effectiveStartTrimsAtBreakWhenMiddleDayUnmarked() {
        val dec1Start = java.time.LocalDateTime.of(2026, 12, 1, 0, 0, 0).toInstant(utc).toEpochMilli()
        val dec6Start = java.time.LocalDateTime.of(2026, 12, 6, 0, 0, 0).toInstant(utc).toEpochMilli()
        val dec9Start = java.time.LocalDateTime.of(2026, 12, 9, 0, 0, 0).toInstant(utc).toEpochMilli()
        val now = java.time.LocalDateTime.of(2026, 12, 9, 20, 39, 53).toInstant(utc).toEpochMilli()
        val habit = Habit(id = 22L, title = "Habit", targetCount = 1, startedAtMillis = dec1Start)

        val dec1 = java.time.LocalDate.of(2026, 12, 1).toEpochDay()
        val dec5 = java.time.LocalDate.of(2026, 12, 5).toEpochDay()
        val dec8 = java.time.LocalDate.of(2026, 12, 8).toEpochDay()

        // Unmark Dec 5 in the middle -> unbroken run starts on Dec 6 (3d 20h 39m 53s, Day 4)
        val logsWithDec5Break = (dec1..dec8).map { day ->
            if (day == dec5) HabitLog(22L, day, count = 0, target = 1, status = LogStatus.MANUAL_UNDONE)
            else HabitLog(22L, day, count = 1, target = 1, status = LogStatus.AUTO_DONE)
        }
        val effAfterDec5Break = effectiveStartedAtMillis(habit, logsWithDec5Break, now, utc)
        assertEquals(dec6Start, effAfterDec5Break)
        assertEquals("3d 20h 39m 53s", formatCompactElapsed(effAfterDec5Break, now))
        assertEquals(4, rollingDay(effAfterDec5Break, now).currentDayNumber)

        // Unmark Dec 8 (most recent completed cycle) -> unbroken run restarts on Dec 9 (20h 39m 53s, Day 1)
        val logsWithDec8Break = (dec1..dec8).map { day ->
            if (day == dec8) HabitLog(22L, day, count = 0, target = 1, status = LogStatus.MANUAL_UNDONE)
            else HabitLog(22L, day, count = 1, target = 1, status = LogStatus.AUTO_DONE)
        }
        val effAfterDec8Break = effectiveStartedAtMillis(habit, logsWithDec8Break, now, utc)
        assertEquals(dec9Start, effAfterDec8Break)
        assertEquals("20h 39m 53s", formatCompactElapsed(effAfterDec8Break, now))
        assertEquals(1, rollingDay(effAfterDec8Break, now).currentDayNumber)
    }

    @Test fun nextUpcomingMilestoneSchedulesMilestonesAndUserGoal() {
        // Brand-new habit with 7-day goal -> next trigger is 24 HOURS milestone
        val m1 = nextUpcomingMilestone(start, goalDays = 7, nowMillis = start + 10 * sec)!!
        assertEquals(start + HABIT_DAY_MILLIS, m1.triggerAtMillis)
        assertEquals("24 HOURS", m1.label)
        assertEquals(false, m1.isUserGoal)

        // At 4 days with 5-day custom goal -> next trigger is the 5 DAYS user goal (before 1 WEEK)
        val mGoal5 = nextUpcomingMilestone(start, goalDays = 5, nowMillis = start + 4L * HABIT_DAY_MILLIS)!!
        assertEquals(start + 5L * HABIT_DAY_MILLIS, mGoal5.triggerAtMillis)
        assertEquals("5 DAYS", mGoal5.label)
        assertEquals(true, mGoal5.isUserGoal)

        // At 4 days with 7-day goal -> coincides with 1 WEEK, prefers Goal Achieved notification
        val mGoal7 = nextUpcomingMilestone(start, goalDays = 7, nowMillis = start + 4L * HABIT_DAY_MILLIS)!!
        assertEquals(start + 7L * HABIT_DAY_MILLIS, mGoal7.triggerAtMillis)
        assertEquals("7 DAYS", mGoal7.label)
        assertEquals(true, mGoal7.isUserGoal)

        // Beyond 2 YEARS -> returns null
        assertEquals(null, nextUpcomingMilestone(start, goalDays = 7, nowMillis = start + 800L * HABIT_DAY_MILLIS))
    }

    @Test fun resetTimerStartsAtZeroWhilePreservingBestStreakFromCompletedYesterday() {
        val resetInstant = java.time.LocalDateTime.of(2026, 12, 9, 21, 24, 0).toInstant(utc).toEpochMilli()
        val dec6 = java.time.LocalDate.of(2026, 12, 6).toEpochDay()
        val dec7 = java.time.LocalDate.of(2026, 12, 7).toEpochDay()
        val dec8 = java.time.LocalDate.of(2026, 12, 8).toEpochDay()
        val dec9 = java.time.LocalDate.of(2026, 12, 9).toEpochDay()
        val dec10 = java.time.LocalDate.of(2026, 12, 10).toEpochDay()

        // Dec 6, 7, 8 were completed; user taps Reset Timer on Dec 9 21:24:00
        val resetHabit = Habit(
            id = 30L,
            title = "Focus",
            targetCount = 1,
            goalDays = 7,
            startedAtMillis = resetInstant,
            resetAtMillis = resetInstant,
        )
        val historicalLogs = listOf(
            HabitLog(30L, dec6, count = 1, target = 1, status = LogStatus.MANUAL_DONE),
            HabitLog(30L, dec7, count = 1, target = 1, status = LogStatus.MANUAL_DONE),
            HabitLog(30L, dec8, count = 1, target = 1, status = LogStatus.MANUAL_DONE),
        )

        // Immediately after reset on Dec 9: 0s elapsed, 0.0% goal, Current streak = 0, Best streak = 3
        val effAtReset = effectiveStartedAtMillis(resetHabit, historicalLogs, resetInstant, utc)
        assertEquals(resetInstant, effAtReset)
        assertEquals("0s", formatCompactElapsed(effAtReset, resetInstant))
        assertEquals("0.0%", computeGoalOrMilestoneProgress(effAtReset, 7, resetInstant).percentLabel)

        val statsAtReset = computeStats(resetHabit, historicalLogs, dec9, nowMillis = resetInstant, zoneId = utc)
        assertEquals(0, statsAtReset.currentStreak)
        assertEquals(3, statsAtReset.bestStreak)
        assertEquals(resetInstant, statsAtReset.effectiveStartedAtMillis)

        // 24 hours + 10 seconds later (Dec 10 21:24:10): Dec 9 completes as AUTO_DONE.
        // Effective start must stay on Dec 9 (NOT bridge back across reset into Dec 6..8!),
        // Current streak = 1, Best streak remains 3.
        val nextDayNow = resetInstant + HABIT_DAY_MILLIS + 10 * sec
        val logsNextDay = historicalLogs + HabitLog(30L, dec9, count = 1, target = 1, status = LogStatus.AUTO_DONE)
        val effNextDay = effectiveStartedAtMillis(resetHabit, logsNextDay, nextDayNow, utc)
        assertEquals(resetInstant, effNextDay)
        assertEquals("1d 0h 0m 10s", formatCompactElapsed(effNextDay, nextDayNow))

        val statsNextDay = computeStats(resetHabit, logsNextDay, dec10, nowMillis = nextDayNow, zoneId = utc)
        assertEquals(1, statsNextDay.currentStreak)
        assertEquals(3, statsNextDay.bestStreak)
    }
}
