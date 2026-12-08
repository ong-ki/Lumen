package com.habittrack.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RollingDayTest {
    private val start = 1_700_000_000_000L
    private val h = 3_600_000L

    @Test fun startInstantIsDayZeroWithFullWindow() {
        val r = rollingDay(start, start)
        assertEquals(0, r.completed24HourDays)
        assertEquals(HABIT_DAY_MILLIS, r.remainingMillisInCurrentDay)
    }

    @Test fun oneMillisBeforeBoundaryStillDayZero() {
        val r = rollingDay(start, start + HABIT_DAY_MILLIS - 1)
        assertEquals(0, r.completed24HourDays)
        assertEquals(1L, r.remainingMillisInCurrentDay)
        assertEquals("1m", r.remainingLabel)
    }

    @Test fun exactBoundaryCompletesDay() {
        val r = rollingDay(start, start + HABIT_DAY_MILLIS)
        assertEquals(1, r.completed24HourDays)
        assertEquals(HABIT_DAY_MILLIS, r.remainingMillisInCurrentDay)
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
}
