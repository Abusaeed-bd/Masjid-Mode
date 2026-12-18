package com.abusaeedbd.masjidmode.domain.repository

import com.abusaeedbd.masjidmode.domain.model.PrayerSchedule
import java.time.LocalDate

interface PrayerScheduleRepository {
    fun save(schedule: PrayerSchedule)
    fun getForDate(date: LocalDate): List<PrayerSchedule>
    fun delete(scheduleId: String)
}
