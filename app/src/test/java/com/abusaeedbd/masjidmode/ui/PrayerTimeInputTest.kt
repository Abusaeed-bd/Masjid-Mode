package com.abusaeedbd.masjidmode.ui

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerTimeInputTest {
    private fun corrected(key: String, hour: Int, minute: Int) =
        correctHalfOfDay(key, LocalTime.of(hour, minute)).toString()

    @Test
    fun wrongHalfOfDayIsCorrected() {
        assertEquals("06:10", corrected("FAJR", 18, 10))
        assertEquals("13:30", corrected("DHUHR", 1, 30))
        assertEquals("16:15", corrected("ASR", 4, 15))
        assertEquals("19:45", corrected("ISHA", 7, 45))
    }

    @Test
    fun correctTimesAreKept() {
        assertEquals("05:45", corrected("FAJR", 5, 45))
        assertEquals("13:30", corrected("JUMUAH", 13, 30))
        assertEquals("20:00", corrected("ISHA", 20, 0))
    }

    @Test
    fun displayedTimeCanBeReadBack() {
        assertEquals(LocalTime.of(13, 30), parseDisplayTime(displayTime("13:30")))
        assertEquals(null, parseDisplayTime(""))
    }
}
