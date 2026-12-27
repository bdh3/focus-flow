package com.focusflow.app.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_stats")
data class DailyStats(
    @PrimaryKey
    val date: String, // Format: YYYY-MM-DD
    val totalFocusMinutes: Int = 0,
    val completedTasksCount: Int = 0,
    val completedBlocksCount: Int = 0
)

data class DaySummary(
    val date: String,
    val focusMillis: Long,
    val restMillis: Long,
    val pauseMillis: Long,
    val completedTasksCount: Int,
    val completedBlocksCount: Int
) {
    val focusPercent: Int? get() {
        val active = focusMillis + restMillis
        return if (active == 0L) null else (focusMillis * 100.0 / active).toInt()
    }

    val totalMillis get() = focusMillis + restMillis + pauseMillis
}
