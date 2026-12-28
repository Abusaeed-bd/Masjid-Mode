package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Rebuilds alarms and geofences after reboot, update, clock changes or a new exact-alarm grant. */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync(context) { container ->
            // One failing step must not prevent the others.
            runCatching { container.silentSessions.recover() }
            runCatching { container.prayerAutomationPlanner.rebuildNextDays() }
            runCatching { container.mosqueGeofences.registerSaved(container.mosques.enabledMosques()) }
        }
    }
}
