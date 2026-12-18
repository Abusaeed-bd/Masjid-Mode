package com.abusaeedbd.masjidmode.domain

import com.abusaeedbd.masjidmode.domain.model.PrayerName
import com.abusaeedbd.masjidmode.domain.model.PrayerSchedule
import com.abusaeedbd.masjidmode.domain.model.TriggerBasis
import com.abusaeedbd.masjidmode.domain.usecase.MissingPrayerTriggerException
import com.abusaeedbd.masjidmode.domain.usecase.PrayerTriggerResolver
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerTriggerResolverTest {
    private val waqt = Instant.parse("2026-12-18T06:00:00Z")
    private val jamaat = Instant.parse("2026-12-18T06:30:00Z")

    @Test
    fun resolvesWaqtAndPositiveOffsetMeansEarlier() {
        assertEquals(
            Instant.parse("2026-12-18T05:55:00Z"),
            PrayerTriggerResolver.resolve(schedule(TriggerBasis.WAQT_START, 5))
        )
    }

    @Test
    fun resolvesJamaatAndNegativeOffsetMeansLater() {
        assertEquals(
            Instant.parse("2026-12-18T06:40:00Z"),
            PrayerTriggerResolver.resolve(schedule(TriggerBasis.JAMAAT_TIME, -10))
        )
    }

    @Test(expected = MissingPrayerTriggerException::class)
    fun missingJamaatIsAnExplicitConfigurationError() {
        PrayerTriggerResolver.resolve(schedule(TriggerBasis.JAMAAT_TIME, 0).copy(jamaatTime = null))
    }

    private fun schedule(basis: TriggerBasis, offset: Int) = PrayerSchedule(
        id = "fajr-2026-12-18",
        prayerName = PrayerName.FAJR,
        date = LocalDate.parse("2026-12-18"),
        timezoneId = "Asia/Dhaka",
        waqtStart = waqt,
        jamaatTime = jamaat,
        triggerBasis = basis,
        triggerOffsetMinutes = offset
    )
}
