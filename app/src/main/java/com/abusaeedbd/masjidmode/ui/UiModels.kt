package com.abusaeedbd.masjidmode.ui

enum class AppPage {
    HOME, PRAYER, MOSQUES, ACTIVITY, SETTINGS, ACTIVE_SESSION, HEALTH
}

data class PrayerScheduleUi(
    val name: String,
    val waqtStart: String = "",
    val jamaatTime: String = "",
    val triggerBasis: String = "WAQT",
    val durationMinutes: Int = 30,
    val soundProfile: String = "SILENT",
    val source: String = "AUTOMATIC",
    val triggerOffsetMinutes: Int = 0
)

data class MosqueUi(
    val id: String,
    val name: String,
    val address: String,
    val detectionMethod: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Double = 150.0,
    val gpsEnabled: Boolean = false,
    val isInside: Boolean = false,
    val qrPayload: String? = null,
    val nfcTagId: String? = null
)

fun uiText(isBangla: Boolean, english: String, bangla: String): String =
    if (isBangla) bangla else english

val initialPrayerSchedules = listOf(
    PrayerScheduleUi("Fajr", durationMinutes = 30),
    PrayerScheduleUi("Dhuhr", durationMinutes = 45),
    PrayerScheduleUi("Asr", durationMinutes = 30),
    PrayerScheduleUi("Maghrib", durationMinutes = 25),
    PrayerScheduleUi("Isha", durationMinutes = 45)
)
