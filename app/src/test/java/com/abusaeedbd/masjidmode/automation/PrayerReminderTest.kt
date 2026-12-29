package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrayerReminderTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private val day = LocalDate.of(2026, 12, 30)
    private val dhuhr = PrayerScheduleEntity(
        prayerName = "DHUHR", waqtTime = "12:01", jamaatTime = "13:30", triggerBasis = "JAMAAT_TIME", offsetMinutes = 5
    )
    private val maghrib = PrayerScheduleEntity(prayerName = "MAGHRIB", waqtTime = "17:28", triggerBasis = "WAQT_START", offsetMinutes = 0)

    private fun reminder(row: PrayerScheduleEntity, on: Boolean = true) = PrayerReminder.of(row, day, zone, on)!!
    private fun time(millis: Long) = LocalTime.from(Instant.ofEpochMilli(millis).atZone(zone))

    @Test
    fun movesWithTheJamaatTime() {
        assertEquals(LocalTime.of(13, 15), time(reminder(dhuhr).remindAt))
        assertEquals(LocalTime.of(13, 30), time(reminder(dhuhr.copy(jamaatTime = "13:45")).remindAt))
        assertEquals(LocalTime.of(13, 30), time(reminder(dhuhr).until))
        assertNull(PrayerReminder.of(dhuhr.copy(jamaatTime = null), day, zone, true))
    }

    @Test
    fun maghribIsAnnouncedWhenItBegins() {
        assertEquals(LocalTime.of(17, 28), time(reminder(maghrib).remindAt))
        assertEquals("ওয়াক্ত শুরু হয়েছে · ফোন নীরব থাকবে", reminderText(reminder(maghrib), zone, true))
    }

    @Test
    fun saysWhenThePhoneGoesQuiet() {
        assertEquals("যোহরের নামাজের প্রস্তুতি গ্রহণ করুন", reminderTitle("DHUHR", true))
        assertEquals("জামাত ১:৩০ · ১:২৫-এ ফোন নীরব হবে", reminderText(reminder(dhuhr), zone, true))
        assertEquals("Jamaat 1:30 · quiet from 1:25", reminderText(reminder(dhuhr), zone, false))
        // Automation off, or this prayer off: no promise about the sound.
        assertEquals("জামাত ১:৩০", reminderText(reminder(dhuhr, on = false), zone, true))
        assertEquals("জামাত ১:৩০", reminderText(reminder(dhuhr.copy(isEnabled = false)), zone, true))
    }
}
