package com.abusaeedbd.masjidmode.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.domain.model.SessionSource
import com.abusaeedbd.masjidmode.domain.model.SoundProfile
import com.abusaeedbd.masjidmode.service.geofence.MosqueExitGraceScheduler
import com.abusaeedbd.masjidmode.service.geofence.MosqueGeofenceManager
import com.abusaeedbd.masjidmode.service.sound.SoundSessionManager
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import java.util.concurrent.Executors

class MosqueGeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != MosqueGeofenceManager.ACTION_GEOFENCE_EVENT) return
        val event = GeofencingEvent.fromIntent(intent) ?: return
        val pending = goAsync()

        EXECUTOR.execute {
            try {
                val database = MasjidModeDatabase(context)
                val now = System.currentTimeMillis()
                if (event.hasError()) {
                    database.recordEvent(
                        null,
                        "MOSQUE_GEOFENCE_ERROR",
                        now,
                        event.errorCode.toString(),
                        "GEOFENCE_EVENT_ERROR"
                    )
                    return@execute
                }

                val ids = event.triggeringGeofences.orEmpty().map { it.requestId }
                val graceScheduler = MosqueExitGraceScheduler(context)
                val soundManager = SoundSessionManager(context)

                when (event.geofenceTransition) {
                    Geofence.GEOFENCE_TRANSITION_ENTER,
                    Geofence.GEOFENCE_TRANSITION_DWELL -> ids.forEach { mosqueId ->
                        val mosque = database.getMosque(mosqueId) ?: return@forEach
                        if (!mosque.isEnabled || !mosque.gpsEnabled) return@forEach
                        // A repeated ENTER/DWELL while already inside must not create duplicate leases.
                        val sessionId = mosque.activeSessionId
                            ?: "mosque-gps:" + mosqueId + ":" + java.util.UUID.randomUUID()
                        database.markMosqueEntered(mosqueId, sessionId, now)
                        graceScheduler.cancel(mosqueId)
                        if (mosque.activeSessionId == null) {
                            val result = soundManager.startSession(
                                sessionId = sessionId,
                                source = SessionSource.MOSQUE_GPS,
                                sourceId = mosqueId,
                                profile = SoundProfile.SILENT,
                                durationMinutes = MOSQUE_SESSION_MAX_MINUTES,
                                nowMillis = now
                            )
                            database.recordEvent(
                                sessionId,
                                "MOSQUE_SOUND_SESSION",
                                now,
                                result.outcome.name,
                                result.errorCode
                            )
                        }
                    }

                    Geofence.GEOFENCE_TRANSITION_EXIT -> ids.forEach { mosqueId ->
                        database.markMosqueExitPending(mosqueId, now)
                        graceScheduler.schedule(mosqueId)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val MOSQUE_SESSION_MAX_MINUTES = 720
        private val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}
