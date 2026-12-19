package com.abusaeedbd.masjidmode.domain.prayer

import java.time.LocalDate
import java.time.LocalTime

enum class PrayerName { FAJR, DHUHR, ASR, MAGHRIB, ISHA }
enum class PrayerCalculationMethod {
    KARACHI, MUSLIM_WORLD_LEAGUE, EGYPTIAN, UMM_AL_QURA, MOON_SIGHTING_COMMITTEE, NORTH_AMERICA
}
enum class AsrMethod { STANDARD, HANAFI }
enum class HighLatitudeRuleOption { MIDDLE_OF_THE_NIGHT, SEVENTH_OF_THE_NIGHT, TWILIGHT_ANGLE }

data class DailyPrayerTimes(
    val date: LocalDate,
    val timezoneId: String,
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime
) {
    operator fun get(prayer: PrayerName): LocalTime = when (prayer) {
        PrayerName.FAJR -> fajr
        PrayerName.DHUHR -> dhuhr
        PrayerName.ASR -> asr
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISHA -> isha
    }
}
