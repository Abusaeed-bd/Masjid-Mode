package com.abusaeedbd.masjidmode.domain.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class PrayerTimeCalculator {
    fun calculate(
        latitude: Double,
        longitude: Double,
        date: LocalDate,
        timezoneId: String,
        method: PrayerCalculationMethod = PrayerCalculationMethod.KARACHI,
        asrMethod: AsrMethod = AsrMethod.HANAFI,
        highLatitudeRule: HighLatitudeRuleOption = HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT
    ): DailyPrayerTimes {
        require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90." }
        require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180." }

        val zoneId = ZoneId.of(timezoneId)
        val parameters = calculationParameters(method)
        parameters.madhab = if (asrMethod == AsrMethod.HANAFI) Madhab.HANAFI else Madhab.SHAFI
        parameters.highLatitudeRule = when (highLatitudeRule) {
            HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            HighLatitudeRuleOption.SEVENTH_OF_THE_NIGHT -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
            HighLatitudeRuleOption.TWILIGHT_ANGLE -> HighLatitudeRule.TWILIGHT_ANGLE
        }

        val components = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val result = PrayerTimes(Coordinates(latitude, longitude), components, parameters)

        fun localTime(value: java.util.Date?): java.time.LocalTime =
            requireNotNull(value) { "Prayer time calculation failed for the selected location and date." }
                .let { Instant.ofEpochMilli(it.time).atZone(zoneId).toLocalTime() }

        return DailyPrayerTimes(
            date = date,
            timezoneId = timezoneId,
            fajr = localTime(result.fajr),
            sunrise = localTime(result.sunrise),
            dhuhr = localTime(result.dhuhr),
            asr = localTime(result.asr),
            maghrib = localTime(result.maghrib),
            isha = localTime(result.isha)
        )
    }

    private fun calculationParameters(method: PrayerCalculationMethod) = when (method) {
        PrayerCalculationMethod.KARACHI -> CalculationMethod.KARACHI.parameters
        PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
        PrayerCalculationMethod.EGYPTIAN -> CalculationMethod.EGYPTIAN.parameters
        PrayerCalculationMethod.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA.parameters
        PrayerCalculationMethod.MOON_SIGHTING_COMMITTEE -> CalculationMethod.MOON_SIGHTING_COMMITTEE.parameters
        PrayerCalculationMethod.NORTH_AMERICA -> CalculationMethod.NORTH_AMERICA.parameters
    }
}
