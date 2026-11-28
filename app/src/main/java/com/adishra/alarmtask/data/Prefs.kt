package com.adishra.alarmtask.data

import android.content.Context

object Prefs {
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("alarm_task_prefs", Context.MODE_PRIVATE)

    /** The user agreed that a few camera frames are sent to the analysis server when an alarm rings. */
    fun aiConsent(c: Context): Boolean = p(c).getBoolean("ai_consent", false)
    fun setAiConsent(c: Context, value: Boolean) = p(c).edit().putBoolean("ai_consent", value).apply()
}
