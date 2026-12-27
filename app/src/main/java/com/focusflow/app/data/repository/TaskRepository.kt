package com.focusflow.app.data.repository

import com.focusflow.app.data.local.TaskDao

class TaskRepository(private val dao: TaskDao) {
    fun getTasksForRange(start: Long, end: Long) = dao.getTasksForRange(start, end)
    suspend fun toggle(id: String) = dao.toggle(id)
    suspend fun delete(id: String) = dao.delete(id)
}
