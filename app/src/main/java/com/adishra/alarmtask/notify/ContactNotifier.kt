package com.adishra.alarmtask.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.adishra.alarmtask.R
import com.adishra.alarmtask.data.AlarmEntity
import com.adishra.alarmtask.verify.VerifyApi
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

object ContactNotifier {
    private const val CHANNEL_ID = "contact_channel"

    /**
     * Email contact: sent automatically through your backend (retried when offline).
     * Phone-only contact: shows a notification; tapping it opens the SMS app with the message ready.
     * (Apps cannot send SMS silently on Google Play, so a tap is needed.)
     */
    fun notify(context: Context, alarm: AlarmEntity, status: CompletionStatus) {
        val message = buildContactMessage(
            alarm.senderName, alarm.taskName, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date()), status
        )
        val email = alarm.contactEmail.orEmpty().trim()
        val phone = alarm.contactPhone.orEmpty().trim()
        when {
            email.isNotEmpty() && VerifyApi.isConfigured -> enqueueEmail(context, alarm.contactName.orEmpty(), email, message)
            phone.isNotEmpty() -> postSmsReminder(context, alarm.id, alarm.contactName.orEmpty(), phone, message)
        }
    }

    private fun enqueueEmail(context: Context, name: String, email: String, message: String) {
        val request = OneTimeWorkRequestBuilder<NotifyWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInputData(workDataOf("name" to name, "email" to email, "subject" to "Alarm Task update", "message" to message))
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    private fun postSmsReminder(context: Context, alarmId: Int, name: String, phone: String, message: String) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Contact updates", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).putExtra("sms_body", message)
        val pi = PendingIntent.getActivity(context, 1000 + alarmId, sms, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(
            2000 + alarmId,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle("Tell ${name.ifBlank { "your contact" }} you are done")
                .setContentText("Tap to send the message by SMS")
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
        )
    }
}

class NotifyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val email = inputData.getString("email") ?: return Result.failure()
        val ok = VerifyApi.notify(
            email,
            inputData.getString("name").orEmpty(),
            inputData.getString("subject").orEmpty(),
            inputData.getString("message").orEmpty()
        )
        return when {
            ok -> Result.success()
            runAttemptCount < 5 -> Result.retry()
            else -> Result.failure()
        }
    }
}
