package com.adishra.alarmtask.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.adishra.alarmtask.Extras
import com.adishra.alarmtask.MainActivity
import com.adishra.alarmtask.data.AlarmEntity
import com.adishra.alarmtask.data.RepeatType
import com.adishra.alarmtask.receiver.AlarmReceiver
import java.time.ZonedDateTime

class AlarmScheduler(private val context: Context) {

    private val am = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

    /** Schedules (or cancels, if disabled). Returns the trigger time, or null if nothing was scheduled. */
    fun schedule(alarm: AlarmEntity): Long? {
        if (!alarm.isEnabled) { cancel(alarm.id); return null }
        val triggerAt = nextTriggerMillis(alarm) ?: run { cancel(alarm.id); return null }
        if (!canScheduleExact()) return null

        // IMPORTANT: the "show" intent must open the app. It must NOT be the receiver intent,
        // otherwise tapping the status-bar alarm icon would fire the alarm ("random ringing").
        val showIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), operationIntent(alarm.id, PendingIntent.FLAG_UPDATE_CURRENT)!!)
        return triggerAt
    }

    fun cancel(id: Int) {
        operationIntent(id, PendingIntent.FLAG_NO_CREATE)?.let {
            am.cancel(it)
            it.cancel()
        }
    }

    // The Room id is the request code, so every alarm owns a unique PendingIntent.
    private fun operationIntent(id: Int, flag: Int): PendingIntent? = PendingIntent.getBroadcast(
        context, id,
        Intent(context, AlarmReceiver::class.java).putExtra(Extras.ALARM_ID, id),
        flag or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        /** Pure function (easy to unit test): next time this alarm should ring, strictly after [now]. */
        fun nextTriggerMillis(alarm: AlarmEntity, now: ZonedDateTime = ZonedDateTime.now()): Long? {
            val weekly = alarm.repeatType == RepeatType.WEEKLY
            val days = alarm.selectedDays.toSet()
            if (weekly && days.isEmpty()) return null
            for (offset in 0..7) {
                val date = now.toLocalDate().plusDays(offset.toLong())
                if (weekly && date.dayOfWeek.value !in days) continue
                val candidate = date.atTime(alarm.hour, alarm.minute).atZone(now.zone)
                if (candidate.isAfter(now)) return candidate.toInstant().toEpochMilli()
            }
            return null
        }
    }
}
