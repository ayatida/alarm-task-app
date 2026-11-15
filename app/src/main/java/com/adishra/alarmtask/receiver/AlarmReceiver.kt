package com.adishra.alarmtask.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.adishra.alarmtask.Extras
import com.adishra.alarmtask.data.AlarmRepository
import com.adishra.alarmtask.service.AlarmService
import com.adishra.alarmtask.verify.RandomTaskPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(Extras.ALARM_ID, -1)
        if (id < 0) return
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarm = AlarmRepository.create(app).onFired(id) ?: return@launch
                // If the user did not enter a custom task, assign a random physical task.
                val taskName = if (alarm.taskName.isBlank()) {
                    RandomTaskPool.random()
                } else {
                    alarm.taskName
                }
                ContextCompat.startForegroundService(
                    app,
                    Intent(app, AlarmService::class.java)
                        .putExtra(Extras.ALARM_ID, alarm.id)
                        .putExtra(Extras.TASK_NAME, taskName)
                )
            } finally {
                pending.finish()
            }
        }
    }
}