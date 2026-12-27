package com.focusflow.app.model

import java.time.Instant
import java.time.ZoneId
import java.util.UUID

enum class Recurrence(val label: String, val days: Long) {
    ONCE("한 번", 0), DAILY("매일", 1), WEEKLY("매주", 7)
}

fun ScheduleBlock.repeatAt(rule: Recurrence, count: Int, zone: ZoneId = ZoneId.systemDefault()): List<ScheduleBlock> {
    if (rule == Recurrence.ONCE) return listOf(this)
    require(count in 2..52)
    val first = Instant.ofEpochMilli(startTimeMillis).atZone(zone)
    return List(count) { i ->
        if (i == 0) this else copy(id = UUID.randomUUID().toString(),
            startTimeMillis = first.plusDays(rule.days * i).toInstant().toEpochMilli(), isCompleted = false)
    }
}

fun ScheduleBlock.overlaps(other: ScheduleBlock) =
    startTimeMillis < other.startTimeMillis + other.durationMinutes * 60000L &&
        other.startTimeMillis < startTimeMillis + durationMinutes * 60000L
