package com.abusaeedbd.masjidmode.domain

import com.abusaeedbd.masjidmode.service.prayer.PrayerTimeParser
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerTimeParserTest {
    @Test
    fun parsesTwentyFourHourTime() {
        assertEquals(LocalTime.of(5, 20), PrayerTimeParser.parseLocalTime("05:20"))
    }

    @Test
    fun parsesTwelveHourTime() {
        assertEquals(LocalTime.of(17, 45), PrayerTimeParser.parseLocalTime("05:45 PM"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAmbiguousOrInvalidInput() {
        PrayerTimeParser.parseLocalTime("tomorrow morning")
    }
}
