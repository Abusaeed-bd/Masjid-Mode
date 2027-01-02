package com.abusaeedbd.masjidmode.feature.mosque

import com.abusaeedbd.masjidmode.automation.MosqueDetection
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MosqueStatusTest {
    private val today = LocalDate.of(2027, 1, 2)
    private val mosque = MosqueEntity(3, "Town", latitude = 24.0, longitude = 88.0)

    private fun event(day: LocalDate, hour: Int, result: String, details: String? = null, source: String = "mosque:3") = AutomationEventEntity(
        eventType = MosqueDetection.CHECK, sourceType = source, result = result, details = details,
        eventTimestampEpochMillis = day.atTime(hour, 5).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    )

    @Test
    fun tellsWhatGpsSawLast() {
        val events = listOf(
            event(today.minusDays(1), 13, MosqueDetection.INSIDE),
            event(today, 13, MosqueDetection.OUTSIDE, "240"),
            event(today, 16, MosqueDetection.INSIDE, source = "mosque:4")
        )
        assertEquals("Today 1:05 · 240 m away", latestSighting(mosque, events, today, false))
        assertEquals("Yesterday 1:05", lastFound(mosque, events, today, false))
        assertNull(lastFound(mosque, events.drop(1), today, false))
        assertEquals("GPS এখনো দেখেনি", latestSighting(mosque, emptyList(), today, true))
    }

    @Test
    fun distances() {
        assertEquals("২৪০ মিটার", distanceText(240, true))
        assertEquals("3.2 km", distanceText(3210, false))
    }

    @Test
    fun allowsForAnUncertainLocationOnlyUpToAPoint() {
        assertTrue(MosqueDetection.isInside(130f, 100f, 40f))
        assertFalse(MosqueDetection.isInside(160f, 100f, 2000f))
    }
}
