package com.habittrack.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Frequency { DAILY, WEEKLY }

/** When in the day a habit is done; ALL_DAY habits have no particular slot. */
enum class TimeOfDay(val label: String) {
    ALL_DAY("All Day"), MORNING("Morning"), AFTERNOON("Afternoon"), EVENING("Evening")
}

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val iconName: String = "fire",
    val colorHex: String = "#6750A4",
    val frequency: Frequency = Frequency.DAILY,
    val targetCount: Int = 1,
    val currentCount: Int = 0,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Position in the user's custom list order (ascending). */
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
    /** Target number of completed days (7/30/60/90); null = ongoing, no end goal. */
    @ColumnInfo(defaultValue = "NULL") val goalDays: Int? = null,
    @ColumnInfo(defaultValue = "ALL_DAY") val timeOfDay: TimeOfDay = TimeOfDay.ALL_DAY,
    /** Daily reminder at reminderHour:reminderMinute (local time) when enabled. */
    @ColumnInfo(defaultValue = "0") val reminderEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "NULL") val reminderHour: Int? = null,
    @ColumnInfo(defaultValue = "NULL") val reminderMinute: Int? = null,
    /** Exact start instant; the habit's rolling 24-hour days are counted from here. */
    @ColumnInfo(defaultValue = "0") val startedAtMillis: Long = System.currentTimeMillis(),
    /** Explicit Reset Timer boundary (0L = never reset); preserves earlier logs for Best Streak. */
    @ColumnInfo(defaultValue = "0") val resetAtMillis: Long = 0L,
)

/** Goal presets offered in the editor; null = ongoing. */
val GoalDayOptions: List<Int?> = listOf(null, 7, 14, 30, 90)

/** Completed-day count for one habit (see HabitDao.observeDoneDayCounts). */
data class HabitDayCount(val habitId: Long, val days: Int)
