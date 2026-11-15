package com.adishra.alarmtask.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.adishra.alarmtask.Extras
import com.adishra.alarmtask.data.AlarmRepository
import com.adishra.alarmtask.service.AlarmService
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
                ContextCompat.startForegroundService(
                    app,
                    Intent(app, AlarmService::class.java)
                        .putExtra(Extras.ALARM_ID, alarm.id)
                        .putExtra(Extras.TASK_NAME, alarm.taskName)
                )
            } finally {
                pending.finish()
            }
        }
    }
}
