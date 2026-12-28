package com.abusaeedbd.masjidmode.domain.calendar

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonCalendarTest {
    private val dhaka = MoonCalendar(MoonCalendar.defaultAdjustment("Asia/Dhaka"))
    private fun day(text: String) = LocalDate.parse(text)

    @Test
    fun followsTheNationalMoonSighting() {
        // Announced: Rajab 1448 began on Friday 11 December 2026.
        assertEquals(CalendarDay(1, 7, 1448), dhaka.dayOf(day("2026-12-11")))
        assertEquals(CalendarDay(18, 7, 1448), dhaka.dayOf(day("2026-12-28")))
        assertEquals(day("2027-02-09"), dhaka.ramadanNear(day("2026-12-28")).first)
    }

    @Test
    fun lengthOfRamadanMovesEid() {
        assertEquals(CalendarDay(30, 9, 1448), dhaka.dayOf(day("2027-03-10")))
        assertEquals(CalendarDay(1, 10, 1448), dhaka.dayOf(day("2027-03-11")))
        val short = dhaka.copy(confirmedYear = 1448, confirmedLength = 29)
        assertEquals(CalendarDay(29, 9, 1448), short.dayOf(day("2027-03-09")))
        assertEquals(CalendarDay(1, 10, 1448), short.dayOf(day("2027-03-10")))
    }

    @Test
    fun tarawihStartsTheEveningBeforeAndWaitsForTheMoonAtTheEnd() {
        val month = dhaka.ramadan(1448)
        assertFalse(month.isTarawihNight(day("2027-02-07")))
        assertTrue(month.isTarawihNight(day("2027-02-08")))
        assertTrue(month.isTarawihNight(day("2027-03-08")))
        assertFalse(month.isTarawihNight(day("2027-03-09")))
        assertTrue(month.copy(lengthConfirmed = true).isTarawihNight(day("2027-03-09")))
        assertFalse(month.copy(lengthConfirmed = true).isTarawihNight(day("2027-03-10")))
    }

    @Test
    fun afterEidTheNextRamadanIsShown() {
        assertEquals(1448, dhaka.ramadanNear(day("2027-03-11")).hijriYear)
        assertEquals(1449, dhaka.ramadanNear(day("2027-03-12")).hijriYear)
    }

    @Test
    fun banglaCalendarUsedInBangladesh() {
        assertEquals(CalendarDay(1, 9, 1433), banglaDayOf(day("2026-12-16")))
        assertEquals(CalendarDay(13, 9, 1433), banglaDayOf(day("2026-12-28")))
        assertEquals(CalendarDay(8, 11, 1433), banglaDayOf(day("2027-02-21")))
        assertEquals(CalendarDay(30, 12, 1433), banglaDayOf(day("2027-04-13")))
        assertEquals(CalendarDay(1, 1, 1434), banglaDayOf(day("2027-04-14")))
        // Falgun has 30 days in a leap year.
        assertEquals(CalendarDay(30, 11, 1434), banglaDayOf(day("2028-03-14")))
    }
}
