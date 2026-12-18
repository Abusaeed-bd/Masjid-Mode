package com.abusaeedbd.masjidmode.service.prayer

import com.abusaeedbd.masjidmode.domain.model.AsrMethod
import com.abusaeedbd.masjidmode.domain.model.HighLatitudeRuleId
import com.abusaeedbd.masjidmode.domain.model.PrayerCalculationSettings
import com.abusaeedbd.masjidmode.domain.model.PrayerName
import com.abusaeedbd.masjidmode.domain.model.PrayerTimeSet
import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule as AdhanHighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Offline Adhan adapter. Returned times are absolute instants for the selected local date. */
class AdhanPrayerCalculator {
    fun calculate(date: LocalDate, settings: PrayerCalculationSettings): PrayerTimeSet {
        val zone = ZoneId.of(settings.timezoneId)
        val coordinates = Coordinates(settings.latitude, settings.longitude)
        val method = CalculationMethod.valueOf(settings.calculationMethod.name)
        val parameters = method.parameters.copy(
            madhab = if (settings.asrMethod == AsrMethod.HANAFI) Madhab.HANAFI else Madhab.SHAFI,
            highLatitudeRule = settings.highLatitudeRule?.let(::toAdhanRule)
        )
        val calculated = PrayerTimes(
            coordinates,
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            parameters
        )

        fun adjusted(value: kotlin.time.Instant, prayer: PrayerName): Instant {
            val base = Instant.ofEpochMilli(value.toEpochMilliseconds())
            val adjustment = settings.prayerAdjustmentsMinutes[prayer] ?: 0
            return base.plus(Duration.ofMinutes(adjustment.toLong()))
        }

        val times = linkedMapOf(
            PrayerName.FAJR to adjusted(calculated.fajr, PrayerName.FAJR),
            PrayerName.DHUHR to adjusted(calculated.dhuhr, PrayerName.DHUHR),
            PrayerName.ASR to adjusted(calculated.asr, PrayerName.ASR),
            PrayerName.MAGHRIB to adjusted(calculated.maghrib, PrayerName.MAGHRIB),
            PrayerName.ISHA to adjusted(calculated.isha, PrayerName.ISHA)
        )
        times.values.forEach { it.atZone(zone) }
        return PrayerTimeSet(
            date = date,
            timezoneId = settings.timezoneId,
            times = times,
            sunrise = Instant.ofEpochMilli(calculated.sunrise.toEpochMilliseconds())
        )
    }

    private fun toAdhanRule(rule: HighLatitudeRuleId): AdhanHighLatitudeRule =
        when (rule) {
            HighLatitudeRuleId.MIDDLE_OF_THE_NIGHT -> AdhanHighLatitudeRule.MIDDLE_OF_THE_NIGHT
            HighLatitudeRuleId.SEVENTH_OF_THE_NIGHT -> AdhanHighLatitudeRule.SEVENTH_OF_THE_NIGHT
            HighLatitudeRuleId.TWILIGHT_ANGLE -> AdhanHighLatitudeRule.TWILIGHT_ANGLE
        }
}
