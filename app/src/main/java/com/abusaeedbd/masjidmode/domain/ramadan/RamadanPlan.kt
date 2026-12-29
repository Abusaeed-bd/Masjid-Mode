package com.abusaeedbd.masjidmode.domain.ramadan

import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import com.abusaeedbd.masjidmode.domain.calendar.RamadanMonth
import com.abusaeedbd.masjidmode.domain.prayer.DailyPrayerTimes
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** What changes in Ramadan. The user's normal times are never touched, so they return by themselves after it. */
data class RamadanPlan(
    val month: RamadanMonth,
    val tarawihEnabled: Boolean,
    val tarawihMinutes: Int,
    /** Prayer key to Jamaat time, HH:mm. A prayer without one keeps its normal time. */
    val jamaat: Map<String, String>
) {
    fun adjust(row: PrayerScheduleEntity, date: LocalDate): PrayerScheduleEntity {
        val isIsha = row.prayerName == "ISHA"
        // Isha belongs to the coming fast: Ramadan starts with the evening before the first one.
        val inRamadan = (if (isIsha) date.plusDays(1) else date) in month
        val time = jamaat[row.prayerName]
        var adjusted = if (inRamadan && time != null) row.copy(jamaatTime = time, triggerBasis = "JAMAAT_TIME") else row
        if (isIsha && tarawihEnabled && month.isTarawihNight(date)) {
            adjusted = adjusted.copy(silentDurationMinutes = maxOf(row.silentDurationMinutes, tarawihMinutes))
        }
        return adjusted
    }

    companion object {
        val PRAYERS = listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")
    }
}

data class FastDay(val number: Int, val date: LocalDate, val sehriEnds: LocalTime, val iftar: LocalTime) {
    companion object {
        /**
         * The Islamic Foundation's printed table for Dhaka ends Sehri a minute before the calculated Fajr and
         * puts Iftar two minutes after the calculated sunset. The same caution is kept everywhere.
         */
        fun from(number: Int, times: DailyPrayerTimes) =
            FastDay(
                number,
                times.date,
                times.fajr.truncatedTo(ChronoUnit.MINUTES).minusMinutes(1),
                times.maghrib.truncatedTo(ChronoUnit.MINUTES).plusMinutes(2)
            )
    }
}
