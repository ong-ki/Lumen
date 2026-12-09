package com.habittrack.app.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromFrequency(value: Frequency): String = value.name

    @TypeConverter
    fun toFrequency(value: String): Frequency = Frequency.valueOf(value)

    @TypeConverter
    fun fromTimeOfDay(value: TimeOfDay): String = value.name

    @TypeConverter
    fun toTimeOfDay(value: String): TimeOfDay =
        runCatching { TimeOfDay.valueOf(value) }.getOrDefault(TimeOfDay.ALL_DAY)

    @TypeConverter
    fun fromLogStatus(value: LogStatus): String = value.name

    @TypeConverter
    fun toLogStatus(value: String): LogStatus =
        runCatching { LogStatus.valueOf(value) }.getOrDefault(LogStatus.MANUAL_DONE)
}
