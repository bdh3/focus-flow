package com.focusflow.app

import com.focusflow.app.service.*
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerBoundaryTest {
    @Test fun lastFocusEndsWithSession() {
        assertEquals(BlockPosition(2, 600), blockPosition(2400, 600, 1500, 300))
    }

    @Test fun lastRestCanBeShorterThanPreset() {
        assertEquals(BlockPosition(1, 120), blockPosition(1620, 120, 1500, 300))
    }

    @Test fun noRestUsesConsecutiveFocusBlocks() {
        assertEquals(BlockPosition(1, 900), blockPosition(1800, 900, 900, 0))
    }

    @Test fun resumeNearFinishHasNoMinimumDelay() {
        assertEquals(3000L, alarmDelay(3))
    }

    @Test fun boundarySequenceIncludesFinish() {
        var remaining = 3600
        val boundaries = mutableListOf<Int>()
        while (remaining > 0) {
            val step = blockPosition(3600, remaining, 1500, 300).secondsLeft
            check(step in 1..remaining)
            remaining -= step
            boundaries.add(3600 - remaining)
        }
        assertEquals(listOf(1500, 1800, 3300, 3600), boundaries)
    }
}
