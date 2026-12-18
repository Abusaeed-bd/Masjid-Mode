package com.abusaeedbd.masjidmode.domain.model

import java.time.Instant
import java.time.LocalDate

enum class PrayerName { FAJR, DHUHR, ASR, MAGHRIB, ISHA }
enum class ScheduleSource { MANUAL, AUTOMATIC }
enum class TriggerBasis { WAQT_START, JAMAAT_TIME }
enum class SoundProfile { SILENT, VIBRATE }
enum class SessionSource { PRAYER, MOSQUE_GPS, MOSQUE_QR, MOSQUE_NFC }
enum class SessionStatus { ACTIVE, COMPLETED, FAILED, SKIPPED_OVERRIDE }
enum class AsrMethod { STANDARD, HANAFI }
enum class CalculationMethodId {
    KARACHI, MUSLIM_WORLD_LEAGUE, EGYPTIAN, UMM_AL_QURA, DUBAI,
    MOON_SIGHTING_COMMITTEE, NORTH_AMERICA, KUWAIT, QATAR, SINGAPORE, TURKEY
}
enum class HighLatitudeRuleId { MIDDLE_OF_THE_NIGHT, SEVENTH_OF_THE_NIGHT, TWILIGHT_ANGLE }

data class PrayerCalculationSettings(
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val calculationMethod: CalculationMethodId = CalculationMethodId.KARACHI,
    val asrMethod: AsrMethod = AsrMethod.HANAFI,
    val highLatitudeRule: HighLatitudeRuleId? = null,
    /** Positive calculation adjustments move a calculated prayer time later. */
    val prayerAdjustmentsMinutes: Map<PrayerName, Int> = emptyMap()
) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90." }
        require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180." }
        java.time.ZoneId.of(timezoneId)
    }
}

data class PrayerTimeSet(
    val date: LocalDate,
    val timezoneId: String,
    val times: Map<PrayerName, Instant>,
    val sunrise: Instant
)

data class PrayerSchedule(
    val id: String,
    val prayerName: PrayerName,
    val date: LocalDate,
    val timezoneId: String,
    val waqtStart: Instant?,
    val jamaatTime: Instant?,
    val source: ScheduleSource = ScheduleSource.MANUAL,
    val isEnabled: Boolean = true,
    val triggerBasis: TriggerBasis = TriggerBasis.WAQT_START,
    /** Positive means trigger earlier than the selected Waqt/Jamaat time. */
    val triggerOffsetMinutes: Int = 0,
    val silentDurationMinutes: Int = 30,
    val soundProfile: SoundProfile = SoundProfile.SILENT
) {
    init {
        require(id.isNotBlank()) { "Schedule id cannot be blank." }
        require(silentDurationMinutes in 1..360) { "Duration must be between 1 and 360 minutes." }
        java.time.ZoneId.of(timezoneId)
    }
}

data class SoundLease(
    val sessionId: String,
    val source: SessionSource,
    val sourceId: String?,
    val profile: SoundProfile,
    val startedAtMillis: Long,
    val expiresAtMillis: Long
) {
    init {
        require(sessionId.isNotBlank()) { "Session id cannot be blank." }
        require(expiresAtMillis > startedAtMillis) { "Session expiry must be after its start." }
    }
}

data class SoundStateSnapshot(
    val originalRingerMode: Int,
    val lastAppliedRingerMode: Int?,
    val userOverride: Boolean
)
