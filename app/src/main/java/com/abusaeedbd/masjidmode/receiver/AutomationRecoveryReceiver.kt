package com.abusaeedbd.masjidmode.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.service.geofence.MosqueGeofenceManager
import com.abusaeedbd.masjidmode.service.prayer.PrayerAutomationManager
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager
import java.util.concurrent.Executors

class AutomationRecoveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.TIME_SET",
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val pending = goAsync()
                EXECUTOR.execute {
                    try {
                        val soundManager = SoundSessionManager(context)
                        soundManager.reconcile()
                        soundManager.rescheduleActiveExpiryAlarms()
                        PrayerAutomationManager(context).rebuildNextTwoDays()
                        runCatching {
                            MosqueGeofenceManager(context).registerAllEnabledMosques()
                                .addOnFailureListener { error ->
                                    MasjidModeDatabase(context).recordEvent(
                                        null,
                                        "MOSQUE_GEOFENCE_REBUILD_FAILED",
                                        System.currentTimeMillis(),
                                        "FAILED",
                                        error.javaClass.simpleName
                                    )
                                }
                        }.onFailure { error ->
                            MasjidModeDatabase(context).recordEvent(
                                null,
                                "MOSQUE_GEOFENCE_REBUILD_FAILED",
                                System.currentTimeMillis(),
                                "FAILED",
                                error.javaClass.simpleName
                            )
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        private val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}
