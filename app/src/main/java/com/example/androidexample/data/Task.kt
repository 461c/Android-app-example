package com.example.androidexample.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class TaskFilter { ALL, ACTIVE, DONE }

fun filterTasks(tasks: List<Task>, query: String, filter: TaskFilter): List<Task> {
    val search = query.trim()
    return tasks.filter { task ->
        (search.isEmpty() || task.title.contains(search, ignoreCase = true) ||
            task.note.contains(search, ignoreCase = true)) &&
            when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> !task.done
                TaskFilter.DONE -> task.done
            }
    }
}
