package com.focusflow.app

import com.focusflow.app.data.local.Converters
import com.focusflow.app.util.SoundPattern
import com.focusflow.app.util.VibrationPattern
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BaselineTest {
    @Test fun legacyDoubleVibrationIsStillReadable() {
        assertSame(VibrationPattern.ShortDouble, VibrationPattern.fromId("double"))
        assertArrayEquals(longArrayOf(0, 150, 100, 150), VibrationPattern.fromId("double").pattern)
    }

    @Test fun unknownOrMissingSettingsUseDefaults() {
        for (id in listOf(null, "", "removed")) {
            assertSame(SoundPattern.Default, SoundPattern.fromId(id))
            assertSame(VibrationPattern.Default, VibrationPattern.fromId(id))
        }
    }

    @Test fun savedAlarmIdsResolveToTheExpectedPatterns() {
        assertSame(SoundPattern.Ringtone, SoundPattern.fromId("ringtone"))
        assertSame(SoundPattern.Finish, SoundPattern.fromId("finish_triple"))
        assertSame(VibrationPattern.FocusDefault, VibrationPattern.fromId("focus_default"))
        assertSame(VibrationPattern.RestDefault, VibrationPattern.fromId("rest_default"))
        assertArrayEquals(longArrayOf(0, 600, 200, 600, 200, 600),
            VibrationPattern.fromId("finish_triple").pattern)
    }

    @Test fun selectablePatternsRoundTripWithoutIdCollisions() {
        SoundPattern.getAllPatterns().forEach { assertSame(it, SoundPattern.fromId(it.id)) }
        VibrationPattern.getAllPatterns().forEach { assertSame(it, VibrationPattern.fromId(it.id)) }
    }

    @Test fun databaseDatesKeepIsoFormatAndNulls() {
        val converters = Converters()
        val leapDay = LocalDate.of(2024, 2, 29)
        assertEquals("2024-02-29", converters.dateToTimestamp(leapDay))
        assertEquals(leapDay, converters.fromLocalDate("2024-02-29"))
        assertNull(converters.dateToTimestamp(null))
        assertNull(converters.fromLocalDate(null))
    }
}
