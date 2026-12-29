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
    fun clockUsesBanglaDigitsAndPartOfDay() {
        assertEquals("ভোর ৬:১০", clock(LocalTime.of(6, 10), true))
        assertEquals("দুপুর ১:৩০", clock(LocalTime.of(13, 30), true))
        assertEquals("রাত ৮:০০", clock(LocalTime.of(20, 0), true))
        assertEquals("1:30 PM", clock(LocalTime.of(13, 30), false))
    }

    @Test
    fun quietStartFollowsTheChosenBasis() {
        val dhuhr = PrayerScheduleUi("DHUHR", waqt = LocalTime.of(12, 9), usesJamaat = true, offsetMinutes = 5)
        assertEquals(null, dhuhr.quietFrom)
        assertEquals(LocalTime.of(13, 25), dhuhr.copy(jamaat = LocalTime.of(13, 30)).quietFrom)
        assertEquals(LocalTime.of(12, 4), dhuhr.copy(usesJamaat = false).quietFrom)
        assertEquals(null, dhuhr.copy(usesJamaat = false, isEnabled = false).quietFrom)
    }

    @Test
    fun afterIshaTheNextPrayerIsFajr() {
        val day = listOf(
            PrayerScheduleUi("FAJR", waqt = LocalTime.of(5, 28)),
            PrayerScheduleUi("ISHA", waqt = LocalTime.of(18, 48), jamaat = LocalTime.of(20, 0), usesJamaat = true)
        )
        assertEquals("ISHA", nextPrayer(day, LocalTime.of(19, 0))?.key)
        assertEquals("FAJR", nextPrayer(day, LocalTime.of(20, 1))?.key)
    }
}
