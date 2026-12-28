package com.abusaeedbd.masjidmode.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

class AutomationAlarmScheduler(context: Context) : RestoreAlarms {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    override fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /**
     * Sets an exact alarm plus an inexact backup. Android cancels exact alarms when the user revokes
     * that permission; the backup survives, so the phone is not left silent.
     */
    override fun scheduleRestore(sessionId: Long, expiresAtEpochMillis: Long) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            expiresAtEpochMillis + BACKUP_DELAY_MILLIS,
            pendingIntent(sessionId, backup = true)
        )
        if (!canScheduleExactAlarms()) return
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                expiresAtEpochMillis,
                pendingIntent(sessionId, backup = false)
            )
        } catch (_: SecurityException) {
            // Permission was revoked in between; the backup alarm still restores the sound.
        }
    }

    override fun cancelRestore(sessionId: Long) {
        alarmManager.cancel(pendingIntent(sessionId, backup = false))
        alarmManager.cancel(pendingIntent(sessionId, backup = true))
    }

    private fun pendingIntent(sessionId: Long, backup: Boolean): PendingIntent {
        val intent = Intent(appContext, RestoreSessionReceiver::class.java)
            .setAction(ACTION_RESTORE_SESSION)
            .setData(Uri.parse("masjidmode://restore/$sessionId/$backup"))
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(appContext, 0, intent, flags)
    }

    companion object {
        const val ACTION_RESTORE_SESSION = "com.abusaeedbd.masjidmode.action.RESTORE_SESSION"
        private const val BACKUP_DELAY_MILLIS = 60_000L
    }
}
