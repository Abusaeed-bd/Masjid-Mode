package com.abusaeedbd.masjidmode.ui

enum class AppPage {
    HOME, PRAYER, MOSQUES, ACTIVITY, SETTINGS, ACTIVE_SESSION, HEALTH
}

data class PrayerScheduleUi(
    val id: Long = 0,
    val name: String,
    val waqtStart: String = "",
    val jamaatTime: String = "",
    val triggerBasis: String = "WAQT",
    val offsetMinutes: Int = 0,
    val durationMinutes: Int = 30,
    val soundProfile: String = "SILENT"
)

data class MosqueUi(
    val id: Long,
    val name: String,
    val address: String,
    val detectionMethod: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofenceRadiusMeters: Float = 100f,
    val qrCodeId: String? = null,
    val nfcTagId: String? = null
)

fun uiText(isBangla: Boolean, english: String, bangla: String): String =
    if (isBangla) bangla else english

val initialPrayerSchedules = listOf(
    PrayerScheduleUi(name = "Fajr", durationMinutes = 30),
    PrayerScheduleUi(name = "Dhuhr", durationMinutes = 45),
    PrayerScheduleUi(name = "Asr", durationMinutes = 30),
    PrayerScheduleUi(name = "Maghrib", durationMinutes = 25),
    PrayerScheduleUi(name = "Isha", durationMinutes = 45)
)
