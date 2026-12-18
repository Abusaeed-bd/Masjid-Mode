package com.abusaeedbd.masjidmode.data.repository

import com.abusaeedbd.masjidmode.data.local.dao.PrayerScheduleDao
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import kotlinx.coroutines.flow.Flow

class PrayerScheduleRepository(private val dao: PrayerScheduleDao) {
    val dailySchedules: Flow<List<PrayerScheduleEntity>> = dao.observeDailyTemplates()

    suspend fun ensureDefaultSchedules() {
        if (dao.countDailyTemplates() == 0) {
            dao.insertDefaults(
                listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA").map { prayer ->
                    PrayerScheduleEntity(
                        prayerName = prayer,
                        silentDurationMinutes = when (prayer) {
                            "FAJR" -> 30
                            "DHUHR" -> 45
                            "ASR" -> 30
                            "MAGHRIB" -> 25
                            else -> 45
                        }
                    )
                }
            )
        }
    }

    suspend fun save(schedule: PrayerScheduleEntity) {
        dao.upsert(schedule.copy(updatedAtEpochMillis = System.currentTimeMillis()))
    }

    suspend fun update(schedule: PrayerScheduleEntity) {
        dao.update(schedule.copy(updatedAtEpochMillis = System.currentTimeMillis()))
    }

    suspend fun scheduleFor(id: Long): PrayerScheduleEntity? = dao.getById(id)
}
