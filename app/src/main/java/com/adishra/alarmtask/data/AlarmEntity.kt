package com.adishra.alarmtask.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class RepeatType { NONE, DAILY, WEEKLY }

/** selectedDays uses ISO numbering: 1 = Monday ... 7 = Sunday. Only used when repeatType == WEEKLY. */
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val taskName: String,
    val repeatType: RepeatType = RepeatType.NONE,
    val selectedDays: List<Int> = emptyList(),
    val isEnabled: Boolean = true
)

class Converters {
    @TypeConverter
    fun fromDays(days: List<Int>): String = days.joinToString(",")

    @TypeConverter
    fun toDays(value: String): List<Int> =
        if (value.isBlank()) emptyList() else value.split(",").mapNotNull { it.toIntOrNull() }
}
