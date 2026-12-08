package com.example.androidexample.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC, id DESC")
    fun observe(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: Long): Task?

    @Upsert suspend fun save(task: Task)
    @Insert suspend fun insertAll(tasks: List<Task>)
    @Query("UPDATE tasks SET done = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean)
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [Task::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "example.db"
            ).build().also { instance = it }
        }
    }
}

private val Context.settingsStore by preferencesDataStore(name = "settings")
data class Settings(val theme: String = "system", val dynamicColor: Boolean = true)

class AppRepository(private val context: Context) {
    private val dao = AppDatabase.get(context).tasks()
    private val themeKey = stringPreferencesKey("theme")
    private val dynamicKey = booleanPreferencesKey("dynamic_color")
    val tasks = dao.observe()
    val settings = context.settingsStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { Settings(it[themeKey] ?: "system", it[dynamicKey] ?: true) }

    suspend fun get(id: Long) = dao.get(id)
    suspend fun save(task: Task) = dao.save(task)
    suspend fun setDone(id: Long, done: Boolean) = dao.setDone(id, done)
    suspend fun delete(id: Long) = dao.delete(id)
    suspend fun setTheme(value: String) { context.settingsStore.edit { it[themeKey] = value } }
    suspend fun setDynamicColor(value: Boolean) { context.settingsStore.edit { it[dynamicKey] = value } }

    suspend fun export(uri: Uri, tasks: List<Task>) = withContext(Dispatchers.IO) {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(JSONObject().put("title", task.title).put("note", task.note)
                .put("done", task.done).put("createdAt", task.createdAt))
        }
        val json = JSONObject().put("version", 1).put("tasks", array).toString(2)
        requireNotNull(context.contentResolver.openOutputStream(uri)) { "无法打开文件" }
            .bufferedWriter().use { it.write(json) }
    }

    suspend fun importTasks(uri: Uri): Int = withContext(Dispatchers.IO) {
        val text = requireNotNull(context.contentResolver.openInputStream(uri)) { "无法打开文件" }
            .bufferedReader().use { reader ->
                val content = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    require(content.length + count <= 2_000_000) { "文件超过 2 MB 限制" }
                    content.append(buffer, 0, count)
                }
                content.toString()
            }
        val root = JSONObject(text)
        require(root.optInt("version") == 1) { "不支持的文件版本" }
        val array = root.getJSONArray("tasks")
        require(array.length() <= 5000) { "一次最多导入 5000 条" }
        val imported = (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            val title = item.getString("title").trim()
            val note = item.optString("note", "")
            require(title.isNotEmpty() && title.length <= 120 && note.length <= 4000) { "第 ${i + 1} 条内容无效" }
            Task(title = title, note = note, done = item.optBoolean("done", false),
                createdAt = item.optLong("createdAt", System.currentTimeMillis()))
        }
        dao.insertAll(imported)
        imported.size
    }
}

