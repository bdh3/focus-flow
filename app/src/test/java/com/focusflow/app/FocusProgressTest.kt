package com.focusflow.app

import com.focusflow.app.service.*
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class FocusProgressTest {
    private val utc = ZoneId.of("UTC")
    private val start = Instant.parse("2026-01-01T23:50:00Z").toEpochMilli()
    private val config = TimerConfig(25, 5, 2400, "Study", true, true, false,
        "a", "b", "c", "a", "b", "c", null, null, null, "task", "task")
    private fun at(seconds: Long) = ClockSample(seconds * 1000, start + seconds * 1000, 1)
    private val initial = TimerEngine.start(config, at(0)).capture(at(0), utc)

    @Test fun fortyFiveFocusFiveRestTenPaused() {
        val session = TimerEngine.start(config.copy(totalSecondsAtStart = 3000), at(0))
        val paused = TimerEngine.pause(session.capture(at(2700), utc), at(2700))
        val resumed = TimerEngine.resume(paused.capture(at(3300), utc), at(3300))
        val slices = resumed.result(at(3600), true, utc).slices
        fun duration(kind: Int) = slices.filter { it.kind == kind }.sumOf { it.durationMillis }
        val summary = com.focusflow.app.model.DaySummary("test", duration(0), duration(1), duration(2), 1, 2)
        assertEquals(45L, summary.focusMillis / 60000)
        assertEquals(5L, summary.restMillis / 60000)
        assertEquals(10L, summary.pauseMillis / 60000)
        assertEquals(60L, summary.totalMillis / 60000)
        assertEquals(90, summary.focusPercent)
    }

    @Test fun splitMidnightRestAndShortFinalBlock() {
        val result = initial.result(at(3000), true, utc)
        assertEquals(listOf(600000L, 900000L, 300000L, 600000L), result.slices.map { it.durationMillis })
        assertEquals(listOf("2026-01-01", "2026-01-02", "2026-01-02", "2026-01-02"), result.slices.map { it.day })
        assertEquals(2, result.slices.count { it.completedBlock })
        assertEquals(at(2400).wall, result.session.endedAt)
    }

    @Test fun pauseAndRecoveryDoNotInflateOrDuplicateMinutes() {
        val paused = TimerEngine.pause(initial.capture(at(120), utc), at(120))
        val stored = requireNotNull(SessionCodec.decode(SessionCodec.encode(paused)))
        val resumed = TimerEngine.resume(stored.capture(at(720), utc), at(720))
        val result = resumed.result(at(780), false, utc)
        assertEquals(180000L, result.slices.filter { it.kind == 0 }.sumOf { it.durationMillis })
        assertEquals(600000L, result.slices.filter { it.kind == 2 }.sumOf { it.durationMillis })
        assertEquals(780000L, result.slices.sumOf { it.durationMillis })
        assertFalse(result.session.completed)
        assertEquals(at(0).wall, result.session.startedAt)
        assertEquals(at(720).wall, result.slices.last().startMillis)
    }

    @Test fun skippingDoesNotCreditUnworkedMinutes() {
        val rest = initial.skipRecorded(at(60))
        val last = rest.skipRecorded(at(90))
        val result = last.result(at(690), true, utc)
        assertEquals(30000L, result.slices.single { it.kind == 1 }.durationMillis)
        assertEquals(660000L, result.slices.filter { it.kind == 0 }.sumOf { it.durationMillis })
        assertEquals(1, result.slices.count { it.completedBlock })
    }

    @Test fun stopDuringPauseSplitsAtMidnight() {
        val paused = TimerEngine.pause(initial.capture(at(540), utc), at(540))
        val restored = requireNotNull(SessionCodec.decode(SessionCodec.encode(paused)))
        val slices = restored.result(at(720), false, utc).slices
        assertEquals(listOf(60000L, 120000L), slices.filter { it.kind == 2 }.map { it.durationMillis })
    }

    @Test fun partialSecondIsKeptAcrossRepeatedCheckpoints() {
        val t = ClockSample(1234, start + 1234, 1)
        val checkpoint = initial.capture(t, utc).capture(t, utc)
        assertEquals(1234L, checkpoint.result(t, false, utc).slices.sumOf { it.durationMillis })
    }
}
