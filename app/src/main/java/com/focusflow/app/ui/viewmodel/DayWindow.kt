package com.focusflow.app.ui.viewmodel

import java.time.Instant
import java.time.ZoneId

internal data class DayWindow(val start: Long, val next: Long)

internal fun dayWindow(now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): DayWindow {
    val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return DayWindow(
        date.atStartOfDay(zone).toInstant().toEpochMilli(),
        date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    )
}
