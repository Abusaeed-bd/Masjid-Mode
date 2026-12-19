package com.abusaeedbd.masjidmode.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class PrayerTriggerTimeResolverTest {
    private val date = LocalDate.of(2026, 12, 19)
    private val zone = ZoneId.of("Asia/Dhaka")

    @Test
    fun positiveOffsetStartsBeforeSelectedWaqtTime() {
        val actual = PrayerTriggerTimeResolver.resolve(
            date, "05:30", null, "WAQT_START", 15, zone
        )
        val expected = date.atTime(LocalTime.of(5, 15)).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, actual)
    }

    @Test
    fun negativeOffsetStartsAfterSelectedJamaatTime() {
        val actual = PrayerTriggerTimeResolver.resolve(
            date, "05:30", "05:45", "JAMAAT_TIME", -10, zone
        )
        val expected = date.atTime(LocalTime.of(5, 55)).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, actual)
    }

    @Test
    fun missingJamaatTimeDoesNotFallBackToWaqt() {
        val actual = PrayerTriggerTimeResolver.resolve(
            date, "05:30", null, "JAMAAT_TIME", 0, zone
        )
        assertNull(actual)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOffsetsOutsideSupportedRange() {
        PrayerTriggerTimeResolver.resolve(
            date, "05:30", null, "WAQT_START", 121, zone
        )
    }
}
