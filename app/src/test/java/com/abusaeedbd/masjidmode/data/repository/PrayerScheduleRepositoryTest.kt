package com.abusaeedbd.masjidmode.data.repository

import com.abusaeedbd.masjidmode.FakeScheduleDao
import com.abusaeedbd.masjidmode.domain.prayer.DailyPrayerTimes
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrayerScheduleRepositoryTest {
    private val repository = PrayerScheduleRepository(FakeScheduleDao())
    private val monday = LocalDate.of(2026, 12, 28)
    private val friday = LocalDate.of(2027, 1, 1)

    private suspend fun calculate(date: LocalDate, dhuhr: LocalTime = LocalTime.of(12, 1)) =
        repository.saveCalculatedTimes(
            DailyPrayerTimes(
                date, "Asia/Dhaka", LocalTime.of(5, 19), LocalTime.of(6, 39), dhuhr,
                LocalTime.of(15, 44), LocalTime.of(17, 20), LocalTime.of(18, 41)
            )
        )

    private suspend fun row(date: LocalDate, name: String) =
        repository.observeForDate(date).first().first { it.prayerName == name }

    @Test
    fun jamaatTimeIsKeptOnFollowingDays() = runBlocking<Unit> {
        repository.ensureDefaultSchedules()
        for (day in 0..2L) calculate(monday.plusDays(day))
        repository.saveRecurring(row(monday, "DHUHR").copy(jamaatTime = "13:30"))
        for (day in 0..10L) {
            val date = monday.plusDays(day)
            calculate(date)
            assertEquals("13:30", row(date, "DHUHR").jamaatTime)
            assertEquals("12:01", row(date, "DHUHR").waqtTime)
        }
    }

    @Test
    fun jumuahReplacesDhuhrOnlyOnFriday() = runBlocking<Unit> {
        repository.ensureDefaultSchedules()
        assertEquals(
            listOf("FAJR", "JUMUAH", "ASR", "MAGHRIB", "ISHA"),
            repository.effectiveSchedules(friday).map { it.prayerName }
        )
        assertEquals(
            listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"),
            repository.effectiveSchedules(monday).map { it.prayerName }
        )
    }

    @Test
    fun manualWaqtStaysUntilItIsCleared() = runBlocking<Unit> {
        repository.ensureDefaultSchedules()
        calculate(monday)
        repository.saveRecurring(row(monday, "ASR").copy(waqtTime = "16:00", sourceType = "MANUAL"))
        calculate(monday)
        assertEquals("16:00", row(monday, "ASR").waqtTime)
        repository.saveRecurring(row(monday, "ASR").copy(waqtTime = null, sourceType = "AUTOMATIC"))
        assertNull(row(monday, "ASR").waqtTime)
        calculate(monday)
        assertEquals("15:44", row(monday, "ASR").waqtTime)
    }

    @Test
    fun recalculationUpdatesTheDay() = runBlocking<Unit> {
        repository.ensureDefaultSchedules()
        calculate(monday)
        calculate(monday, LocalTime.of(12, 5))
        assertEquals("12:05", row(monday, "DHUHR").waqtTime)
    }
}
