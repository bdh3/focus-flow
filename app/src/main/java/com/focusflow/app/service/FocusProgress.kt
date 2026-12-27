package com.focusflow.app.service

import com.focusflow.app.data.local.*
import java.time.Instant
import java.time.ZoneId

internal data class FocusProgress(
    val startedAt: Long,
    val cursor: Long,
    val slices: List<FocusSlice> = emptyList()
)

internal data class SessionResult(val session: FocusSession, val slices: List<FocusSlice>)

private fun day(wall: Long, zone: ZoneId) = Instant.ofEpochMilli(wall).atZone(zone).toLocalDate()

// Cursor counts planned milliseconds already visited. Skips move it without logging time.
internal fun Session.capture(now: ClockSample, zone: ZoneId = ZoneId.systemDefault()): Session {
    val total = alarmDelay(config.plan.total)
    val prior = progress ?: FocusProgress(wallDeadline - total, 0)
    val until = (total - (pausedMillis ?: (deadline - now.elapsed))).coerceIn(prior.cursor, total)
    val pause = pausedAt
    if (pausedMillis != null && pause != null) {
        val elapsed = if (pause.boot == now.boot) now.elapsed - pause.elapsed else now.wall - pause.wall
        val slices = prior.slices.toMutableList()
        var cursor = pause.wall
        val limit = cursor + elapsed.coerceAtLeast(0)
        while (cursor < limit) {
            val date = day(cursor, zone)
            val end = minOf(limit, date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
            slices.add(FocusSlice(id, slices.size, index, date.toString(), cursor, end - cursor, false, PAUSE))
            cursor = end
        }
        return copy(progress = prior.copy(slices = slices), pausedAt = now)
    }
    if (until == prior.cursor) return copy(progress = prior)
    val slices = prior.slices.toMutableList()
    var position = prior.cursor
    while (position < until) {
        val remaining = ((total - position + 999) / 1000).toInt()
        val block = config.plan.position(remaining)
        val boundary = total - alarmDelay(remaining - block.secondsLeft)
        val start = wallDeadline - total + position
        val date = day(start, zone)
        val midnight = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(until, boundary, position + midnight - start)
        val kind = if (config.plan.resting(block.index)) REST else FOCUS
        slices.add(FocusSlice(id, slices.size, block.index, date.toString(),
            start, end - position, end == boundary && kind == FOCUS, kind))
        position = end
    }
    return copy(progress = prior.copy(cursor = until, slices = slices))
}

internal fun Session.skipRecorded(now: ClockSample): Session {
    val captured = capture(now)
    val skipped = TimerEngine.skip(captured, now)
    val cursor = alarmDelay(config.plan.total) - (skipped.deadline - now.elapsed).coerceAtLeast(0)
    return skipped.copy(progress = requireNotNull(captured.progress).copy(cursor = cursor))
}

internal fun Session.result(now: ClockSample, completed: Boolean, zone: ZoneId = ZoneId.systemDefault()): SessionResult {
    val log = requireNotNull(capture(now, zone).progress)
    val end = if (completed) wallDeadline else now.wall
    return SessionResult(
        FocusSession(id, config.scheduleId ?: config.taskId, config.title, log.startedAt,
            end, config.totalSecondsAtStart, day(end, zone).toString(), completed),
        log.slices
    )
}
