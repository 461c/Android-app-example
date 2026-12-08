package com.example.androidexample

import com.example.androidexample.data.Task
import com.example.androidexample.data.TaskFilter
import com.example.androidexample.data.filterTasks
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskFilterTest {
    private val tasks = listOf(
        Task(id = 1, title = "Buy milk", note = "Today", done = false, createdAt = 1),
        Task(id = 2, title = "Read", note = "MILK nutrition", done = true, createdAt = 2),
    )

    @Test fun searchMatchesTitleAndNoteIgnoringCase() {
        assertEquals(listOf(1L, 2L), filterTasks(tasks, " milk ", TaskFilter.ALL).map { it.id })
    }

    @Test fun filterCombinesSearchAndCompletion() {
        assertEquals(listOf(2L), filterTasks(tasks, "milk", TaskFilter.DONE).map { it.id })
        assertEquals(emptyList<Task>(), filterTasks(tasks, "read", TaskFilter.ACTIVE))
    }
}
