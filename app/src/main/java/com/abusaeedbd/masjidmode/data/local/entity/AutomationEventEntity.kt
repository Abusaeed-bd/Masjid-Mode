package com.abusaeedbd.masjidmode.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "automation_events",
    indices = [Index(value = ["eventTimestampEpochMillis"])]
)
data class AutomationEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long? = null,
    val eventType: String,
    val sourceType: String,
    val eventTimestampEpochMillis: Long = System.currentTimeMillis(),
    val result: String,
    val details: String? = null
)
