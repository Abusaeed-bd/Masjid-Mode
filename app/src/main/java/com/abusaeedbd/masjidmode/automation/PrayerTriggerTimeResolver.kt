package com.abusaeedbd.masjidmode.automation

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Resolves the local prayer trigger using the selected source time and signed minute offset.
 * Positive offsets start earlier; negative offsets start later.
 */
object PrayerTriggerTimeResolver {
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun resolve(
        date: LocalDate,
        waqtTime: String?,
        jamaatTime: String?,
        triggerBasis: String,
        offsetMinutes: Int,
        zoneId: ZoneId
    ): Long? {
        require(offsetMinutes in -120..120) { "Trigger offset must be between -120 and 120 minutes." }
        val selectedTime = when (triggerBasis) {
            "WAQT_START" -> waqtTime
            "JAMAAT_TIME" -> jamaatTime
            else -> throw IllegalArgumentException("Unsupported prayer trigger basis: $triggerBasis")
        } ?: return null

        val baseTime = LocalTime.parse(selectedTime, timeFormat)
        return LocalDateTime.of(date, baseTime)
            .minusMinutes(offsetMinutes.toLong())
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }
}
