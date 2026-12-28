package com.abusaeedbd.masjidmode.ui

import com.abusaeedbd.masjidmode.domain.calendar.CalendarDay
import com.abusaeedbd.masjidmode.domain.calendar.MoonCalendar
import com.abusaeedbd.masjidmode.domain.calendar.banglaDayOf
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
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

private val bongabdoMonths = listOf(
    "বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন", "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র"
)
private val englishBongabdoMonths = listOf(
    "Boishakh", "Joishtho", "Asharh", "Srabon", "Bhadro", "Ashwin", "Kartik", "Ogrohayon", "Poush", "Magh", "Falgun", "Choitro"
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

fun weekday(date: LocalDate, isBangla: Boolean): String =
    if (isBangla) banglaWeekdays[date.dayOfWeek.value - 1]
    else date.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH))

/** 9 Feb or ৯ ফেব্রুয়ারি. */
fun shortDate(date: LocalDate, isBangla: Boolean): String =
    if (isBangla) "${date.dayOfMonth.localDigits(true)} ${banglaMonths[date.monthValue - 1]}"
    else date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))

fun fullDate(date: LocalDate, isBangla: Boolean): String =
    if (isBangla) "${shortDate(date, true)} ${date.year.localDigits(true)}"
    else date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))

fun monthTitle(month: YearMonth, isBangla: Boolean): String =
    if (isBangla) "${banglaMonths[month.monthValue - 1]} ${month.year.localDigits(true)}"
    else month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

private fun hijriMonthName(month: Int, isBangla: Boolean) = (if (isBangla) banglaHijriMonths else englishHijriMonths)[month - 1]
private fun banglaMonthName(month: Int, isBangla: Boolean) = (if (isBangla) bongabdoMonths else englishBongabdoMonths)[month - 1]

fun hijriDate(date: LocalDate, moon: MoonCalendar, isBangla: Boolean): String =
    moon.dayOf(date).let { "${it.day} ${hijriMonthName(it.month, isBangla)} ${it.year}".localDigits(isBangla) }

fun banglaDate(date: LocalDate, isBangla: Boolean): String =
    banglaDayOf(date).let { "${it.day} ${banglaMonthName(it.month, isBangla)} ${it.year}".localDigits(isBangla) }

/** The Hijri months inside a Gregorian month, such as Rajab – Shaban 1448. */
fun hijriMonths(month: YearMonth, moon: MoonCalendar, isBangla: Boolean): String =
    monthSpan(month, isBangla, moon::dayOf) { hijriMonthName(it, isBangla) }

fun banglaMonths(month: YearMonth, isBangla: Boolean): String =
    monthSpan(month, isBangla, ::banglaDayOf) { banglaMonthName(it, isBangla) }

private fun monthSpan(month: YearMonth, isBangla: Boolean, dayOf: (LocalDate) -> CalendarDay, name: (Int) -> String): String {
    val months = (1..month.lengthOfMonth()).map { dayOf(month.atDay(it)) }.distinctBy { it.year to it.month }
    val oneYear = months.first().year == months.last().year
    return if (oneYear) months.joinToString(" – ") { name(it.month) } + " " + months.first().year.localDigits(isBangla)
    else months.joinToString(" – ") { name(it.month) + " " + it.year.localDigits(isBangla) }
}

/** Arabic-Indic digits, for the Hijri day in the calendar. */
fun Int.arabicDigits(): String = toString().map { '\u0660' + (it - '0') }.joinToString("")

/** Special days. A night belongs to the evening of the day it is listed on. */
fun calendarEvents(date: LocalDate, moon: MoonCalendar, isBangla: Boolean): List<String> {
    val hijri = moon.dayOf(date)
    val bangla = banglaDayOf(date)
    return listOfNotNull(
        when (hijri.month to hijri.day) {
            1 to 1 -> uiText(isBangla, "Hijri new year", "হিজরি নববর্ষ")
            1 to 10 -> uiText(isBangla, "Ashura", "আশুরা")
            3 to 12 -> uiText(isBangla, "Eid-e-Miladunnabi", "ঈদে মিলাদুন্নবী")
            7 to 26 -> uiText(isBangla, "Shab-e-Meraj, at night", "শবে মেরাজ, দিবাগত রাত")
            8 to 14 -> uiText(isBangla, "Shab-e-Barat, at night", "শবে বরাত, দিবাগত রাত")
            9 to 1 -> uiText(isBangla, "First day of Ramadan", "প্রথম রোজা")
            9 to 26 -> uiText(isBangla, "Shab-e-Qadr, at night", "শবে কদর, দিবাগত রাত")
            10 to 1 -> uiText(isBangla, "Eid-ul-Fitr", "ঈদুল ফিতর")
            12 to 9 -> uiText(isBangla, "Day of Arafah", "আরাফার দিন")
            12 to 10 -> uiText(isBangla, "Eid-ul-Adha", "ঈদুল আজহা")
            else -> null
        },
        if (bangla.month == 1 && bangla.day == 1) uiText(isBangla, "Bangla new year", "পহেলা বৈশাখ") else null
    )
}
