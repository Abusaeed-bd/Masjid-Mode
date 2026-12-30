package com.abusaeedbd.masjidmode.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.abusaeedbd.masjidmode.data.AppContainer
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.sessionSourceId
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first

class MosqueGeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != MosqueGeofenceManager.ACTION_MOSQUE_GEOFENCE) return
        val event = GeofencingEvent.fromIntent(intent) ?: return
        runAsync(context) { container ->
            if (event.hasError()) {
                record(container, "GEOFENCE_ERROR", "FAILED", "Geofence service error code: " + event.errorCode)
                return@runAsync
            }
            event.triggeringGeofences.orEmpty().forEach { fence ->
                val mosque = fence.requestId.toLongOrNull()?.let { container.mosques.getById(it) } ?: return@forEach
                when (event.geofenceTransition) {
                    Geofence.GEOFENCE_TRANSITION_DWELL -> entered(container, mosque)
                    Geofence.GEOFENCE_TRANSITION_EXIT ->
                        container.sessions.activeSessionSnapshot()
                            .filter { it.sourceType == "MOSQUE" && it.sourceId == mosque.sessionSourceId }
                            .forEach { container.silentSessions.leave(it.id) }
                }
            }
        }
    }

    private suspend fun entered(container: AppContainer, mosque: MosqueEntity) {
        val latest = container.sessions.latestForSource(mosque.sessionSourceId)
        if (latest != null && latest.expiresAtEpochMillis > System.currentTimeMillis()) {
            // Still running, or the user ended it by hand during this prayer: do not silence again.
            if (latest.status == "ACTIVE" || latest.status == "CANCELLED") return
        }
        val settings = container.settings.settings.first()
        val now = LocalDateTime.now(ZoneId.of(settings.timezoneId))
        val today = now.toLocalDate()
        val rows = container.prayerSchedules.effectiveSchedules(today, settings.ramadanPlan(today))
        val finished = rows.map { it.prayerName }
            .filter { container.sessions.latestForSource("$today:$it")?.status in setOf("COMPLETED", "CANCELLED") }.toSet()
        val minutes = MosquePrayerWindow.quietMinutes(today, now, rows, finished)
        if (minutes == null) {
            record(container, "MOSQUE_ENTRY", "SKIPPED_NOT_PRAYER_TIME", mosque.name)
            return
        }
        try {
            container.silentSessions.begin(
                "MOSQUE", mosque.sessionSourceId, mosque.name, settings.defaultSoundProfile, minutes
            )
        } catch (error: Exception) {
            record(container, "MOSQUE_ENTRY", "FAILED", mosque.name + " · " + error.message)
            container.sessionNotifier.problem(error)
        }
    }

    private suspend fun record(container: AppContainer, type: String, result: String, details: String) {
        container.sessions.recordEvent(
            AutomationEventEntity(eventType = type, sourceType = "MOSQUE", result = result, details = details)
        )
    }
}
