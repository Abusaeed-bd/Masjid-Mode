package com.abusaeedbd.masjidmode.domain.ramadan

import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import com.abusaeedbd.masjidmode.domain.calendar.MoonCalendar
import com.abusaeedbd.masjidmode.domain.prayer.PrayerTimeCalculator
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RamadanPlanTest {
    private val month = MoonCalendar(-1).ramadan(1448)
    private val plan = RamadanPlan(month, true, 120, mapOf("FAJR" to "05:40", "ISHA" to "20:00"))
    private fun row(name: String) = PrayerScheduleEntity(
        prayerName = name, triggerBasis = "JAMAAT_TIME", jamaatTime = "06:10", offsetMinutes = 5, silentDurationMinutes = 30
    )
    private fun day(text: String) = LocalDate.parse(text)

    @Test
    fun fajrChangesOnlyOnFastingDays() {
        assertEquals("06:10", plan.adjust(row("FAJR"), day("2027-02-08")).jamaatTime)
        assertEquals("05:40", plan.adjust(row("FAJR"), day("2027-02-09")).jamaatTime)
        assertEquals("06:10", plan.adjust(row("FAJR"), day("2027-03-11")).jamaatTime)
        assertEquals("06:10", plan.adjust(row("ASR"), day("2027-02-09")).jamaatTime)
    }

    @Test
    fun tarawihLengthensIshaFromTheEveningBefore() {
        val first = plan.adjust(row("ISHA"), day("2027-02-08"))
        assertEquals("20:00", first.jamaatTime)
        assertEquals(120, first.silentDurationMinutes)
        assertEquals(30, plan.adjust(row("ISHA"), day("2027-02-07")).silentDurationMinutes)
        // The eve of a possible Eid keeps the normal length.
        assertEquals(30, plan.adjust(row("ISHA"), day("2027-03-09")).silentDurationMinutes)
        assertEquals(30, plan.copy(tarawihEnabled = false).adjust(row("ISHA"), day("2027-02-10")).silentDurationMinutes)
    }

    /** Dhaka times printed for 1448: never eat later or break the fast earlier than the table, and stay within a minute. */
    @Test
    fun matchesThePrintedDhakaTimetable() {
        val printed = mapOf(
            1 to ("05:18" to "17:52"), 7 to ("05:15" to "17:55"), 9 to ("05:13" to "17:56"), 15 to ("05:09" to "18:00"),
            20 to ("05:06" to "18:02"), 25 to ("05:01" to "18:05"), 27 to ("05:00" to "18:06"), 30 to ("04:57" to "18:07")
        )
        printed.forEach { (number, times) ->
            val date = month.first.plusDays(number - 1L)
            val fast = FastDay.from(number, PrayerTimeCalculator().calculate(23.7806, 90.4074, date, "Asia/Dhaka"))
            val sehri = LocalTime.parse(times.first)
            val iftar = LocalTime.parse(times.second)
            assertTrue("Sehri $number ${fast.sehriEnds}", fast.sehriEnds in sehri.minusMinutes(1)..sehri)
            assertTrue("Iftar $number ${fast.iftar}", fast.iftar in iftar..iftar.plusMinutes(1))
        }
    }
}
