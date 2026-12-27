package com.focusflow.app.model

import java.util.UUID

data class ScheduleBlock(
    val id: String = UUID.randomUUID().toString(),
    val taskTitle: String,
    val startTimeMillis: Long,
    val durationMinutes: Int,
    val isCompleted: Boolean = false,
    val color: Int = 0,
    val intervalMinutes: Int = 15,
    val restMinutes: Int = 0
)
