package com.abusaeedbd.masjidmode.ui

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerWaitTest {
    private val prayers = listOf("FAJR" to "06:10", "DHUHR" to "13:30", "ISHA" to "19:45")
        .map { (key, time) -> PrayerScheduleUi(key, waqt = LocalTime.parse(time)) }

    private fun wait(next: String, now: String) = nextPrayerWait(prayers, LocalTime.parse(next), LocalTime.parse(now))

    @Test
    fun countsWithinTheDay() {
        assertEquals(100, wait("13:30", "11:50").minutesLeft)
        assertEquals(340f / 440f, wait("13:30", "11:50").passed, 0.001f)
    }

    @Test
    fun countsAcrossMidnight() {
        assertEquals(9 * 60 + 10, wait("06:10", "21:00").minutesLeft)
        assertEquals(75f / 625f, wait("06:10", "21:00").passed, 0.001f)
        assertEquals(10, wait("06:10", "06:00").minutesLeft)
    }
}
