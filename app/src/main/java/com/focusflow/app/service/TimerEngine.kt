package com.focusflow.app.service

import java.util.UUID

internal data class TimerConfig(
    val intervalMinutes: Int, 
    val restMinutes: Int, 
    val totalSecondsAtStart: Int, 
    val title: String,
    val vibrate: Boolean, 
    val sound: Boolean, 
    val useFullScreen: Boolean,
    val focusPatternId: String, 
    val restPatternId: String, 
    val finishPatternId: String,
    val focusSound: String, 
    val restSound: String, 
    val finishSound: String, 
    val focusRingtoneUri: String?, 
    val restRingtoneUri: String?, 
    val finishRingtoneUri: String?,
    val taskId: String?,
    val scheduleId: String?
)

internal data class SessionPlan(val total: Int, val focus: Int, val rest: Int) {
    init {
        require(total > 0 && focus > 0 && rest >= 0 && focus <= Int.MAX_VALUE - rest)
    }

    fun position(left: Int) = blockPosition(total, left, focus, rest)
    fun resting(index: Int) = rest > 0 && index % 2 == 1

    fun blocks() = sequence {
        var left = total
        while (left > 0) {
            val block = position(left)
            yield(block)
            left -= block.secondsLeft
        }
    }
}

internal val TimerConfig.plan get() = SessionPlan(totalSecondsAtStart, intervalMinutes * 60, restMinutes * 60)

internal enum class Phase { RUNNING, PAUSED, FINISHED }

// A checkpoint is written only on commands and block changes, never once per second.
internal data class Session(
    val config: TimerConfig,
    val boot: Int,
    val deadline: Long,
    val wallDeadline: Long,
    val index: Int = 0,
    val pausedMillis: Long? = null,
    val id: String = UUID.randomUUID().toString(),
    val progress: FocusProgress? = null,
    val pausedAt: ClockSample? = null
)

internal data class ClockSample(val elapsed: Long, val wall: Long, val boot: Int)

internal data class TimerState(
    val session: Session,
    val phase: Phase,
    val remaining: Int,
    val block: BlockPosition
) {
    val nextAlarm get() = session.deadline - alarmDelay(remaining - block.secondsLeft)
}

internal object TimerEngine {
    fun start(config: TimerConfig, now: ClockSample): Session {
        val duration = alarmDelay(config.plan.total)
        return Session(config, now.boot, now.elapsed + duration, now.wall + duration)
    }

    fun restore(saved: Session, now: ClockSample): Session {
        if (saved.boot == now.boot || saved.pausedMillis != null) return saved
        val left = (saved.wallDeadline - now.wall).coerceIn(0, alarmDelay(saved.config.plan.total))
        return saved.copy(boot = now.boot, deadline = now.elapsed + left, wallDeadline = minOf(saved.wallDeadline, now.wall + left))
    }

    fun state(session: Session, elapsed: Long): TimerState {
        val millis = session.pausedMillis ?: (session.deadline - elapsed).coerceAtLeast(0)
        val left = ((millis + 999) / 1000).toInt()
        val phase = when {
            left == 0 -> Phase.FINISHED
            session.pausedMillis != null -> Phase.PAUSED
            else -> Phase.RUNNING
        }
        val block = session.config.plan.position(left)
        return TimerState(session.copy(index = block.index), phase, left, block)
    }

    fun pause(session: Session, now: ClockSample) =
        session.copy(pausedAt = session.pausedAt ?: now, pausedMillis = session.pausedMillis ?: (session.deadline - now.elapsed).coerceAtLeast(0))

    fun resume(session: Session, now: ClockSample): Session {
        val left = session.pausedMillis ?: return session
        return session.copy(deadline = now.elapsed + left, wallDeadline = now.wall + left,
            boot = now.boot, pausedMillis = null, pausedAt = null)
    }

    fun skip(session: Session, now: ClockSample): Session {
        val current = state(session, now.elapsed)
        if (current.phase != Phase.RUNNING) return session
        val left = alarmDelay(current.remaining - current.block.secondsLeft)
        return session.copy(deadline = now.elapsed + left, wallDeadline = now.wall + left)
    }
}
