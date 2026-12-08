package com.habittrack.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ProgressMathTest {
    private val today = LocalDate.of(2026, 12, 9).toEpochDay() // a Wednesday
    private fun createdDaysAgo(n: Long) =
        LocalDate.ofEpochDay(today - n).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun log(day: Long, c: Int, t: Int = 1) = HabitLog(1, day, c, t)

    @Test fun dailyRatioIsFractional() {
        val r = dailyRatio(listOf(DayProgress(1, 3), DayProgress(2, 1), DayProgress(0, 1)))
        assertEquals((1f / 3 + 1f + 0f) / 3, r, 1e-4f)
        assertEquals(0f, dailyRatio(emptyList()), 0f)
    }

    @Test fun weeklySumsIsoWeek() {
        val h = Habit(id = 1, title = "w", frequency = Frequency.WEEKLY, targetCount = 3)
        val mon = Frequency.WEEKLY.periodStart(today)
        val logs = listOf(log(mon - 1, 1, 3), log(mon, 1, 3), log(mon + 2, 1, 3)).associateBy { it.epochDay }
        val p = progressOn(h, logs, today)
        assertEquals(2, p.count); assertFalse(p.done)
    }

    @Test fun pillCycles() {
        assertEquals(listOf(1, 2, 3, 0), generateSequence(0) { nextPillCount(it, 3) }.drop(1).take(4).toList())
    }

    @Test fun goal() {
        assertEquals("12/30d", goalProgress(12, 30)!!.label)
        assertTrue(goalProgress(31, 30)!!.isGoalCompleted)
        assertEquals(1f, goalProgress(31, 30)!!.ratio, 0f)
        assertEquals(null, goalProgress(5, null))
    }

    @Test fun mood() {
        assertEquals(DayMood.START, moodFor(0f, 2, false))
        assertEquals(DayMood.STEP, moodFor(0.3f, 2, false))
        assertEquals(DayMood.ALMOST, moodFor(0.5f, 2, false))
        assertEquals(DayMood.DONE, moodFor(1f, 2, false))
        assertEquals(DayMood.EMPTY, moodFor(0f, 0, false))
        assertEquals(DayMood.EMPTY, moodFor(0f, 2, true))
    }

    @Test fun streakSurvivesUnfinishedToday() {
        val h = Habit(id = 1, title = "d", createdAt = createdDaysAgo(10))
        val s = computeStats(h, listOf(log(today - 1, 1), log(today - 2, 1), log(today - 5, 1), log(today - 6, 1), log(today - 7, 1)), today)
        assertEquals(2, s.currentStreak); assertEquals(3, s.bestStreak)
    }

    @Test fun streakZeroWhenTodayAndYesterdayMissed() {
        val h = Habit(id = 1, title = "d", createdAt = createdDaysAgo(10))
        assertEquals(0, computeStats(h, listOf(log(today - 2, 1)), today).currentStreak)
    }

    @Test fun streakIncludesToday() {
        val h = Habit(id = 1, title = "d", createdAt = createdDaysAgo(10))
        assertEquals(2, computeStats(h, listOf(log(today, 1), log(today - 1, 1)), today).currentStreak)
    }
}
