package com.abusaeedbd.masjidmode.service.geofence

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import com.abusaeedbd.masjidmode.receiver.MosqueExitGraceReceiver

class MosqueExitGraceScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(mosqueId: String) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + EXIT_GRACE_MILLIS,
            pendingIntent(mosqueId)
        )
    }

    fun cancel(mosqueId: String) {
        alarmManager.cancel(pendingIntent(mosqueId))
    }

    private fun pendingIntent(mosqueId: String): PendingIntent {
        val intent = Intent(appContext, MosqueExitGraceReceiver::class.java)
            .setAction(ACTION_CONFIRM_MOSQUE_EXIT)
            .setData(Uri.parse("masjidmode://mosque-exit/" + Uri.encode(mosqueId)))
            .putExtra(EXTRA_MOSQUE_ID, mosqueId)
        return PendingIntent.getBroadcast(
            appContext,
            mosqueId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_CONFIRM_MOSQUE_EXIT = "com.abusaeedbd.masjidmode.action.CONFIRM_MOSQUE_EXIT"
        const val EXTRA_MOSQUE_ID = "extra_mosque_id"
        const val EXIT_GRACE_MILLIS = 120_000L
    }
}
