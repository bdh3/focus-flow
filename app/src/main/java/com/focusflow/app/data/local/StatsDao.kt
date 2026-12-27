package com.focusflow.app.data.local

import androidx.room.*
import com.focusflow.app.model.DaySummary
import kotlinx.coroutines.flow.Flow

internal const val STATS_SQL = """
    SELECT date, SUM(ms) AS focusMillis, SUM(rest) AS restMillis, SUM(paused) AS pauseMillis,
        SUM(tasks) AS completedTasksCount, SUM(blocks) AS completedBlocksCount
    FROM (
        SELECT date, totalFocusMinutes * 60000 AS ms, 0 AS rest, 0 AS paused, completedTasksCount AS tasks,
            completedBlocksCount AS blocks FROM daily_stats
        UNION ALL
        SELECT day,
            SUM(CASE WHEN kind = 0 THEN durationMillis ELSE 0 END),
            SUM(CASE WHEN kind = 1 THEN durationMillis ELSE 0 END),
            SUM(CASE WHEN kind = 2 THEN durationMillis ELSE 0 END),
            0, SUM(CASE WHEN kind = 0 THEN completedBlock ELSE 0 END)
        FROM focus_slices GROUP BY day
        UNION ALL
        SELECT finishedDay, 0, 0, 0, COUNT(DISTINCT taskId), 0 FROM focus_sessions
            WHERE completed = 1 AND taskId IS NOT NULL GROUP BY finishedDay
    ) GROUP BY date ORDER BY date DESC
"""

@Dao
interface StatsDao {
    @Query("SELECT * FROM (" + STATS_SQL + ") WHERE date >= :start AND date < :end ORDER BY date DESC")
    fun summaries(start: String, end: String): Flow<List<DaySummary>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSession(session: FocusSession): Long

    @Insert
    suspend fun insertSlices(slices: List<FocusSlice>)

    @Query("UPDATE tasks SET isCompleted = 1 WHERE id = :id")
    suspend fun complete(id: String)

    @Transaction
    suspend fun record(session: FocusSession, slices: List<FocusSlice>) {
        if (insertSession(session) == -1L) return
        insertSlices(slices)
        if (session.completed) session.taskId?.let { complete(it) }
    }
}
