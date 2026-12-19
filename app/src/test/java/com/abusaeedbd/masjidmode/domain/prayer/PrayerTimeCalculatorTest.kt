package com.abusaeedbd.masjidmode.domain.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerTimeCalculatorTest {
    private val calculator = PrayerTimeCalculator()

    @Test
    fun calculatesOrderedPrayerTimesForDhaka() {
        val date = LocalDate.of(2026, 12, 19)
        val result = calculator.calculate(
            latitude = 23.8103,
            longitude = 90.4125,
            date = date,
            timezoneId = "Asia/Dhaka",
            method = PrayerCalculationMethod.KARACHI,
            asrMethod = AsrMethod.HANAFI
        )
        assertEquals(date, result.date)
        assertEquals("Asia/Dhaka", result.timezoneId)
        assertTrue(result.fajr.isBefore(result.sunrise))
        assertTrue(result.sunrise.isBefore(result.dhuhr))
        assertTrue(result.dhuhr.isBefore(result.asr))
        assertTrue(result.asr.isBefore(result.maghrib))
        assertTrue(result.maghrib.isBefore(result.isha))
    }

    @Test
    fun calculatesUsingEveryHighLatitudeRule() {
        val date = LocalDate.of(2026, 6, 21)
        HighLatitudeRuleOption.values().forEach { rule ->
            val result = calculator.calculate(
                latitude = 60.1699,
                longitude = 24.9384,
                date = date,
                timezoneId = "Europe/Helsinki",
                method = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
                asrMethod = AsrMethod.STANDARD,
                highLatitudeRule = rule
            )
            assertEquals(date, result.date)
            assertTrue(result.fajr.isBefore(result.sunrise))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidCoordinates() {
        calculator.calculate(
            latitude = 120.0,
            longitude = 0.0,
            date = LocalDate.of(2026, 12, 19),
            timezoneId = "Asia/Dhaka"
        )
    }
}
