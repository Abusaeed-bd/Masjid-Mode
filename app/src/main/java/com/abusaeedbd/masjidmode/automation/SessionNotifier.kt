package com.abusaeedbd.masjidmode.automation

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.abusaeedbd.masjidmode.MainActivity
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import com.abusaeedbd.masjidmode.ui.prayerLabel
import com.abusaeedbd.masjidmode.ui.uiText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.first

/** Shows why the phone is quiet, when sound returns, and a button to restore it immediately. */
class SessionNotifier(
    context: Context,
    private val sessions: SessionRepository,
    private val settings: SettingsDataStore
) : SessionNotices {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(NotificationManager::class.java)

    fun canNotify(): Boolean = manager.areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 ||
            appContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    override suspend fun sessionsChanged() {
        val active = sessions.activeSessionSnapshot()
        if (active.isEmpty()) {
            manager.cancel(SESSION_ID)
            manager.cancel(PROBLEM_ID)
            return
        }
        val bangla = isBangla()
        val end = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(active.maxOf { it.expiresAtEpochMillis }))
        val endAll = PendingIntent.getBroadcast(
            appContext,
            1,
            Intent(appContext, RestoreSessionReceiver::class.java).setAction(RestoreSessionReceiver.ACTION_END_ALL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        post(
            SESSION_ID,
            builder(SESSION_CHANNEL, bangla)
                .setContentTitle(uiText(bangla, "Your phone is quiet for prayer", "নামাজের জন্য ফোন নীরব আছে"))
                .setContentText(uiText(bangla, "Sound returns at $end", "$end-এ আগের সাউন্ড ফিরবে"))
                .setOngoing(true)
                .setSilent(true)
                .addAction(0, uiText(bangla, "Restore sound now", "এখনই সাউন্ড ফেরান"), endAll)
        )
    }

    override suspend fun problem(error: Throwable) {
        val bangla = isBangla()
        val text = automationProblemText(error, bangla)
        post(
            PROBLEM_ID,
            builder(PROBLEM_CHANNEL, bangla)
                .setContentTitle(uiText(bangla, "Masjid Mode needs attention", "Masjid Mode-এ সমস্যা হয়েছে"))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
        )
    }

    override suspend fun missed(prayerName: String) {
        val bangla = isBangla()
        val prayer = prayerLabel(prayerName, bangla)
        val text = uiText(
            bangla,
            "The phone was off, or battery saving stopped the app. Open the app and check the setup.",
            "ফোন বন্ধ ছিল, অথবা ব্যাটারি সেভার অ্যাপটি থামিয়ে দিয়েছিল। অ্যাপ খুলে সেটআপ দেখে নিন।"
        )
        post(
            MISSED_ID,
            builder(PROBLEM_CHANNEL, bangla)
                .setContentTitle(uiText(bangla, "Your phone did not go quiet for $prayer", "$prayer নামাজে ফোন নীরব হয়নি"))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
        )
    }

    /** No sound and no vibration, even while the phone is loud. */
    suspend fun reminder(reminder: PrayerReminder) {
        val prefs = settings.settings.first()
        val bangla = prefs.language == "bn"
        post(
            REMINDER_ID,
            builder(REMINDER_CHANNEL, bangla)
                .setSmallIcon(R.drawable.ic_prayer)
                .setContentTitle(reminderTitle(reminder.prayerName, bangla))
                .setContentText(reminderText(reminder, ZoneId.of(prefs.timezoneId), bangla))
                .setSilent(true)
                .setAutoCancel(true)
                .setTimeoutAfter((reminder.until - System.currentTimeMillis()).coerceAtLeast(60_000L))
        )
    }

    private suspend fun isBangla() = settings.settings.first().language == "bn"

    private fun builder(channel: String, bangla: Boolean): NotificationCompat.Builder {
        manager.createNotificationChannel(
            NotificationChannel(SESSION_CHANNEL, uiText(bangla, "Quiet session", "নীরব সেশন"), NotificationManager.IMPORTANCE_LOW)
        )
        manager.createNotificationChannel(
            NotificationChannel(PROBLEM_CHANNEL, uiText(bangla, "Problems", "সমস্যা"), NotificationManager.IMPORTANCE_HIGH)
        )
        manager.createNotificationChannel(
            NotificationChannel(REMINDER_CHANNEL, uiText(bangla, "Prepare for prayer", "নামাজের প্রস্তুতি"), NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            appContext, 0, Intent(appContext, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(appContext, channel)
            .setSmallIcon(R.drawable.ic_stat_quiet)
            .setContentIntent(open)
    }

    @SuppressLint("MissingPermission")
    private fun post(id: Int, builder: NotificationCompat.Builder) {
        if (canNotify()) manager.notify(id, builder.build())
    }

    companion object {
        private const val SESSION_CHANNEL = "quiet_session"
        private const val PROBLEM_CHANNEL = "problems"
        private const val SESSION_ID = 1
        private const val PROBLEM_ID = 2
        private const val MISSED_ID = 3
        private const val REMINDER_CHANNEL = "prayer_reminder"
        private const val REMINDER_ID = 4
    }
}

fun automationProblemText(error: Throwable, bangla: Boolean): String =
    when (error) {
        is NotificationPolicyAccessRequiredException ->
            uiText(bangla, "Silent-mode access is off. Open the app and allow it.", "সাইলেন্ট মোডের অনুমতি বন্ধ। অ্যাপ খুলে অনুমতি দিন।")
        is ExactAlarmPermissionRequiredException ->
            uiText(bangla, "Alarm access is off. Open the app and allow it.", "অ্যালার্মের অনুমতি বন্ধ। অ্যাপ খুলে অনুমতি দিন।")
        else -> uiText(bangla, "Could not change the sound mode. Check your phone's sound.", "সাউন্ড মোড বদলানো যায়নি। ফোনের সাউন্ড দেখে নিন।")
    }
