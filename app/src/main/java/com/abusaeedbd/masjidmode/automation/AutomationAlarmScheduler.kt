package com.abusaeedbd.masjidmode.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

class AutomationAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    fun scheduleRestore(sessionId: Long, expiresAtEpochMillis: Long): Boolean {
        if (!canScheduleExactAlarms()) return false
        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                expiresAtEpochMillis,
                pendingIntent(sessionId)
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelRestore(sessionId: Long) {
        alarmManager.cancel(pendingIntent(sessionId))
    }

    fun exactAlarmSettingsIntent(): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${appContext.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

    private fun pendingIntent(sessionId: Long): PendingIntent {
        val intent = Intent(appContext, RestoreSessionReceiver::class.java)
            .setAction(ACTION_RESTORE_SESSION)
            .putExtra(EXTRA_SESSION_ID, sessionId)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(appContext, sessionId.hashCode(), intent, flags)
    }

    companion object {
        const val ACTION_RESTORE_SESSION = "com.abusaeedbd.masjidmode.action.RESTORE_SESSION"
        const val EXTRA_SESSION_ID = "extra_session_id"
    }
}
