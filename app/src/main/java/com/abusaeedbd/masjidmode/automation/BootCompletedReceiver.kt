package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.MasjidModeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * AlarmManager alarms are cleared by reboot and package replacement. Re-arm every live
 * restoration alarm; if exact-alarm access is unavailable, release the sessions safely.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? MasjidModeApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val active = app.container.sessions.activeSessionSnapshot()
                val now = System.currentTimeMillis()
                active.forEach { session ->
                    when {
                        session.expiresAtEpochMillis <= now ->
                            app.container.soundStateManager.endSession(session.id, "EXPIRED_DURING_REBOOT")
                        !app.container.alarmScheduler.scheduleRestore(
                            session.id,
                            session.expiresAtEpochMillis
                        ) -> app.container.soundStateManager.endSession(
                            session.id,
                            "RESTORE_ALARM_REARM_FAILED"
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
