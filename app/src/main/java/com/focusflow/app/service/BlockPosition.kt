package com.focusflow.app.service

internal data class BlockPosition(val index: Int, val secondsLeft: Int)

internal fun blockPosition(total: Int, remaining: Int, focus: Int, rest: Int): BlockPosition {
    val elapsed = (total - remaining).coerceAtLeast(0)
    val cycle = focus + rest
    val offset = elapsed % cycle
    val resting = offset >= focus
    val index = elapsed / cycle * (if (rest > 0) 2 else 1) + if (resting) 1 else 0
    val left = (if (resting) cycle else focus) - offset
    return BlockPosition(index, minOf(left, remaining.coerceAtLeast(0)))
}

internal fun alarmDelay(seconds: Int) = seconds * 1000L
