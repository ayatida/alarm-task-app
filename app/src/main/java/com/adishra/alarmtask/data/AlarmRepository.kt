package com.adishra.alarmtask.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.adishra.alarmtask.scheduler.AlarmScheduler

class AlarmRepository(
    private val dao: AlarmDao,
    private val scheduler: AlarmScheduler
) {
    val alarms = dao.observeAll()

    suspend fun get(id: Int): AlarmEntity? = dao.getById(id)

    suspend fun save(alarm: AlarmEntity) {
        val id = if (alarm.id == 0) dao.insert(alarm).toInt() else {
            dao.update(alarm); alarm.id
        }
        scheduler.schedule(alarm.copy(id = id))
    }

    suspend fun setEnabled(alarm: AlarmEntity, enabled: Boolean) {
        dao.setEnabled(alarm.id, enabled)
        scheduler.schedule(alarm.copy(isEnabled = enabled)) // cancels when disabled
    }

    suspend fun delete(alarm: AlarmEntity) {
        scheduler.cancel(alarm.id)
        dao.delete(alarm)
    }

    suspend fun rescheduleAll() {
        dao.getEnabled().forEach { scheduler.schedule(it) }
    }

    /** Called when an alarm fires. Re-arms repeating alarms, disables one-shot ones. */
    suspend fun onFired(id: Int): AlarmEntity? {
        val alarm = dao.getById(id) ?: return null
        if (!alarm.isEnabled) return null
        if (alarm.repeatType == RepeatType.NONE) {
            dao.setEnabled(id, false)
            scheduler.cancel(id)
        } else {
            scheduler.schedule(alarm)
        }
        return alarm
    }

    /**
     * Called when the user successfully verifies the task.
     * Sends an SMS notification to the contact person if configured.
     */
    suspend fun markCompleted(alarm: AlarmEntity, context: Context) {
        if (alarm.contactPhone.isNotBlank()) {
            val message = buildString {
                append("✅ Task completed: ")
                append(alarm.taskName.ifBlank { "your alarm task" })
                append("\nTime: ${String.format("%02d:%02d", alarm.hour, alarm.minute)}")
                if (alarm.contactName.isNotBlank()) {
                    append("\nNotified by: ${alarm.contactName}")
                }
            }
            sendSms(context, alarm.contactPhone, message)
        }
    }

    private fun sendSms(context: Context, phone: String, message: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$phone")
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // SMS app not available; fall back to a plain send
            val fallback = Intent(Intent.ACTION_SEND).apply {
                putExtra("sms_body", message)
                type = "text/plain"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try { context.startActivity(fallback) } catch (_: Exception) { /* nothing we can do */ }
        }
    }

    companion object {
        fun create(context: Context): AlarmRepository {
            val app = context.applicationContext
            return AlarmRepository(AlarmDatabase.get(app).alarmDao(), AlarmScheduler(app))
        }
    }
}