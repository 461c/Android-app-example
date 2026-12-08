package com.example.androidexample.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidexample.data.Task
import com.example.androidexample.data.TaskFilter
import com.example.androidexample.data.filterTasks

@Composable
fun TasksScreen(viewModel: AppViewModel, openTask: (Long) -> Unit) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(TaskFilter.ALL.name) }
    val filter = TaskFilter.valueOf(filterName)
    var toDelete by remember { mutableStateOf<Task?>(null) }
    val filtered = remember(tasks, query, filter) { filterTasks(tasks, query, filter) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("搜索标题或备注") }, singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(TaskFilter.ALL to "全部", TaskFilter.ACTIVE to "未完成", TaskFilter.DONE to "已完成").forEach { (value, label) ->
                FilterChip(selected = filter == value, onClick = { filterName = value.name }, label = { Text(label) })
            }
        }
        if (filtered.isEmpty()) {
            Text("没有匹配的待办。点右下角 + 添加。", Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { task ->
                Card(Modifier.fillMaxWidth().clickable { openTask(task.id) }) {
                    Row(Modifier.fillMaxWidth().padding(8.dp)) {
                        Checkbox(checked = task.done, onCheckedChange = { viewModel.setDone(task, it) })
                        Column(Modifier.weight(1f).padding(top = 12.dp)) {
                            Text(task.title, style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (task.done) TextDecoration.LineThrough else null)
                            if (task.note.isNotBlank()) Text(task.note, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { toDelete = task }) { Icon(Icons.Default.Delete, contentDescription = "删除 ${task.title}") }
                    }
                }
            }
        }
    }
    toDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { toDelete = null }, title = { Text("删除待办？") },
            text = { Text(task.title) },
            confirmButton = { TextButton(onClick = { viewModel.delete(task); toDelete = null }) { Text("删除") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("取消") } },
        )
    }
}

@Composable
fun TaskEditor(viewModel: AppViewModel, id: Long, goBack: () -> Unit) {
    var title by rememberSaveable(id) { mutableStateOf("") }
    var note by rememberSaveable(id) { mutableStateOf("") }
    var done by rememberSaveable(id) { mutableStateOf(false) }
    var createdAt by rememberSaveable(id) { mutableLongStateOf(System.currentTimeMillis()) }
    var loaded by rememberSaveable(id) { mutableStateOf(id == 0L) }
    var missing by rememberSaveable(id) { mutableStateOf(false) }
    LaunchedEffect(id) {
        if (!loaded) {
            val task = viewModel.getTask(id)
            if (task == null) missing = true else {
                title = task.title; note = task.note; done = task.done; createdAt = task.createdAt
            }
            loaded = true
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            !loaded -> Text("正在加载…")
            missing -> Text("待办不存在或已被删除。")
            else -> {
                OutlinedTextField(title, { if (it.length <= 120) title = it }, Modifier.fillMaxWidth(),
                    label = { Text("标题（必填）") }, singleLine = true, isError = title.isNotEmpty() && title.isBlank())
                OutlinedTextField(note, { if (it.length <= 4000) note = it }, Modifier.fillMaxWidth(),
                    label = { Text("备注") }, minLines = 4)
                Row {
                    Checkbox(checked = done, onCheckedChange = { done = it })
                    Text("已完成", Modifier.padding(top = 14.dp))
                }
                Button(onClick = {
                    viewModel.save(Task(id = id, title = title.trim(), note = note, done = done, createdAt = createdAt))
                    goBack()
                }, enabled = title.isNotBlank()) { Text("保存") }
            }
        }
    }
}
