package com.abusaeedbd.masjidmode.domain.usecase

import com.abusaeedbd.masjidmode.domain.model.PrayerSchedule
import com.abusaeedbd.masjidmode.domain.model.TriggerBasis
import java.time.Instant

class MissingPrayerTriggerException(message: String) : IllegalStateException(message)

object PrayerTriggerResolver {
    /**
     * Positive offset means this many minutes before the selected time; negative means after.
     * There is deliberately no implicit fallback between Waqt and Jamaat.
     */
    fun resolve(schedule: PrayerSchedule): Instant {
        check(schedule.isEnabled) { "This prayer schedule is disabled." }
        val base = when (schedule.triggerBasis) {
            TriggerBasis.WAQT_START -> schedule.waqtStart
                ?: throw MissingPrayerTriggerException("Waqt Start has not been configured.")
            TriggerBasis.JAMAAT_TIME -> schedule.jamaatTime
                ?: throw MissingPrayerTriggerException(
                    "Jamaat Time is required because this prayer is configured to trigger by Jamaat."
                )
        }
        return base.minusSeconds(schedule.triggerOffsetMinutes.toLong() * 60L)
    }
}
