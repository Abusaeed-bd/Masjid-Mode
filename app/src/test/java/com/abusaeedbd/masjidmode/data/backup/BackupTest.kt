package com.abusaeedbd.masjidmode.data.backup

import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupTest {
    private val backup = Backup(
        LocalDate.of(2026, 12, 29),
        mapOf("language" to "bn", "latitude" to 24.5, "khatam_juz" to 3, "dark_theme" to true),
        listOf(
            PrayerScheduleEntity(prayerName = "FAJR", jamaatTime = "06:10", triggerBasis = "JAMAAT_TIME", offsetMinutes = 5, updatedAtEpochMillis = 0),
            PrayerScheduleEntity(prayerName = "ASR", waqtTime = "15:50", sourceType = "MANUAL", isEnabled = false, updatedAtEpochMillis = 0)
        ),
        listOf(MosqueEntity(name = "বায়তুল আমান", latitude = 24.5, longitude = 88.25, qrCodeId = "abc", createdAtEpochMillis = 0))
    )

    @Test
    fun everythingSurvivesTheFile() {
        val read = Backup.parse(backup.toJson())
        assertEquals(backup.date, read.date)
        assertEquals(backup.settings, read.settings)
        assertEquals(backup.prayers, read.prayers.map { it.copy(updatedAtEpochMillis = 0) })
        assertEquals(backup.mosques, read.mosques.map { it.copy(createdAtEpochMillis = 0) })
    }

    @Test
    fun brokenOrForeignFilesAreRefused() {
        val json = backup.toJson()
        listOf(
            "hello",
            "{}",
            json.replace("masjid-mode", "other-app"),
            json.replace("06:10", "26:10"),
            json.replace("FAJR", "LUNCH"),
            json.replace("88.25", "888.25"),
            json.dropLast(20)
        ).forEach { text -> assertThrows(Exception::class.java) { Backup.parse(text) } }
    }
}
