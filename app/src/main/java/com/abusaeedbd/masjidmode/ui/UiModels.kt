package com.abusaeedbd.masjidmode.ui

import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import java.time.LocalTime

enum class AppPage {
    HOME, PRAYER, MOSQUES, HISTORY, SETTINGS, EDITOR, QUIET, SETUP, RAMADAN, CALENDAR, QIBLA, SHARE, RECEIVED
}

data class PrayerScheduleUi(
    /** Stored prayer key, such as FAJR or JUMUAH. */
    val key: String,
    val waqt: LocalTime? = null,
    /** True when the user typed the Waqt time instead of letting the app calculate it. */
    val waqtIsManual: Boolean = false,
    val jamaat: LocalTime? = null,
    val usesJamaat: Boolean = false,
    val offsetMinutes: Int = 0,
    val durationMinutes: Int = 30,
    val soundProfile: String = "SILENT",
    val isEnabled: Boolean = true
) {
    val needsJamaatTime: Boolean get() = isEnabled && usesJamaat && jamaat == null

    /** The time to show people: Jamaat when known, otherwise Waqt. */
    val shownTime: LocalTime? get() = if (usesJamaat) jamaat ?: waqt else waqt

    /** When the phone goes quiet, or null when it will not. */
    val quietFrom: LocalTime?
        get() = (if (usesJamaat) jamaat else waqt)?.takeIf { isEnabled }?.minusMinutes(offsetMinutes.toLong())
}

internal fun PrayerScheduleEntity.toUiModel() = PrayerScheduleUi(
    key = prayerName,
    waqt = waqtTime?.let(LocalTime::parse),
    waqtIsManual = sourceType == "MANUAL",
    jamaat = jamaatTime?.let(LocalTime::parse),
    usesJamaat = triggerBasis == "JAMAAT_TIME",
    offsetMinutes = offsetMinutes,
    durationMinutes = silentDurationMinutes,
    soundProfile = soundProfile,
    isEnabled = isEnabled
)

/** The next prayer still to come today, or tomorrow's first one after Isha. */
fun nextPrayer(prayers: List<PrayerScheduleUi>, now: LocalTime): PrayerScheduleUi? {
    val timed = prayers.filter { it.shownTime != null }.sortedBy { it.shownTime }
    return timed.firstOrNull { it.shownTime!!.isAfter(now) } ?: timed.firstOrNull()
}

data class PrayerWait(val minutesLeft: Int, /** From 0 to 1, since the prayer before. */ val passed: Float)

/** How long until [next], which may be tomorrow, and how much of the time since the previous prayer has gone. */
fun nextPrayerWait(prayers: List<PrayerScheduleUi>, next: LocalTime, now: LocalTime): PrayerWait {
    val day = 24 * 60 * 60
    fun secondsFrom(start: LocalTime, end: LocalTime) = Math.floorMod(end.toSecondOfDay() - start.toSecondOfDay(), day)
    val left = secondsFrom(now, next)
    val sincePrevious = prayers.mapNotNull { it.shownTime }.filter { it != next }.minOfOrNull { secondsFrom(it, now) } ?: 0
    return PrayerWait((left + 59) / 60, sincePrevious.toFloat() / (sincePrevious + left).coerceAtLeast(1))
}

fun prayerLabel(key: String, isBangla: Boolean): String = when (key) {
    "FAJR" -> uiText(isBangla, "Fajr", "ফজর")
    "DHUHR" -> uiText(isBangla, "Dhuhr", "যোহর")
    "JUMUAH" -> uiText(isBangla, "Jumu'ah", "জুমা")
    "ASR" -> uiText(isBangla, "Asr", "আসর")
    "MAGHRIB" -> uiText(isBangla, "Maghrib", "মাগরিব")
    "ISHA" -> uiText(isBangla, "Isha", "এশা")
    else -> key
}

/** Named when shown, not when saved, so it follows the current language. */
fun sessionLabel(session: AutomationSessionEntity, isBangla: Boolean): String =
    if (session.sourceType == "MANUAL") uiText(isBangla, "Started by you", "আপনি চালু করেছেন")
    else prayerLabel(session.sourceLabel, isBangla)

/** Fixes a mistaken AM/PM choice: Fajr is always in the morning, daytime prayers never are. */
fun correctHalfOfDay(prayerKey: String, picked: LocalTime): LocalTime = when (prayerKey) {
    "FAJR" -> if (picked.hour >= 12) picked.minusHours(12) else picked
    "DHUHR", "JUMUAH", "ASR", "MAGHRIB" -> if (picked.hour < 11) picked.plusHours(12) else picked
    // Isha can fall just after midnight far from the equator.
    "ISHA" -> if (picked.hour in 4..11) picked.plusHours(12) else picked
    else -> picked
}
