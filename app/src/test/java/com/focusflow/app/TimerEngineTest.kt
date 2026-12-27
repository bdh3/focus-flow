package com.focusflow.app

import com.focusflow.app.service.*
import org.junit.Assert.*
import org.junit.Test

class TimerEngineTest {
    private val initial = ClockSample(10000, 500000, 7)
    private val config = TimerConfig(
        25, 5, 2400, "집중 🔔", true, true, false,
        "focus_default", "rest_default", "finish_triple", "ringtone", "rest_start", "finish_triple",
        "content://sound/1", null, null, "task-1", "schedule-2"
    )
    private val session = TimerEngine.start(config, initial)
    private fun after(ms: Long) = ClockSample(initial.elapsed + ms, initial.wall + ms, initial.boot)
    private fun reload(saved: Session, now: ClockSample) =
        TimerEngine.restore(requireNotNull(SessionCodec.decode(SessionCodec.encode(saved))), now)

    @Test fun previewAndAlarmUseSameBoundaries() {
        assertEquals(listOf(1500, 300, 600), config.plan.blocks().map { it.secondsLeft }.toList())
        for (second in 0 until 2400) {
            val now = after(second * 1000L + 499)
            val state = TimerEngine.state(session, now.elapsed)
            val end = when {
                second < 1500 -> 1500
                second < 1800 -> 1800
                else -> 2400
            }
            assertEquals(initial.elapsed + end * 1000L, state.nextAlarm)
            assertEquals(end - second, state.block.secondsLeft)
        }
    }

    @Test fun runningRecoveryUsesMonotonicClockAndPreservesIdsAndSettings() {
        val now = after(1510000).copy(wall = 0)
        val restored = reload(session, now)
        assertEquals(session, restored)
        val state = TimerEngine.state(restored, now.elapsed)
        assertEquals(Phase.RUNNING, state.phase)
        assertEquals(BlockPosition(1, 290), state.block)
        assertEquals(890, state.remaining)
    }

    @Test fun pausedRecoveryRetainsFractionalSecondsAcrossBoot() {
        val paused = TimerEngine.pause(session, after(1499750))
        val now = ClockSample(5, 60000000, 8)
        val restored = reload(paused, now)
        assertEquals(Phase.PAUSED, TimerEngine.state(restored, now.elapsed).phase)
        val resumed = TimerEngine.resume(restored, now)
        assertEquals(255L, TimerEngine.state(resumed, 5).nextAlarm)
        assertEquals(1, TimerEngine.state(resumed, 255).block.index)
    }

    @Test fun rebootUsesSavedWallDeadline() {
        val now = after(1800000).copy(boot = 8, elapsed = 400)
        val restored = reload(session, now)
        assertEquals(600400L, restored.deadline)
        assertEquals(600, TimerEngine.state(restored, now.elapsed).remaining)
    }

    @Test fun overdueRecoveryFinishesInsteadOfRestarting() {
        val now = after(2500000).copy(boot = 8, elapsed = 2)
        val restored = reload(session, now)
        assertEquals(Phase.FINISHED, TimerEngine.state(restored, 2).phase)
    }

    @Test fun skipMovesToNextBlockThenFinishes() {
        var active = session
        for (remaining in listOf(900, 600, 0)) {
            active = TimerEngine.skip(active, initial)
            assertEquals(remaining, TimerEngine.state(active, initial.elapsed).remaining)
        }
        assertEquals(Phase.FINISHED, TimerEngine.state(active, initial.elapsed).phase)
    }

    @Test fun badCheckpointIsIgnored() {
        assertNull(SessionCodec.decode("{"))
        assertNull(SessionCodec.decode("{}"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroFocusCannotCreateInfinitePreview() {
        SessionPlan(1800, 0, 0)
    }
}
