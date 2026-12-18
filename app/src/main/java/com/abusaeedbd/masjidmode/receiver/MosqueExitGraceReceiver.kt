package com.abusaeedbd.masjidmode.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.service.geofence.MosqueExitGraceScheduler
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager
import java.util.concurrent.Executors

class MosqueExitGraceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != MosqueExitGraceScheduler.ACTION_CONFIRM_MOSQUE_EXIT) return
        val mosqueId = intent.getStringExtra(MosqueExitGraceScheduler.EXTRA_MOSQUE_ID) ?: return
        val pending = goAsync()
        EXECUTOR.execute {
            try {
                val now = System.currentTimeMillis()
                val activeSessionId = MasjidModeDatabase(context).completeMosqueExitIfDue(
                    mosqueId = mosqueId,
                    nowMillis = now,
                    graceMillis = MosqueExitGraceScheduler.EXIT_GRACE_MILLIS
                )
                if (activeSessionId != null) {
                    SoundSessionManager(context).releaseSession(activeSessionId, now)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}
