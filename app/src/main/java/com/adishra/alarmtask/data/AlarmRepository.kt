package com.adishra.alarmtask.data

import android.content.Context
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
        ReferenceStore.delete(alarm.referenceList())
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

    companion object {
        fun create(context: Context): AlarmRepository {
            val app = context.applicationContext
            return AlarmRepository(AlarmDatabase.get(app).alarmDao(), AlarmScheduler(app))
        }
    }
}
