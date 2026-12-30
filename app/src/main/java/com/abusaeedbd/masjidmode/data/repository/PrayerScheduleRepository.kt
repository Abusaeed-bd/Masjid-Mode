package com.abusaeedbd.masjidmode.data.repository

import com.abusaeedbd.masjidmode.data.local.dao.PrayerScheduleDao
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import com.abusaeedbd.masjidmode.domain.prayer.DailyPrayerTimes
import com.abusaeedbd.masjidmode.domain.prayer.PrayerName
import com.abusaeedbd.masjidmode.domain.ramadan.RamadanPlan
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The user's choices live only in the recurring template rows (scheduleDate = "").
 * Dated rows are a cache of a template plus that day's calculated Waqt time.
 */
class PrayerScheduleRepository(private val dao: PrayerScheduleDao) {

    /** All prayers including Jumu'ah, for the schedule editor. */
    fun observeForDate(date: LocalDate): Flow<List<PrayerScheduleEntity>> =
        combine(dao.observeDailyTemplates(), dao.observeOverrides(date.toString())) { templates, dated ->
            merge(templates, dated)
        }

    /** The five prayers that apply on [date]: on Friday, Jumu'ah replaces Dhuhr. [plan] adds the Ramadan changes. */
    suspend fun effectiveSchedules(date: LocalDate, plan: RamadanPlan? = null): List<PrayerScheduleEntity> =
        merge(dao.getDailyTemplates(), dao.getOverrides(date.toString()))
            .filter { appliesOn(it.prayerName, date) }
            .map { plan?.adjust(it, date) ?: it }

    suspend fun templates(): List<PrayerScheduleEntity> = dao.getDailyTemplates()

    suspend fun ensureDefaultSchedules(defaultSoundProfile: String = "SILENT") {
        require(defaultSoundProfile in setOf("SILENT", "VIBRATE"))
        val existing = dao.getDailyTemplates().map { it.prayerName }.toSet()
        val missing = PRAYERS.filterNot { it in existing }
        if (missing.isEmpty()) return
        dao.insertDefaults(
            missing.map { prayer ->
                // Maghrib Jamaat follows sunset. The others wait for the user's own Jamaat time; it is never guessed.
                val followsWaqt = prayer == "MAGHRIB"
                PrayerScheduleEntity(
                    prayerName = prayer,
                    soundProfile = defaultSoundProfile,
                    triggerBasis = if (followsWaqt) "WAQT_START" else "JAMAAT_TIME",
                    offsetMinutes = if (followsWaqt) 0 else 5,
                    silentDurationMinutes = if (prayer == "JUMUAH") 60 else 30
                )
            }
        )
    }

    suspend fun updateSoundProfileForAll(profile: String) {
        require(profile in setOf("SILENT", "VIBRATE"))
        dao.updateAllSoundProfiles(profile, System.currentTimeMillis())
    }

    /** Saves the user's choices for every day. A null Waqt time means "calculate it automatically". */
    suspend fun saveRecurring(schedule: PrayerScheduleEntity) {
        require(schedule.silentDurationMinutes in 1..720)
        require(schedule.offsetMinutes in -120..120)
        require(schedule.triggerBasis in setOf("WAQT_START", "JAMAAT_TIME"))
        require(schedule.soundProfile in setOf("SILENT", "VIBRATE"))
        schedule.waqtTime?.let { requireTime(it) }
        schedule.jamaatTime?.let { requireTime(it) }

        val template = dao.getDailyTemplates().first { it.prayerName == schedule.prayerName }
        val manualWaqt = schedule.waqtTime.takeIf { schedule.sourceType == "MANUAL" }
        dao.deleteDatedRows(schedule.prayerName)
        dao.update(
            schedule.copy(
                id = template.id,
                scheduleDate = "",
                waqtTime = manualWaqt,
                sourceType = if (manualWaqt != null) "MANUAL" else "AUTOMATIC",
                updatedAtEpochMillis = System.currentTimeMillis()
            )
        )
    }

    /** Sets the Jamaat times received from someone else. The user's other choices stay. */
    suspend fun setJamaatTimes(times: Map<String, LocalTime>) {
        dao.getDailyTemplates().forEach { row ->
            val time = times[row.prayerName] ?: return@forEach
            val followedWaqt = row.triggerBasis != "JAMAAT_TIME"
            saveRecurring(
                row.copy(
                    jamaatTime = time.format(DateTimeFormatter.ofPattern("HH:mm")),
                    triggerBasis = "JAMAAT_TIME",
                    offsetMinutes = if (followedWaqt) 5 else row.offsetMinutes
                )
            )
        }
    }

    suspend fun saveCalculatedTimes(times: DailyPrayerTimes) {
        val dateKey = times.date.toString()
        val dated = dao.getOverrides(dateKey).associateBy { it.prayerName }
        dao.getDailyTemplates().forEach { template ->
            if (template.sourceType == "MANUAL") return@forEach
            val waqt = when (template.prayerName) {
                "JUMUAH" -> times.dhuhr
                else -> times[PrayerName.valueOf(template.prayerName)]
            }.format(DateTimeFormatter.ofPattern("HH:mm"))
            val current = dated[template.prayerName]
            val updated = template.copy(
                id = current?.id ?: 0L,
                scheduleDate = dateKey,
                waqtTime = waqt,
                updatedAtEpochMillis = current?.updatedAtEpochMillis ?: System.currentTimeMillis()
            )
            if (updated != current) dao.upsert(updated)
        }
    }

    suspend fun deleteRowsBefore(date: LocalDate) = dao.deleteRowsBefore(date.toString())

    private fun merge(templates: List<PrayerScheduleEntity>, dated: List<PrayerScheduleEntity>): List<PrayerScheduleEntity> {
        val byName = dated.associateBy { it.prayerName }
        return templates.map { byName[it.prayerName] ?: it }
    }

    private fun requireTime(value: String) {
        require(Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(value)) {
            "Time must use 24-hour HH:mm format."
        }
    }

    companion object {
        val PRAYERS = listOf("FAJR", "DHUHR", "JUMUAH", "ASR", "MAGHRIB", "ISHA")

        fun appliesOn(prayerName: String, date: LocalDate): Boolean = when (prayerName) {
            "JUMUAH" -> date.dayOfWeek == DayOfWeek.FRIDAY
            "DHUHR" -> date.dayOfWeek != DayOfWeek.FRIDAY
            else -> true
        }
    }
}
