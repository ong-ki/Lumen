package com.habittrack.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Tracks how a day's log was set so the 24-hour Auto-Done engine never overwrites
 * an explicit user override (such as manually unchecking an auto-completed day).
 */
enum class LogStatus {
    /** Automatically marked Done when a 24-hour rolling cycle completed. */
    AUTO_DONE,
    /** Explicitly marked Done (or incremented) by the user. */
    MANUAL_DONE,
    /** Explicitly unchecked / cleared by the user; Auto-Done must never overwrite this. */
    MANUAL_UNDONE,
}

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
    @ColumnInfo(defaultValue = "MANUAL_DONE")
    val status: LogStatus = LogStatus.MANUAL_DONE,
)

/** First day of the period that contains [today]: the day itself, or that week's Monday. */
fun Frequency.periodStart(today: Long): Long = when (this) {
    Frequency.DAILY -> today
    Frequency.WEEKLY -> LocalDate.ofEpochDay(today)
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .toEpochDay()
}
