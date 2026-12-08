package com.example.androidexample.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.androidexample.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal const val CHANNEL_ID = "examples"
internal const val REMINDER_ID = 101
internal const val FOREGROUND_ID = 102

internal fun notificationBuilder(context: Context, title: String, body: String): NotificationCompat.Builder {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "示例通知", NotificationManager.IMPORTANCE_DEFAULT))
    val open = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    return NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title)
        .setContentText(body)
        .setContentIntent(open)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
}

/** Started only from a visible screen. A Service is not itself a worker thread. */
class StartedExampleService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    companion object {
        private val mutableStatus = MutableStateFlow("尚未运行")
        val status = mutableStatus.asStateFlow()
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        mutableStatus.value = "正在处理短任务…"
        scope.launch {
            delay(2_000)
            mutableStatus.value = "短任务已完成，服务已停止"
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}

/** Local Binder: it exists while a client is bound; no cross-process IPC. */
class BoundExampleService : Service() {
    inner class LocalBinder : Binder() { val service: BoundExampleService get() = this@BoundExampleService }
    private val binder = LocalBinder()
    private val mutableCount = MutableStateFlow(0)
    val count = mutableCount.asStateFlow()
    fun increment() { mutableCount.value += 1 }
    override fun onBind(intent: Intent?): IBinder = binder
}

/** User-started, user-visible work. It stops itself well before shortService's limit. */
class ForegroundExampleService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    companion object {
        private val mutableStatus = MutableStateFlow("尚未运行")
        val status = mutableStatus.asStateFlow()
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification: Notification = notificationBuilder(this, "前台服务示例", "正在执行 20 秒示例任务")
            .setOngoing(true).build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE else 0
        ServiceCompat.startForeground(this, FOREGROUND_ID, notification, type)
        job?.cancel()
        job = scope.launch {
            for (remaining in 20 downTo 1) {
                mutableStatus.value = "正在运行：剩余 $remaining 秒"
                delay(1_000)
            }
            mutableStatus.value = "前台任务已完成"
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }
    override fun onTimeout(startId: Int) {
        mutableStatus.value = "前台服务已达到系统时间限制"
        stopSelf(startId)
    }
    override fun onDestroy() {
        job?.cancel()
        scope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (mutableStatus.value.startsWith("正在运行")) mutableStatus.value = "前台服务已停止"
        super.onDestroy()
    }
}
