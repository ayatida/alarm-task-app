package com.adishra.alarmtask.notify

enum class CompletionStatus { COMPLETED, SKIPPED }

fun buildContactMessage(sender: String?, task: String, timeText: String, status: CompletionStatus): String {
    val who = sender?.trim().takeUnless { it.isNullOrEmpty() } ?: "Your contact"
    return when (status) {
        CompletionStatus.COMPLETED -> "$who completed the task “$task” at $timeText (checked with the Alarm Task camera)."
        CompletionStatus.SKIPPED -> "$who switched off the alarm for “$task” at $timeText with Emergency dismiss, without a completed task check."
    }
}
