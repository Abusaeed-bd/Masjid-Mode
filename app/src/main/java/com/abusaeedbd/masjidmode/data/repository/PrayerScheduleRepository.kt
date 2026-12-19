package com.abusaeedbd.masjidmode.data.repository

import com.abusaeedbd.masjidmode.data.local.dao.PrayerScheduleDao
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import com.abusaeedbd.masjidmode.domain.prayer.DailyPrayerTimes
import com.abusaeedbd.masjidmode.domain.prayer.PrayerName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PrayerScheduleRepository(private val dao: PrayerScheduleDao) {
    val dailySchedules: Flow<List<PrayerScheduleEntity>> = dao.observeDailyTemplates()

    fun observeForDate(date: LocalDate): Flow<List<PrayerScheduleEntity>> {
        val dateKey = date.toString()
        return combine(dao.observeDailyTemplates(), dao.observeOverrides(dateKey)) { templates, overrides ->
            val byName = overrides.associateBy { it.prayerName }
            templates.map { template -> byName[template.prayerName] ?: template }
        }
    }

    suspend fun effectiveSchedules(date: LocalDate): List<PrayerScheduleEntity> {
        val templates = dao.getDailyTemplates()
        val overrides = dao.getOverrides(date.toString()).associateBy { it.prayerName }
        return templates.map { template -> overrides[template.prayerName] ?: template }
    }

    suspend fun ensureDefaultSchedules(defaultSoundProfile: String = "SILENT") {
        require(defaultSoundProfile in setOf("SILENT", "VIBRATE"))
        if (dao.countDailyTemplates() == 0) {
            dao.insertDefaults(
                listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA").map { prayer ->
                    PrayerScheduleEntity(
                        prayerName = prayer,
                        soundProfile = defaultSoundProfile,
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

    suspend fun updateSoundProfileForAll(profile: String) {
        require(profile in setOf("SILENT", "VIBRATE"))
        dao.updateAllSoundProfiles(profile, System.currentTimeMillis())
    }

    suspend fun save(schedule: PrayerScheduleEntity) {
        dao.upsert(schedule.copy(updatedAtEpochMillis = System.currentTimeMillis()))
    }

    suspend fun update(schedule: PrayerScheduleEntity) {
        require(schedule.silentDurationMinutes in 1..720)
        require(schedule.offsetMinutes in -120..120)
        require(schedule.triggerBasis in setOf("WAQT_START", "JAMAAT_TIME"))
        require(schedule.soundProfile in setOf("SILENT", "VIBRATE"))
        schedule.waqtTime?.let { requireTime(it) }
        schedule.jamaatTime?.let { requireTime(it) }
        dao.update(schedule.copy(updatedAtEpochMillis = System.currentTimeMillis()))
    }

    suspend fun saveCalculatedTimes(date: LocalDate, times: DailyPrayerTimes) {
        require(times.date == date)
        val dateKey = date.toString()
        val templates = dao.getDailyTemplates().associateBy { it.prayerName }
        val overrides = dao.getOverrides(dateKey).associateBy { it.prayerName }

        val names = listOf(
            PrayerName.FAJR to "FAJR",
            PrayerName.DHUHR to "DHUHR",
            PrayerName.ASR to "ASR",
            PrayerName.MAGHRIB to "MAGHRIB",
            PrayerName.ISHA to "ISHA"
        )
        names.forEach { (prayer, key) ->
            val current = overrides[key]
            if (current?.sourceType == "MANUAL") return@forEach
            val template = current ?: templates[key] ?: return@forEach
            if (current == null && template.sourceType == "MANUAL" && template.waqtTime != null) return@forEach
            dao.upsert(
                template.copy(
                    id = current?.id ?: 0L,
                    scheduleDate = dateKey,
                    waqtTime = times[prayer].format(DateTimeFormatter.ofPattern("HH:mm")),
                    sourceType = "AUTOMATIC",
                    updatedAtEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun scheduleFor(id: Long): PrayerScheduleEntity? = dao.getById(id)

    private fun requireTime(value: String) {
        require(Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$").matches(value)) {
            "Time must use 24-hour HH:mm format."
        }
    }
}
