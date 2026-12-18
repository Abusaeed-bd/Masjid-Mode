package com.abusaeedbd.masjidmode.domain.model

data class Mosque(
    val id: String,
    val name: String,
    val address: String?,
    val latitude: Double?,
    val longitude: Double?,
    val radiusMeters: Double = 150.0,
    val gpsEnabled: Boolean = false,
    val qrPayload: String? = null,
    val nfcTagId: String? = null,
    val preferredDetectionMethod: String = "GPS",
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isInside: Boolean = false,
    val activeSessionId: String? = null,
    val exitPendingSinceMillis: Long? = null
) {
    init {
        require(id.isNotBlank()) { "Mosque id cannot be blank." }
        require(name.isNotBlank()) { "Mosque name cannot be blank." }
        require(radiusMeters in 50.0..2000.0) { "GPS radius must be between 50 and 2000 metres." }
        require(preferredDetectionMethod in setOf("GPS", "QR", "NFC")) {
            "Unsupported detection method."
        }
        if (gpsEnabled) {
            require(latitude != null && latitude in -90.0..90.0) { "Valid GPS latitude is required." }
            require(longitude != null && longitude in -180.0..180.0) { "Valid GPS longitude is required." }
        }
    }
}
