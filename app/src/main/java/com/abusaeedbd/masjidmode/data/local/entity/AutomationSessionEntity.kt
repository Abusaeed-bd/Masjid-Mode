package com.abusaeedbd.masjidmode.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "automation_sessions",
    indices = [Index(value = ["status", "expiresAtEpochMillis"])]
)
data class AutomationSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceType: String,
    val sourceId: String,
    val sourceLabel: String,
    val soundProfile: String,
    val originalRingerMode: Int,
    val appliedRingerMode: Int,
    val startedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val status: String = "ACTIVE",
    val userOverride: Boolean = false
)
