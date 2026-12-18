package com.abusaeedbd.masjidmode.service.sound

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.abusaeedbd.masjidmode.domain.model.SoundLease
import com.abusaeedbd.masjidmode.receiver.SessionExpiryReceiver

enum class AlarmPrecision { EXACT, INEXACT_FALLBACK }

class SessionExpiryAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(lease: SoundLease): AlarmPrecision {
        val operation = pendingIntent(lease.sessionId)
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, lease.expiresAtMillis, operation)
                AlarmPrecision.EXACT
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, lease.expiresAtMillis, operation)
                AlarmPrecision.INEXACT_FALLBACK
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, lease.expiresAtMillis, operation)
            AlarmPrecision.INEXACT_FALLBACK
        }
    }

    fun cancel(sessionId: String) {
        alarmManager.cancel(pendingIntent(sessionId))
    }

    private fun pendingIntent(sessionId: String): PendingIntent {
        val intent = Intent(appContext, SessionExpiryReceiver::class.java)
            .setAction(ACTION_EXPIRE_SESSION)
            .putExtra(EXTRA_SESSION_ID, sessionId)
        return PendingIntent.getBroadcast(
            appContext,
            sessionId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_EXPIRE_SESSION = "com.abusaeedbd.masjidmode.action.EXPIRE_SESSION"
        const val EXTRA_SESSION_ID = "extra_session_id"
    }
}
