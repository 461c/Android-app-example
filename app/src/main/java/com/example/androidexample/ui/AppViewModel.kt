package com.example.androidexample.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidexample.data.AppRepository
import com.example.androidexample.data.Settings
import com.example.androidexample.data.Task
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = AppRepository(app)
    val tasks = repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val settings = repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()
    private val _network = MutableStateFlow("尚未检查")
    val network = _network.asStateFlow()

    suspend fun getTask(id: Long) = repository.get(id)
    fun save(task: Task) = perform("已保存") { repository.save(task) }
    fun setDone(task: Task, done: Boolean) = perform(null) { repository.setDone(task.id, done) }
    fun delete(task: Task) = perform("已删除") { repository.delete(task.id) }
    fun setTheme(theme: String) = perform(null) { repository.setTheme(theme) }
    fun setDynamicColor(enabled: Boolean) = perform(null) { repository.setDynamicColor(enabled) }
    fun export(uri: Uri, current: List<Task>) = perform("导出成功") { repository.export(uri, current) }
    fun importTasks(uri: Uri) = viewModelScope.launch {
        runCatching { repository.importTasks(uri) }
            .onSuccess { _messages.emit("已导入 $it 条；原有数据保留") }
            .onFailure { _messages.emit("导入失败：${it.localizedMessage ?: "文件格式无效"}") }
    }
    fun message(text: String) { _messages.tryEmit(text) }

    fun checkNetwork() = viewModelScope.launch {
        _network.value = "正在连接…"
        _network.value = withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL("https://example.com/").openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = 10_000
                    connection.readTimeout = 10_000
                    "连接完成：HTTP ${connection.responseCode}"
                } finally { connection.disconnect() }
            }.getOrElse { "连接失败：${it.localizedMessage ?: "请检查网络"}" }
        }
    }

    private fun perform(success: String?, block: suspend () -> Unit) = viewModelScope.launch {
        runCatching { block() }
            .onSuccess { if (success != null) _messages.emit(success) }
            .onFailure { _messages.emit("操作失败：${it.localizedMessage ?: "未知错误"}") }
    }
}
