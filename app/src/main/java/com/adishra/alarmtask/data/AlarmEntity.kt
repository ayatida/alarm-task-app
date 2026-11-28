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
    val isEnabled: Boolean = true,
    /** Reference photo(s) of the task, stored privately in the app. Paths are joined with "|". */
    val referencePaths: String? = null,
    val contactName: String? = null,
    val contactPhone: String? = null,
    val contactEmail: String? = null,
    /** Your own name, shown to the contact in the message. */
    val senderName: String? = null
) {
    fun referenceList(): List<String> = referencePaths?.split("|")?.filter { it.isNotBlank() }.orEmpty()
}

class Converters {
    @TypeConverter
    fun fromDays(days: List<Int>): String = days.joinToString(",")

    @TypeConverter
    fun toDays(value: String): List<Int> =
        if (value.isBlank()) emptyList() else value.split(",").mapNotNull { it.toIntOrNull() }
}
