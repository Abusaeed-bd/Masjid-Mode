package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.MasjidModeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RestoreSessionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val sessionId = intent.getLongExtra(AutomationAlarmScheduler.EXTRA_SESSION_ID, -1L)
        if (sessionId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? MasjidModeApplication
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runCatching {
                    app.container.soundStateManager.endSession(sessionId, reason = "EXPIRED")
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
