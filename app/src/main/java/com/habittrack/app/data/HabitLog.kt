package com.habittrack.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Progress recorded for one habit on one calendar day ([epochDay] = LocalDate.toEpochDay()).
 * [target] is the habit's targetCount at the time, so history renders faithfully even if
 * the target is edited later.
 */
@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "epochDay"],
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("epochDay")],
)
data class HabitLog(
    val habitId: Long,
    val epochDay: Long,
    val count: Int,
    val target: Int,
)

/** First day of the period that contains [today]: the day itself, or that week's Monday. */
fun Frequency.periodStart(today: Long): Long = when (this) {
    Frequency.DAILY -> today
    Frequency.WEEKLY -> LocalDate.ofEpochDay(today)
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .toEpochDay()
}
