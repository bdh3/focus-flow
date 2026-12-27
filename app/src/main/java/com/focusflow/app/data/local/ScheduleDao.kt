package com.focusflow.app.data.local

import androidx.room.*
import com.focusflow.app.model.ScheduleBlock
import kotlinx.coroutines.flow.Flow

internal const val PLAN_SQL = """
    SELECT p.*, t.title AS taskTitle, t.isCompleted
    FROM plans p JOIN tasks t ON t.id = p.id
"""

@Dao
interface ScheduleDao {
    @Query("SELECT EXISTS(SELECT 1 FROM plans WHERE startTimeMillis < :end AND startTimeMillis + durationMinutes * 60000 > :start)")
    suspend fun occupied(start: Long, end: Long): Boolean

    @Transaction
    suspend fun insertSeries(items: List<ScheduleBlock>): Boolean {
        for (item in items) {
            if (occupied(item.startTimeMillis, item.startTimeMillis + item.durationMinutes * 60000L)) return false
        }
        items.forEach { insertSchedule(it) }
        return true
    }

    @Insert
    suspend fun insertTask(task: TaskRecord)

    @Insert
    suspend fun insertPlan(plan: PlanRecord)

    @Transaction
    suspend fun insertSchedule(item: ScheduleBlock) {
        require(item.durationMinutes > 0 && item.intervalMinutes > 0 && item.restMinutes >= 0)
        insertTask(TaskRecord(item.id, item.taskTitle, isCompleted = item.isCompleted))
        insertPlan(PlanRecord(item.id, item.startTimeMillis, item.durationMinutes,
            item.intervalMinutes, item.restMinutes, item.color))
    }

    @Query("UPDATE plans SET durationMinutes = :minutes WHERE id = :id")
    suspend fun resize(id: String, minutes: Int): Int

    @Query("UPDATE tasks SET title = :title WHERE id = :id")
    suspend fun rename(id: String, title: String)

    @Transaction
    suspend fun editSchedule(id: String, title: String, minutes: Int) {
        require(minutes > 0)
        if (resize(id, minutes) > 0) rename(id, title)
    }

    @Query(PLAN_SQL + """
        WHERE p.startTimeMillis < :endOfDay
          AND p.startTimeMillis + p.durationMinutes * 60000 > :startOfDay
        ORDER BY p.startTimeMillis, p.id
    """)
    fun getSchedulesForDay(startOfDay: Long, endOfDay: Long): Flow<List<ScheduleBlock>>

    @Query(PLAN_SQL + " ORDER BY p.startTimeMillis DESC, p.id")
    fun getAllSchedules(): Flow<List<ScheduleBlock>>
}
