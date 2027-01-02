package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity

class MosqueGeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != MosqueGeofenceManager.ACTION_MOSQUE_GEOFENCE) return
        val event = GeofencingEvent.fromIntent(intent) ?: return
        runAsync(context) { container ->
            if (event.hasError()) {
                // Usually Location was turned off. The next prayer registers the mosques again.
                container.sessions.recordEvent(
                    AutomationEventEntity(eventType = "GEOFENCE_ERROR", sourceType = "MOSQUE", result = "PROBLEM", details = event.errorCode.toString())
                )
                return@runAsync
            }
            event.triggeringGeofences.orEmpty().forEach { fence ->
                val mosque = fence.requestId.toLongOrNull()?.let { container.mosques.getById(it) } ?: return@forEach
                when (event.geofenceTransition) {
                    Geofence.GEOFENCE_TRANSITION_DWELL -> container.mosqueDetection.entered(mosque)
                    Geofence.GEOFENCE_TRANSITION_EXIT -> container.mosqueDetection.left(mosque)
                }
            }
        }
    }
}
