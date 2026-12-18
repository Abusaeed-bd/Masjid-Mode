package com.abusaeedbd.masjidmode.service.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.abusaeedbd.masjidmode.domain.model.PrayerSchedule
import com.abusaeedbd.masjidmode.domain.usecase.PrayerTriggerResolver
import com.abusaeedbd.masjidmode.receiver.PrayerActivationReceiver
import java.time.Instant

enum class PrayerAlarmResult { SCHEDULED_EXACT, SCHEDULED_INEXACT, PAST_TRIGGER, MISSING_TRIGGER, DISABLED }

class PrayerAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(schedule: PrayerSchedule, now: Instant = Instant.now()): PrayerAlarmResult {
        if (!schedule.isEnabled) return PrayerAlarmResult.DISABLED
        val trigger = runCatching { PrayerTriggerResolver.resolve(schedule) }.getOrNull()
            ?: return PrayerAlarmResult.MISSING_TRIGGER
        if (!trigger.isAfter(now)) {
            cancel(schedule.id)
            return PrayerAlarmResult.PAST_TRIGGER
        }

        val operation = pendingIntent(schedule.id, schedule.date.toString())
        val triggerMillis = trigger.toEpochMilli()
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
                PrayerAlarmResult.SCHEDULED_EXACT
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
                PrayerAlarmResult.SCHEDULED_INEXACT
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
            PrayerAlarmResult.SCHEDULED_INEXACT
        }
    }

    fun cancel(scheduleId: String) {
        alarmManager.cancel(pendingIntent(scheduleId, null))
    }

    private fun pendingIntent(scheduleId: String, date: String?): PendingIntent {
        val intent = Intent(appContext, PrayerActivationReceiver::class.java)
            .setAction(ACTION_ACTIVATE_PRAYER)
            .setData(Uri.parse("masjidmode://prayer/" + scheduleId))
            .putExtra(EXTRA_SCHEDULE_ID, scheduleId)
        if (date != null) intent.putExtra(EXTRA_SCHEDULE_DATE, date)
        return PendingIntent.getBroadcast(
            appContext,
            scheduleId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_ACTIVATE_PRAYER = "com.abusaeedbd.masjidmode.action.ACTIVATE_PRAYER"
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        const val EXTRA_SCHEDULE_DATE = "extra_schedule_date"
    }
}
