package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MosquePrayerWindowTest {
    private val date = LocalDate.of(2026, 12, 28)
    private val rows = listOf(
        PrayerScheduleEntity(prayerName = "DHUHR", waqtTime = "12:01", jamaatTime = "13:30"),
        PrayerScheduleEntity(prayerName = "MAGHRIB", waqtTime = "17:20")
    )

    private fun at(hour: Int, minute: Int) = MosquePrayerWindow.quietMinutes(date, date.atTime(hour, minute), rows)

    @Test
    fun quietNearJamaat() {
        assertEquals(55, at(13, 20))
    }

    @Test
    fun notQuietBetweenPrayers() {
        assertNull(at(10, 0))
        assertNull(at(12, 10))
        assertNull(at(15, 0))
    }

    @Test
    fun usesWaqtWhenThereIsNoJamaatTime() {
        assertEquals(80, at(17, 30))
    }

    @Test
    fun soundStaysOnceThePrayerIsOver() {
        assertNull(MosquePrayerWindow.quietMinutes(date, date.atTime(14, 0), rows, setOf("DHUHR")))
        // The next prayer still counts, and finished prayers do not look like missing times.
        assertEquals(80, MosquePrayerWindow.quietMinutes(date, date.atTime(17, 30), rows, setOf("DHUHR")))
        assertNull(MosquePrayerWindow.quietMinutes(date, date.atTime(17, 30), rows, setOf("DHUHR", "MAGHRIB")))
    }

    @Test
    fun endsWithThePrayersOwnQuietTime() {
        val own = listOf(
            PrayerScheduleEntity(prayerName = "DHUHR", waqtTime = "12:01", jamaatTime = "13:30", triggerBasis = "JAMAAT_TIME", offsetMinutes = 5, silentDurationMinutes = 30, isEnabled = true)
        )
        fun minutes(hour: Int, minute: Int, on: Boolean) = MosquePrayerWindow.quietMinutes(date, date.atTime(hour, minute), own, automationOn = on)
        assertEquals(40, minutes(13, 15, true))
        assertNull(minutes(13, 56, true))
        assertEquals(60, minutes(13, 15, false))
    }

    @Test
    fun fixedSessionWhenNoTimesAreKnown() {
        assertEquals(60, MosquePrayerWindow.quietMinutes(date, date.atTime(10, 0), emptyList()))
    }
}
