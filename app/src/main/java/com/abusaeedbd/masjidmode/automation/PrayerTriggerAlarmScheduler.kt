package com.abusaeedbd.masjidmode.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import java.time.LocalDate

class PrayerTriggerAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    fun exactAlarmSettingsIntent(): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${appContext.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

    fun schedule(
        date: LocalDate,
        prayerName: String,
        triggerAtEpochMillis: Long,
        durationMinutes: Int,
        soundProfile: String,
        triggerBasis: String
    ): Boolean {
        if (!canScheduleExactAlarms()) return false
        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtEpochMillis,
                pendingIntent(date, prayerName, durationMinutes, soundProfile, triggerBasis)
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancel(date: LocalDate, prayerName: String) {
        val intent = triggerIntent(date, prayerName, 30, "SILENT", "WAQT_START")
        val pending = PendingIntent.getBroadcast(
            appContext,
            requestCode(date, prayerName),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pending)
        pending.cancel()
    }

    fun cancelRange(startDate: LocalDate, days: Int = 4) {
        for (offset in -1 until days) {
            val date = startDate.plusDays(offset.toLong())
            PrayerScheduleRepository.PRAYERS.forEach { cancel(date, it) }
        }
    }

    private fun pendingIntent(
        date: LocalDate,
        prayerName: String,
        durationMinutes: Int,
        soundProfile: String,
        triggerBasis: String
    ): PendingIntent {
        val intent = triggerIntent(date, prayerName, durationMinutes, soundProfile, triggerBasis)
        return PendingIntent.getBroadcast(
            appContext,
            requestCode(date, prayerName),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun triggerIntent(
        date: LocalDate,
        prayerName: String,
        durationMinutes: Int,
        soundProfile: String,
        triggerBasis: String
    ) = Intent(appContext, PrayerTriggerReceiver::class.java).apply {
        action = ACTION_PRAYER_TRIGGER
        data = Uri.parse("masjidmode://prayer/$date/$prayerName")
        putExtra(EXTRA_DATE, date.toString())
        putExtra(EXTRA_PRAYER_NAME, prayerName)
        putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
        putExtra(EXTRA_SOUND_PROFILE, soundProfile)
        putExtra(EXTRA_TRIGGER_BASIS, triggerBasis)
    }

    private fun requestCode(date: LocalDate, prayerName: String): Int =
        "${date}:$prayerName".hashCode()

    companion object {
        const val ACTION_PRAYER_TRIGGER = "com.abusaeedbd.masjidmode.action.PRAYER_TRIGGER"
        const val EXTRA_DATE = "extra_prayer_date"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_SOUND_PROFILE = "extra_sound_profile"
        const val EXTRA_TRIGGER_BASIS = "extra_trigger_basis"
    }
}
