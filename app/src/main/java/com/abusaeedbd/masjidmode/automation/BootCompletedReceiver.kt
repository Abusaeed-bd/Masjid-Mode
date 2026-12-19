package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import com.abusaeedbd.masjidmode.MasjidModeApplication
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Rebuild AlarmManager schedules after reboot, app replacement, date/time or timezone changes.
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
                    val endReason = when {
                        session.expiresAtEpochMillis <= now -> "EXPIRED_DURING_REBOOT"
                        !app.container.alarmScheduler.scheduleRestore(session.id, session.expiresAtEpochMillis) ->
                            "RESTORE_ALARM_REARM_FAILED"
                        else -> null
                    }
                    if (endReason != null) {
                        runCatching {
                            app.container.soundStateManager.endSession(session.id, endReason)
                        }.onFailure { error ->
                            app.container.sessions.recordEvent(
                                AutomationEventEntity(
                                    sessionId = session.id,
                                    eventType = "BOOT_RECOVERY_FAILED",
                                    sourceType = session.sourceType,
                                    result = "FAILED",
                                    details = error.message ?: "Session recovery failed after reboot."
                                )
                            )
                        }
                    }
                }
                // A failed session restore must not prevent prayer alarms or geofences from rebuilding.
                runCatching { app.container.prayerAutomationPlanner.rebuildNextDays() }

                val hasFineLocation = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val hasBackgroundLocation = Build.VERSION.SDK_INT < 29 ||
                    context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasFineLocation && hasBackgroundLocation) {
                    val gpsMosques = app.container.mosques.enabledMosques()
                        .filter { it.detectionMethod == "GPS" && it.latitude != null && it.longitude != null }
                    if (gpsMosques.isNotEmpty()) {
                        runCatching { app.container.mosqueGeofences.register(gpsMosques) }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
