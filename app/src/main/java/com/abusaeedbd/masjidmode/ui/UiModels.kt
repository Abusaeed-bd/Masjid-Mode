package com.abusaeedbd.masjidmode.ui

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class AppPage {
    HOME, PRAYER, MOSQUES, ACTIVITY, SETTINGS, ACTIVE_SESSION, SETUP
}

data class PrayerScheduleUi(
    /** Stored prayer key, such as FAJR or JUMUAH. */
    val key: String,
    val waqtStart: String = "",
    val jamaatTime: String = "",
    val triggerBasis: String = "WAQT",
    val offsetMinutes: Int = 0,
    val durationMinutes: Int = 30,
    val soundProfile: String = "SILENT",
    val isEnabled: Boolean = true
) {
    val needsJamaatTime: Boolean get() = isEnabled && triggerBasis == "JAMAAT" && jamaatTime.isBlank()
}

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

fun prayerLabel(key: String, isBangla: Boolean): String = when (key) {
    "FAJR" -> uiText(isBangla, "Fajr", "ফজর")
    "DHUHR" -> uiText(isBangla, "Dhuhr", "যোহর")
    "JUMUAH" -> uiText(isBangla, "Jumu'ah", "জুমা")
    "ASR" -> uiText(isBangla, "Asr", "আসর")
    "MAGHRIB" -> uiText(isBangla, "Maghrib", "মাগরিব")
    "ISHA" -> uiText(isBangla, "Isha", "এশা")
    else -> key
}

private val clockFormat = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)

/** Stored HH:mm to the 12-hour text shown on screen. */
fun displayTime(stored: String): String = LocalTime.parse(stored).format(clockFormat)

fun parseDisplayTime(shown: String): LocalTime? =
    if (shown.isBlank()) null else runCatching { LocalTime.parse(shown, clockFormat) }.getOrNull()

/** Fixes a mistaken AM/PM choice: Fajr is always in the morning, daytime prayers never are. */
fun correctHalfOfDay(prayerKey: String, picked: LocalTime): LocalTime = when (prayerKey) {
    "FAJR" -> if (picked.hour >= 12) picked.minusHours(12) else picked
    "DHUHR", "JUMUAH", "ASR", "MAGHRIB" -> if (picked.hour < 11) picked.plusHours(12) else picked
    // Isha can fall just after midnight far from the equator.
    "ISHA" -> if (picked.hour in 4..11) picked.plusHours(12) else picked
    else -> picked
}
