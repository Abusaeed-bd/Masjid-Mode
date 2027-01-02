package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Mosque detection only silences the phone around a prayer, so living beside a mosque does not mute it all day. */
object MosquePrayerWindow {
    private const val FALLBACK_MINUTES = 60

    /**
     * Minutes to stay quiet from [now], or null when no prayer is near.
     * With no prayer times configured there is nothing to compare against, so a fixed session is used.
     */
    fun quietMinutes(
        date: LocalDate,
        now: LocalDateTime,
        rows: List<PrayerScheduleEntity>,
        /** Prayers whose own quiet time is already over; the sound has come back and should stay. */
        finished: Set<String> = emptySet(),
        /** With the automation on, a prayer's own quiet time decides when the sound returns. */
        automationOn: Boolean = false
    ): Int? {
        val windows = rows.mapNotNull { row ->
            val jamaat = row.jamaatTime?.let(LocalTime::parse)
            val waqt = row.waqtTime?.let(LocalTime::parse)
            val ownStart = (if (row.triggerBasis == "JAMAAT_TIME") jamaat else waqt)?.let { date.atTime(it).minusMinutes(row.offsetMinutes.toLong()) }
            val ownEnd = ownStart?.takeIf { automationOn && row.isEnabled }?.plusMinutes(row.silentDurationMinutes.toLong())
            when {
                jamaat != null -> date.atTime(jamaat).let { it.minusMinutes(45) to it.plusMinutes(maxOf(45, row.silentDurationMinutes).toLong()) }
                waqt != null -> date.atTime(waqt).let { it.minusMinutes(15) to it.plusMinutes(90) }
                else -> null
            }?.let { (start, end) -> row.prayerName to (start to (ownEnd ?: end)) }
        }
        if (windows.isEmpty()) return FALLBACK_MINUTES
        val end = windows.filter { it.first !in finished }.map { it.second }.filter { (start, end) -> !now.isBefore(start) && now.isBefore(end) }
            .maxOfOrNull { it.second } ?: return null
        return java.time.Duration.between(now, end).toMinutes().toInt().coerceAtLeast(1)
    }
}
