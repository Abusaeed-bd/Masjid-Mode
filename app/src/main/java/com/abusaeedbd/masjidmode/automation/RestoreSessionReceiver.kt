package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class RestoreSessionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AutomationAlarmScheduler.ACTION_RESTORE_SESSION -> runAsync(context) { it.silentSessions.recover() }
            // "Restore sound now" on the notification.
            ACTION_END_ALL -> runAsync(context) { it.silentSessions.endAll() }
        }
    }

    companion object {
        const val ACTION_END_ALL = "com.abusaeedbd.masjidmode.action.END_ALL_SESSIONS"
    }
}
