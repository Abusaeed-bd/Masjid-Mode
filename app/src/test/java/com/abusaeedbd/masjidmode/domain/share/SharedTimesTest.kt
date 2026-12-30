package com.abusaeedbd.masjidmode.domain.share

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedTimesTest {
    private val shared = SharedTimes(
        "টাউন জামে মসজিদ & Co", LocalDate.of(2026, 12, 30), false,
        mapOf("FAJR" to LocalTime.of(6, 10), "JUMUAH" to LocalTime.of(13, 15), "ISHA" to LocalTime.of(19, 45))
    )

    @Test
    fun comesBackTheSameFromAWholeMessage() {
        assertEquals(shared, SharedTimes.parse("নতুন সময়\n" + shared.toLink() + "\nজাযাকাল্লাহ"))
        assertEquals(shared.copy(isRamadan = true), SharedTimes.parse(shared.copy(isRamadan = true).toLink()))
        assertEquals(shared, SharedTimes.parse("masjidmode://times?" + shared.toLink().substringAfter("#")))
        assertTrue(shared.toLink().startsWith(SharedTimes.PAGE + "#"))
    }

    @Test
    fun refusesWhatIsNotATimetable() {
        fun link(values: String) = SharedTimes.parse("masjidmode://times?$values")
        assertNull(SharedTimes.parse("https://example.com/#v=1&d=2026-12-30&fajr=0610"))
        assertNull(SharedTimes.parse(""))
        assertNull(link("v=1&d=2026-12-30"))
        assertNull(link("v=2&d=2026-12-30&fajr=0610"))
        assertNull(link("v=1&d=2026-12-30&fajr=2510"))
        // Dhuhr at night would silence the phone at the wrong time.
        assertNull(link("v=1&d=2026-12-30&fajr=0610&dhuhr=0130"))
        assertNull(link("v=1&fajr=0610"))
    }

    @Test
    fun keepsTheNameShortAndOnOneLine() {
        val parsed = SharedTimes.parse("masjidmode://times?v=1&d=2026-12-30&fajr=0610&n=" + "a%0A".repeat(60))!!
        assertTrue(parsed.mosque.length <= SharedTimes.MAX_NAME && '\n' !in parsed.mosque)
    }
}
