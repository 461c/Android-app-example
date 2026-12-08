package com.example.androidexample.platform

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

fun scheduleReminder(context: Context, delay: Long = 5, unit: TimeUnit = TimeUnit.SECONDS): Operation {
    val request = OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(delay, unit).build()
    return WorkManager.getInstance(context).enqueueUniqueWork("example-reminder", ExistingWorkPolicy.REPLACE, request)
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.failure()
        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) return Result.failure()
        val snooze = PendingIntent.getBroadcast(
            applicationContext, 0, Intent(applicationContext, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = notificationBuilder(applicationContext, "待办提醒", "打开应用查看待办清单")
            .setAutoCancel(true)
            .addAction(0, "10 分钟后再提醒", snooze)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(REMINDER_ID, notification)
        return Result.success()
    }
}

/** An explicit, private broadcast from the notification action. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        try {
            val operation = scheduleReminder(context.applicationContext, 10, TimeUnit.MINUTES)
            NotificationManagerCompat.from(context).cancel(REMINDER_ID)
            operation.result.addListener({ pending.finish() }, ContextCompat.getMainExecutor(context))
        } catch (error: Exception) {
            pending.finish()
            throw error
        }
    }
}
