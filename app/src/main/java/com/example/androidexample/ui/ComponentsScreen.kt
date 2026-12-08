package com.example.androidexample.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidexample.platform.BoundExampleService
import com.example.androidexample.platform.ForegroundExampleService
import com.example.androidexample.platform.StartedExampleService
import com.example.androidexample.platform.scheduleReminder
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun ExampleCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
fun ComponentsScreen(viewModel: AppViewModel) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val network by viewModel.network.collectAsStateWithLifecycle()
    val started by StartedExampleService.status.collectAsStateWithLifecycle()
    val foreground by ForegroundExampleService.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var shouldBind by remember { mutableStateOf(false) }
    var boundService by remember { mutableStateOf<BoundExampleService?>(null) }
    val emptyCount = remember { MutableStateFlow(0) }
    val count by (boundService?.count ?: emptyCount).collectAsStateWithLifecycle()

    DisposableEffect(appContext, shouldBind) {
        var bound = false
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                boundService = (binder as? BoundExampleService.LocalBinder)?.service
            }
            override fun onServiceDisconnected(name: ComponentName?) { boundService = null }
        }
        if (shouldBind) {
            bound = appContext.bindService(Intent(appContext, BoundExampleService::class.java), connection, Context.BIND_AUTO_CREATE)
            if (!bound) viewModel.message("服务绑定失败")
        }
        onDispose {
            if (bound) appContext.unbindService(connection)
            boundService = null
        }
    }

    fun queueReminder() {
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            scheduleReminder(context.applicationContext)
            viewModel.message("已安排提醒，通常约 5 秒后发送")
        } else viewModel.message("通知已关闭，请在系统设置中开启")
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) queueReminder() else viewModel.message("未授予通知权限")
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.export(uri, tasks)
    }
    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importTasks(uri)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("每一项都可以实际操作；代码按平台组件和功能分组。", style = MaterialTheme.typography.bodyMedium)
        ExampleCard("Activity、页面与 Intent") {
            Text("应用使用单 Activity、多页面导航；清单支持编辑、深链接、搜索、对话框和状态恢复。")
        }
        ExampleCard("启动型 Service") {
            Text("仅在页面可见时启动短任务；Service 自身不是工作线程。长期后台任务使用 WorkManager。")
            Text(started)
            OutlinedButton(onClick = {
                runCatching { context.startService(Intent(context, StartedExampleService::class.java)) }
                    .onFailure { viewModel.message("启动失败：${it.localizedMessage}") }
            }) { Text("运行短任务") }
        }
        ExampleCard("绑定型 Service") {
            Text("绑定后通过本地 Binder 访问服务；解除绑定后服务会销毁。")
            Text(if (boundService == null) "未连接" else "已连接，计数：$count")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { shouldBind = !shouldBind }) { Text(if (shouldBind) "解除绑定" else "绑定服务") }
                Button(onClick = { boundService?.increment() }, enabled = boundService != null) { Text("计数 +1") }
            }
        }
        ExampleCard("前台 Service") {
            Text("从可见页面启动、有持续通知；20 秒后自动停止。Android 14+ 使用 shortService 类型。")
            Text(foreground)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    runCatching { ContextCompat.startForegroundService(context, Intent(context, ForegroundExampleService::class.java)) }
                        .onFailure { viewModel.message("启动失败：${it.localizedMessage}") }
                }) { Text("启动") }
                OutlinedButton(onClick = { context.stopService(Intent(context, ForegroundExampleService::class.java)) }) { Text("停止") }
            }
        }
        ExampleCard("WorkManager、通知和广播接收器") {
            Text("安排一次可延迟的后台提醒；通知按钮通过私有 BroadcastReceiver 再推迟 10 分钟。")
            Button(onClick = {
                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else queueReminder()
            }) { Text("发送测试提醒") }
        }
        ExampleCard("ContentProvider、文件与分享") {
            Text("使用系统文件选择器导入或导出 JSON；分享时通过私有 FileProvider 授权读取缓存文件。")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { export.launch("android-example.json") }) { Text("导出") }
                OutlinedButton(onClick = { importFile.launch(arrayOf("application/json", "text/plain")) }) { Text("导入") }
                OutlinedButton(onClick = {
                    scope.launch {
                        runCatching {
                            val file = withContext(Dispatchers.IO) {
                                File(context.cacheDir, "shared/tasks.txt").apply {
                                    parentFile?.mkdirs()
                                    writeText(tasks.joinToString("\n") { "${if (it.done) "☑" else "☐"} ${it.title}" })
                                }
                            }
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                            val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            context.startActivity(Intent.createChooser(intent, "分享清单"))
                        }.onFailure { viewModel.message("分享失败：${it.localizedMessage}") }
                    }
                }) { Text("分享") }
            }
        }
        ExampleCard("网络与异步操作") {
            Text("通过 HTTPS 请求 example.com；无网络或请求失败时显示错误。")
            Text(network)
            OutlinedButton(onClick = { viewModel.checkNetwork() }, enabled = network != "正在连接…") { Text("检查连接") }
        }
    }
}
