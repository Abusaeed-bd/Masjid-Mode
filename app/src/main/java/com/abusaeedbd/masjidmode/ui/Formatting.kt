package com.abusaeedbd.masjidmode.ui

import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

fun uiText(isBangla: Boolean, english: String, bangla: String): String = if (isBangla) bangla else english

/** Shows Latin digits as Bangla digits when the app is in Bangla. */
fun String.localDigits(isBangla: Boolean): String =
    if (!isBangla) this else map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("")

fun Int.localDigits(isBangla: Boolean): String = toString().localDigits(isBangla)

/** 6:10 or ৬:১০, without the part of day. */
fun shortClock(time: LocalTime, isBangla: Boolean): String =
    time.format(DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH)).localDigits(isBangla)

fun partOfDay(time: LocalTime, isBangla: Boolean): String =
    if (!isBangla) {
        if (time.hour < 12) "AM" else "PM"
    } else {
        when (time.hour) {
            in 3..6 -> "ভোর"
            in 7..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..16 -> "বিকাল"
            in 17..18 -> "সন্ধ্যা"
            else -> "রাত"
        }
    }

/** 6:10 AM or ভোর ৬:১০. */
fun clock(time: LocalTime, isBangla: Boolean): String =
    if (isBangla) "${partOfDay(time, true)} ${shortClock(time, true)}"
    else "${shortClock(time, false)} ${partOfDay(time, false)}"

fun minutesText(minutes: Int, isBangla: Boolean): String =
    uiText(isBangla, "$minutes min", "${minutes.localDigits(true)} মিনিট")

/** 45 min, 1 h or 1 h 30 min. */
fun durationText(minutes: Int, isBangla: Boolean): String {
    val hours = minutes / 60
    val rest = minutes % 60
    if (hours == 0) return minutesText(minutes, isBangla)
    val hoursText = uiText(isBangla, "$hours h", "${hours.localDigits(true)} ঘণ্টা")
    return if (rest == 0) hoursText else hoursText + " " + minutesText(rest, isBangla)
}

private val banglaWeekdays = listOf("সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার", "রবিবার")
private val banglaWeekdaysShort = listOf("সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি", "রবি")
private val banglaMonths = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)
private val banglaHijriMonths = listOf(
    "মহররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি",
    "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ"
)
private val englishHijriMonths = listOf(
    "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
    "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhul Qadah", "Dhul Hijjah"
)

fun weekdayShort(date: LocalDate, isBangla: Boolean): String =
    if (isBangla) banglaWeekdaysShort[date.dayOfWeek.value - 1]
    else date.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))

fun gregorianDate(date: LocalDate, isBangla: Boolean): String =
    if (isBangla) {
        "${banglaWeekdays[date.dayOfWeek.value - 1]}, ${date.dayOfMonth.localDigits(true)} ${banglaMonths[date.monthValue - 1]}"
    } else {
        date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH))
    }

fun hijriDate(date: LocalDate, adjustmentDays: Int, isBangla: Boolean): String {
    val hijri = HijrahDate.from(date.plusDays(adjustmentDays.toLong()))
    val month = hijri.get(ChronoField.MONTH_OF_YEAR) - 1
    val name = if (isBangla) banglaHijriMonths[month] else englishHijriMonths[month]
    return "${hijri.get(ChronoField.DAY_OF_MONTH)} $name ${hijri.get(ChronoField.YEAR)}".localDigits(isBangla)
}
