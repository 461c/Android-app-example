package com.example.androidexample.ui

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsScreen(viewModel: AppViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("外观", style = MaterialTheme.typography.titleLarge)
        listOf("system" to "跟随系统", "light" to "浅色", "dark" to "深色").forEach { (value, label) ->
            Row(Modifier.fillMaxWidth().clickable { viewModel.setTheme(value) }) {
                RadioButton(selected = settings.theme == value, onClick = { viewModel.setTheme(value) })
                Text(label, Modifier.padding(top = 14.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("动态取色", style = MaterialTheme.typography.titleMedium)
                Text(if (Build.VERSION.SDK_INT >= 31) "使用设备壁纸颜色" else "需要 Android 12 或更高版本")
            }
            Switch(checked = settings.dynamicColor, onCheckedChange = { viewModel.setDynamicColor(it) }, enabled = Build.VERSION.SDK_INT >= 31)
        }
        Text("设置由 DataStore 保存；清单数据由 Room 保存。", Modifier.padding(top = 16.dp))
    }
}
