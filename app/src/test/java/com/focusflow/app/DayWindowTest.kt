package com.focusflow.app

import com.focusflow.app.ui.viewmodel.dayWindow
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class DayWindowTest {
    @Test fun seoulMidnightSeparatesAdjacentDays() {
        val midnight = Instant.parse("2026-12-31T15:00:00Z").toEpochMilli()
        val zone = ZoneId.of("Asia/Seoul")
        assertEquals(midnight, dayWindow(midnight - 1, zone).next)
        assertEquals(midnight, dayWindow(midnight, zone).start)
    }

    @Test fun localDayLengthTracksDaylightSaving() {
        val zone = ZoneId.of("America/New_York")
        for ((date, hours) in listOf("2025-03-09" to 23L, "2025-11-02" to 25L)) {
            val day = dayWindow(Instant.parse("${date}T12:00:00Z").toEpochMilli(), zone)
            assertEquals(hours * 3600000, day.next - day.start)
        }
    }
}
