package com.adishra.alarmtask.verify

/** Passes only after several "task is being performed" answers in a row, so one lucky frame is not enough. */
class VerifyTracker(private val needed: Int = 2, private val minConfidence: Double = 0.7) {
    var streak = 0
        private set

    /** Returns true when the task is considered verified. */
    fun onResult(performed: Boolean, confidence: Double): Boolean {
        streak = if (performed && confidence >= minConfidence) streak + 1 else 0
        return streak >= needed
    }
}
