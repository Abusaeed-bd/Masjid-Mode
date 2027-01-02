package com.abusaeedbd.masjidmode.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.ui.shortClock
import com.abusaeedbd.masjidmode.ui.uiText
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** A silent notice to get ready: 15 minutes before Jamaat, or at the start of a prayer that follows its Waqt. */
data class PrayerReminder(
    val date: LocalDate,
    val prayerName: String,
    val remindAt: Long,
    /** Null when the prayer follows its Waqt instead of a Jamaat time. */
    val jamaatAt: Long?,
    /** When the phone goes quiet, or null when it will not. */
    val quietAt: Long?
) {
    /** The notice has no use after this and removes itself. */
    val until: Long get() = jamaatAt ?: (remindAt + LEAD_MINUTES * 60_000L)

    companion object {
        const val LEAD_MINUTES = 15

        /** Always worked out from the current Jamaat time, so it moves with it. Null when that time is missing. */
        fun of(row: PrayerScheduleEntity, date: LocalDate, zone: ZoneId, automationOn: Boolean): PrayerReminder? {
            fun at(minutesBefore: Int) = PrayerTriggerTimeResolver.resolve(
                date, row.waqtTime, row.jamaatTime, row.triggerBasis, minutesBefore, zone
            )
            val start = at(0) ?: return null
            val followsJamaat = row.triggerBasis == "JAMAAT_TIME"
            return PrayerReminder(
                date,
                row.prayerName,
                if (followsJamaat) start - LEAD_MINUTES * 60_000L else start,
                start.takeIf { followsJamaat },
                if (automationOn && row.isEnabled) at(row.offsetMinutes) else null
            )
        }
    }
}

fun reminderTitle(prayerName: String, bangla: Boolean): String = when (prayerName) {
    "FAJR" -> uiText(bangla, "Prepare for Fajr", "ফজরের নামাজের প্রস্তুতি গ্রহণ করুন")
    "DHUHR" -> uiText(bangla, "Prepare for Dhuhr", "যোহরের নামাজের প্রস্তুতি গ্রহণ করুন")
    "JUMUAH" -> uiText(bangla, "Prepare for Jumu'ah", "জুমার নামাজের প্রস্তুতি গ্রহণ করুন")
    "ASR" -> uiText(bangla, "Prepare for Asr", "আসরের নামাজের প্রস্তুতি গ্রহণ করুন")
    "MAGHRIB" -> uiText(bangla, "Prepare for Maghrib", "মাগরিবের নামাজের প্রস্তুতি গ্রহণ করুন")
    else -> uiText(bangla, "Prepare for Isha", "এশার নামাজের প্রস্তুতি গ্রহণ করুন")
}

fun reminderText(reminder: PrayerReminder, zone: ZoneId, bangla: Boolean): String {
    fun time(millis: Long): String = shortClock(LocalTime.from(Instant.ofEpochMilli(millis).atZone(zone)), bangla)
    val start = reminder.jamaatAt?.let { uiText(bangla, "Jamaat ${time(it)}", "জামাত ${time(it)}") }
        ?: uiText(bangla, "The time has begun", "ওয়াক্ত শুরু হয়েছে")
    val quiet = when {
        reminder.quietAt == null -> null
        reminder.quietAt <= reminder.remindAt -> uiText(bangla, "your phone is quiet", "ফোন নীরব থাকবে")
        else -> uiText(bangla, "quiet from ${time(reminder.quietAt)}", "${time(reminder.quietAt)}-এ ফোন নীরব হবে")
    }
    return listOfNotNull(start, quiet).joinToString(" · ")
}

class PrayerReminderAlarms(context: Context, private val canScheduleExact: () -> Boolean) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun schedule(reminder: PrayerReminder) {
        val pending = PendingIntent.getBroadcast(
            appContext, 0,
            intent(reminder.date, reminder.prayerName)
                .putExtra(EXTRA_REMIND_AT, reminder.remindAt)
                .putExtra(EXTRA_JAMAAT_AT, reminder.jamaatAt ?: NONE)
                .putExtra(EXTRA_QUIET_AT, reminder.quietAt ?: NONE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Before Android 12 a sleeping phone lets an app wake it only once in nine minutes, and going quiet matters more.
        val tooClose = Build.VERSION.SDK_INT < 31 && reminder.quietAt != null && reminder.quietAt - reminder.remindAt < 10 * 60_000L
        try {
            if (tooClose) alarmManager.setExact(AlarmManager.RTC_WAKEUP, reminder.remindAt, pending)
            else if (canScheduleExact()) alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.remindAt, pending)
            else alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.remindAt, pending)
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.remindAt, pending)
        }
    }

    fun cancelRange(start: LocalDate, days: Int) {
        for (offset in -1 until days) PrayerScheduleRepository.PRAYERS.forEach { prayer ->
            PendingIntent.getBroadcast(
                appContext, 0, intent(start.plusDays(offset.toLong()), prayer),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )?.let {
                alarmManager.cancel(it)
                it.cancel()
            }
        }
    }

    /** The address tells the alarms apart; extras do not count for that. */
    private fun intent(date: LocalDate, prayerName: String) =
        Intent(appContext, PrayerReminderReceiver::class.java)
            .setAction(ACTION)
            .setData(Uri.parse("masjidmode://reminder/$date/$prayerName"))

    companion object {
        const val ACTION = "com.abusaeedbd.masjidmode.action.PRAYER_REMINDER"
        private const val EXTRA_REMIND_AT = "remind_at"
        private const val EXTRA_JAMAAT_AT = "jamaat_at"
        private const val EXTRA_QUIET_AT = "quiet_at"
        private const val NONE = -1L

        fun read(intent: Intent): PrayerReminder? {
            val (date, prayer) = intent.data?.pathSegments?.takeIf { it.size == 2 } ?: return null
            return PrayerReminder(
                LocalDate.parse(date),
                prayer,
                intent.getLongExtra(EXTRA_REMIND_AT, 0),
                intent.getLongExtra(EXTRA_JAMAAT_AT, NONE).takeIf { it != NONE },
                intent.getLongExtra(EXTRA_QUIET_AT, NONE).takeIf { it != NONE }
            )
        }
    }
}

class PrayerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PrayerReminderAlarms.ACTION) return
        val reminder = PrayerReminderAlarms.read(intent) ?: return
        runAsync(context) { container ->
            // Android may deliver an alarm late; after the Jamaat has begun it would only confuse.
            if (System.currentTimeMillis() < reminder.until) container.sessionNotifier.reminder(reminder)
            // With the automation off nothing else plans the coming days.
            container.prayerAutomationPlanner.rebuildNextDays()
            container.mosqueDetection.check(quietIfInside = (reminder.quietAt ?: Long.MAX_VALUE) > System.currentTimeMillis())
        }
    }
}
