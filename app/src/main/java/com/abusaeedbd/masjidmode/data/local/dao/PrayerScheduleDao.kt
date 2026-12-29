package com.abusaeedbd.masjidmode.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerScheduleDao {
    @Query("SELECT * FROM prayer_schedules WHERE scheduleDate = '' ORDER BY CASE prayerName WHEN 'FAJR' THEN 1 WHEN 'DHUHR' THEN 2 WHEN 'JUMUAH' THEN 3 WHEN 'ASR' THEN 4 WHEN 'MAGHRIB' THEN 5 WHEN 'ISHA' THEN 6 ELSE 7 END")
    fun observeDailyTemplates(): Flow<List<PrayerScheduleEntity>>

    @Query("SELECT * FROM prayer_schedules WHERE scheduleDate = :date ORDER BY CASE prayerName WHEN 'FAJR' THEN 1 WHEN 'DHUHR' THEN 2 WHEN 'JUMUAH' THEN 3 WHEN 'ASR' THEN 4 WHEN 'MAGHRIB' THEN 5 WHEN 'ISHA' THEN 6 ELSE 7 END")
    fun observeOverrides(date: String): Flow<List<PrayerScheduleEntity>>

    @Query("SELECT * FROM prayer_schedules WHERE scheduleDate = :date")
    suspend fun getOverrides(date: String): List<PrayerScheduleEntity>

    @Query("SELECT * FROM prayer_schedules WHERE scheduleDate = ''")
    suspend fun getDailyTemplates(): List<PrayerScheduleEntity>

    @Query("SELECT * FROM prayer_schedules WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PrayerScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: PrayerScheduleEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaults(schedules: List<PrayerScheduleEntity>)

    @Update
    suspend fun update(schedule: PrayerScheduleEntity)

    @Query("UPDATE prayer_schedules SET soundProfile = :profile, updatedAtEpochMillis = :updatedAt")
    suspend fun updateAllSoundProfiles(profile: String, updatedAt: Long)

    @Query("DELETE FROM prayer_schedules WHERE prayerName = :prayerName AND scheduleDate != ''")
    suspend fun deleteDatedRows(prayerName: String)

    @Query("DELETE FROM prayer_schedules WHERE scheduleDate != '' AND scheduleDate < :date")
    suspend fun deleteRowsBefore(date: String)
}
