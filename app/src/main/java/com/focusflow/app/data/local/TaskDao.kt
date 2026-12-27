package com.focusflow.app.data.local

import androidx.room.Dao
import androidx.room.Query
import com.focusflow.app.model.Task
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(TODAY_SQL)
    fun getTasksForRange(start: Long, end: Long): Flow<List<Task>>

    @Query("UPDATE tasks SET isCompleted = NOT isCompleted WHERE id = :id")
    suspend fun toggle(id: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)
}

internal const val TODAY_SQL = """
    SELECT t.*, COALESCE(p.startTimeMillis, 0) AS startTimeMillis,
        COALESCE(p.durationMinutes, 0) AS durationMinutes, p.intervalMinutes, p.restMinutes
    FROM tasks t LEFT JOIN plans p ON t.id = p.id
    WHERE (p.startTimeMillis >= :start AND p.startTimeMillis < :end)
       OR (p.id IS NULL AND (t.scheduledDateMillis = 0 OR
           (t.scheduledDateMillis >= :start AND t.scheduledDateMillis < :end)))
    ORDER BY p.id IS NULL, p.startTimeMillis, t.createdAt DESC, t.id
"""
