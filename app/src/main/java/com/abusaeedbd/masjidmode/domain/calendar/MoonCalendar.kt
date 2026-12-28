package com.abusaeedbd.masjidmode.domain.calendar

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A day in the Hijri or Bangla calendar. Months count from 1. */
data class CalendarDay(val day: Int, val month: Int, val year: Int)

data class RamadanMonth(
    val hijriYear: Int,
    val first: LocalDate,
    val length: Int,
    /** False until the user says whether the moon gave 29 or 30 fasts. */
    val lengthConfirmed: Boolean
) {
    val eid: LocalDate get() = first.plusDays(length.toLong())

    operator fun contains(date: LocalDate): Boolean = date >= first && date < eid

    fun fastNumber(date: LocalDate): Int? =
        if (date in this) (date.toEpochDay() - first.toEpochDay()).toInt() + 1 else null

    /**
     * Tarawih is prayed on the evening before each fast. The evening of the 29th may be the eve of Eid,
     * so it only counts once the user has confirmed a thirtieth fast.
     */
    fun isTarawihNight(evening: LocalDate): Boolean {
        val next = fastNumber(evening.plusDays(1)) ?: return false
        return next < 30 || lengthConfirmed
    }
}

/**
 * The Hijri calendar as sighted locally: the Umm al-Qura calendar moved by [adjustmentDays].
 * An unconfirmed Ramadan is taken as 30 days, so a possible last Sehri is never missed.
 */
data class MoonCalendar(
    val adjustmentDays: Int,
    val confirmedYear: Int? = null,
    val confirmedLength: Int? = null
) {
    fun ramadan(hijriYear: Int): RamadanMonth {
        val confirmed = confirmedLength?.takeIf { confirmedYear == hijriYear }
        return RamadanMonth(
            hijriYear,
            LocalDate.from(HijrahDate.of(hijriYear, 9, 1)).minusDays(adjustmentDays.toLong()),
            confirmed ?: 30,
            confirmed != null
        )
    }

    /** The running Ramadan, kept through Eid day, or else the next one. */
    fun ramadanNear(date: LocalDate): RamadanMonth {
        val thisYear = ramadan(calculated(date).year)
        return if (date <= thisYear.eid) thisYear else ramadan(thisYear.hijriYear + 1)
    }

    fun dayOf(date: LocalDate): CalendarDay {
        val plain = calculated(date)
        val ramadan = ramadan(plain.year)
        ramadan.fastNumber(date)?.let { return CalendarDay(it, 9, plain.year) }
        if (date < ramadan.eid) return plain
        // Later months follow the real length of Ramadan, not the calculated one.
        val calculatedLength = HijrahDate.of(plain.year, 9, 1).lengthOfMonth()
        return calculated(date.plusDays((calculatedLength - ramadan.length).toLong()))
    }

    private fun calculated(date: LocalDate): CalendarDay {
        val hijri = HijrahDate.from(date.plusDays(adjustmentDays.toLong()))
        return CalendarDay(
            hijri.get(ChronoField.DAY_OF_MONTH),
            hijri.get(ChronoField.MONTH_OF_YEAR),
            hijri.get(ChronoField.YEAR)
        )
    }

    companion object {
        /** Bangladesh usually sights the moon a day after the Umm al-Qura calendar, as for Rajab 1448. */
        fun defaultAdjustment(timezoneId: String): Int = if (timezoneId == "Asia/Dhaka") -1 else 0
    }
}

/** First Gregorian day of each Bangla month, Boishakh to Choitro, in the calendar Bangladesh has used since 2019. */
private val banglaMonthStarts = listOf(
    4 to 14, 5 to 15, 6 to 15, 7 to 16, 8 to 16, 9 to 16, 10 to 17, 11 to 16, 12 to 16, 1 to 15, 2 to 14, 3 to 15
)

fun banglaDayOf(date: LocalDate): CalendarDay {
    val (start, month) = banglaMonthStarts
        .mapIndexed { index, (month, day) ->
            val thisYear = LocalDate.of(date.year, month, day)
            (if (thisYear <= date) thisYear else thisYear.minusYears(1)) to index + 1
        }
        .maxBy { it.first }
    val newYear = LocalDate.of(date.year, 4, 14)
    return CalendarDay(
        (date.toEpochDay() - start.toEpochDay()).toInt() + 1,
        month,
        if (date >= newYear) date.year - 593 else date.year - 594
    )
}
