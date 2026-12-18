package com.abusaeedbd.masjidmode.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "prayer_schedules",
    indices = [Index(value = ["prayerName", "scheduleDate"], unique = true)]
)
data class PrayerScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prayerName: String,
    /** Empty string is the recurring daily template; otherwise yyyy-MM-dd. */
    val scheduleDate: String = "",
    /** Local wall-clock HH:mm. Null until a time is configured or calculated. */
    val waqtTime: String? = null,
    /** Congregation time is a mosque/user override; it is never inferred. */
    val jamaatTime: String? = null,
    val sourceType: String = "AUTOMATIC",
    val triggerBasis: String = "WAQT_START",
    val offsetMinutes: Int = 0,
    val silentDurationMinutes: Int = 30,
    val soundProfile: String = "SILENT",
    val isEnabled: Boolean = true,
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)
