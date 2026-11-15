package com.adishra.alarmtask.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

enum class RepeatType { NONE, DAILY, WEEKLY }

/** selectedDays uses ISO numbering: 1 = Monday ... 7 = Sunday. Only used when repeatType == WEEKLY. */
@Entity(tableName = "alarms")
@TypeConverters(Converters::class)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val taskName: String,
    val repeatType: RepeatType = RepeatType.NONE,
    val selectedDays: List<Int> = emptyList(),
    val isEnabled: Boolean = true,
    /** If blank, a random physical task is assigned at alarm time. */
    val taskType: String = "",
    /** Contact person to notify after task completion. Blank = no notification. */
    val contactName: String = "",
    val contactPhone: String = ""
)

class Converters {
    @TypeConverter
    fun fromDays(days: List<Int>): String = days.joinToString(",")

    @TypeConverter
    fun toDays(value: String): List<Int> =
        if (value.isBlank()) emptyList() else value.split(",").mapNotNull { it.toIntOrNull() }
}