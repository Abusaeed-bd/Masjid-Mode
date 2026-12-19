package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.MasjidModeApplication
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class MosqueGeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != MosqueGeofenceManager.ACTION_MOSQUE_GEOFENCE) return
        val event = GeofencingEvent.fromIntent(intent) ?: return
        val app = context.applicationContext as? MasjidModeApplication ?: return
        val pending = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val defaultSoundProfile = app.container.settings.settings.first().defaultSoundProfile
                if (event.hasError()) {
                    app.container.sessions.recordEvent(
                        AutomationEventEntity(
                            eventType = "GEOFENCE_ERROR",
                            sourceType = "MOSQUE",
                            result = "FAILED",
                            details = "Geofence service error code: " + event.errorCode
                        )
                    )
                    return@launch
                }

                event.triggeringGeofences.orEmpty().forEach { fence ->
                    val mosqueId = fence.requestId.toLongOrNull() ?: return@forEach
                    val mosque = app.container.mosques.getById(mosqueId) ?: return@forEach
                    val sourceId = "mosque:" + mosque.id
                    when (event.geofenceTransition) {
                        Geofence.GEOFENCE_TRANSITION_ENTER -> {
                            val alreadyActive = app.container.sessions.activeSessionSnapshot()
                                .any { it.sourceType == "MOSQUE" && it.sourceId == sourceId }
                            if (!alreadyActive) {
                                runCatching {
                                    app.container.silentSessions.begin(
                                        sourceType = "MOSQUE",
                                        sourceId = sourceId,
                                        sourceLabel = mosque.name,
                                        soundProfile = defaultSoundProfile,
                                        durationMinutes = 120
                                    )
                                }.onFailure { error ->
                                    app.container.sessions.recordEvent(
                                        AutomationEventEntity(
                                            eventType = "MOSQUE_ENTRY_FAILED",
                                            sourceType = "MOSQUE",
                                            result = "FAILED",
                                            details = mosque.name + " · " + (error.message ?: "Could not start quiet session.")
                                        )
                                    )
                                }
                            }
                        }
                        Geofence.GEOFENCE_TRANSITION_EXIT -> {
                            app.container.sessions.activeSessionSnapshot()
                                .filter { it.sourceType == "MOSQUE" && it.sourceId == sourceId }
                                .forEach { app.container.silentSessions.end(it.id) }
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
