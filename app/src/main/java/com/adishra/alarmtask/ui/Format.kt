package com.adishra.alarmtask.ui

import com.adishra.alarmtask.data.AlarmEntity
import com.adishra.alarmtask.data.RepeatType
import java.util.Locale

private val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
val WEEK_DAYS: List<String> get() = DAY_NAMES

/** Returns ("7:05", "AM") */
fun timeParts(hour: Int, minute: Int): Pair<String, String> {
    val h12 = if (hour % 12 == 0) 12 else hour % 12
    return String.format(Locale.getDefault(), "%d:%02d", h12, minute) to (if (hour < 12) "AM" else "PM")
}

fun formatTime(hour: Int, minute: Int): String = timeParts(hour, minute).let { "${it.first} ${it.second}" }

fun formatDays(a: AlarmEntity): String = when (a.repeatType) {
    RepeatType.NONE -> "Once"
    RepeatType.DAILY -> "Every day"
    RepeatType.WEEKLY -> when {
        a.selectedDays.size == 7 -> "Every day"
        a.selectedDays.isEmpty() -> "No days selected"
        else -> a.selectedDays.sorted().joinToString(", ") { DAY_NAMES[(it - 1).coerceIn(0, 6)] }
    }
}

fun formatRelative(triggerAt: Long, now: Long = System.currentTimeMillis()): String {
    val mins = ((triggerAt - now) / 60_000).coerceAtLeast(0)
    return when {
        mins < 1 -> "in less than a minute"
        mins < 60 -> "in $mins min"
        mins < 24 * 60 -> "in ${mins / 60} h ${mins % 60} min"
        else -> "in ${mins / (24 * 60)} d ${(mins % (24 * 60)) / 60} h"
    }
}
