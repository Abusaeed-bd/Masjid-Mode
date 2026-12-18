package com.abusaeedbd.masjidmode.service.prayer

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object PrayerTimeParser {
    private val formatters = listOf(
        DateTimeFormatter.ofPattern("H:mm", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    )

    fun parseLocalTime(value: String): LocalTime {
        val input = value.trim()
        require(input.isNotEmpty()) { "Time is required." }
        return formatters.firstNotNullOfOrNull { formatter ->
            runCatching { LocalTime.parse(input.uppercase(Locale.ENGLISH), formatter) }.getOrNull()
        } ?: throw IllegalArgumentException("Use 24-hour time (05:20) or 12-hour time (05:20 AM).")
    }

    fun toInstant(date: LocalDate, time: LocalTime, zoneId: ZoneId): java.time.Instant =
        ZonedDateTime.of(date, time, zoneId).toInstant()
}
