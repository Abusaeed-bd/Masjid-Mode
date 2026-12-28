package com.abusaeedbd.masjidmode.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mosques",
    indices = [Index(value = ["name"]), Index(value = ["qrCodeId"], unique = true)]
)
data class MosqueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofenceRadiusMeters: Float = 100f,
    val detectionMethod: String = "GPS",
    val qrCodeId: String? = null,
    val nfcTagId: String? = null,
    val isEnabled: Boolean = true,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

val MosqueEntity.sessionSourceId: String get() = "mosque:$id"
val MosqueEntity.isGeofenced: Boolean
    get() = isEnabled && detectionMethod == "GPS" && latitude != null && longitude != null
