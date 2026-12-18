package com.abusaeedbd.masjidmode.data.repository

import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.domain.model.PrayerSchedule
import com.abusaeedbd.masjidmode.domain.repository.PrayerScheduleRepository
import java.time.LocalDate

class LocalPrayerScheduleRepository(private val database: MasjidModeDatabase) : PrayerScheduleRepository {
    override fun save(schedule: PrayerSchedule) = database.savePrayerSchedule(schedule)
    override fun getForDate(date: LocalDate): List<PrayerSchedule> = database.getPrayerSchedules(date)
    override fun delete(scheduleId: String) = database.deletePrayerSchedule(scheduleId)
}
