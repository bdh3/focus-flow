package com.focusflow.app.data.local

import androidx.room.*

@Entity(tableName = "tasks")
data class TaskRecord(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val scheduledDateMillis: Long = 0
)

@Entity(tableName = "plans", indices = [Index("startTimeMillis")],
    foreignKeys = [ForeignKey(entity = TaskRecord::class, parentColumns = ["id"],
        childColumns = ["id"], onDelete = ForeignKey.CASCADE)])
data class PlanRecord(
    @PrimaryKey val id: String,
    val startTimeMillis: Long,
    val durationMinutes: Int,
    val intervalMinutes: Int,
    val restMinutes: Int,
    val color: Int
)

// The captured title and source ID remain meaningful after a task is deleted.
@Entity(tableName = "focus_sessions", indices = [Index("finishedDay")])
data class FocusSession(
    @PrimaryKey val id: String,
    val taskId: String?,
    val title: String,
    val startedAt: Long,
    val endedAt: Long,
    val plannedSeconds: Int,
    val finishedDay: String,
    val completed: Boolean
)

@Entity(tableName = "focus_slices", primaryKeys = ["sessionId", "sequence"],
    indices = [Index("day")],
    foreignKeys = [ForeignKey(entity = FocusSession::class, parentColumns = ["id"],
        childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)])
data class FocusSlice(
    val sessionId: String,
    val sequence: Int,
    val blockIndex: Int,
    val day: String,
    val startMillis: Long,
    val durationMillis: Long,
    val completedBlock: Boolean,
    @ColumnInfo(defaultValue = "0") val kind: Int = FOCUS
)

internal const val FOCUS = 0
internal const val REST = 1
internal const val PAUSE = 2
