package com.abusaeedbd.masjidmode.automation

import android.location.Location
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.isGeofenced
import com.abusaeedbd.masjidmode.data.local.entity.sessionSourceId
import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.MosqueRepository
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import com.abusaeedbd.masjidmode.location.DeviceLocationProvider
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Notices that the phone is at a saved mosque, in two ways: Android's geofences, and a look at the location
 * around each prayer, because phones often drop or delay geofences. Every result is written down for the Mosque page.
 */
class MosqueDetection(
    private val location: DeviceLocationProvider,
    private val geofences: MosqueGeofenceManager,
    private val mosques: MosqueRepository,
    private val sessions: SessionRepository,
    private val settings: SettingsDataStore,
    private val schedules: PrayerScheduleRepository,
    private val silentSessions: SilentSessionCoordinator,
    private val notices: SessionNotices
) {
    private val mutex = Mutex()

    /** [quietIfInside] is false when the prayer's own timer has already made the phone quiet. */
    suspend fun check(quietIfInside: Boolean) {
        val saved = mosques.enabledMosques().filter { it.isGeofenced }
        if (saved.isEmpty() || !geofences.hasPermissions()) return
        // Android forgets geofences when Location is turned off for a while.
        runCatching { geofences.register(saved) }
        val here = withTimeoutOrNull(LOCATION_MILLIS) { runCatching { location.currentLocation() }.getOrNull() }
        saved.forEach { mosque ->
            if (here == null) {
                record(mosque, CHECK, NO_LOCATION)
                return@forEach
            }
            val metres = FloatArray(1).also {
                Location.distanceBetween(here.latitude, here.longitude, mosque.latitude!!, mosque.longitude!!, it)
            }[0]
            when {
                !isInside(metres, mosque.geofenceRadiusMeters, here.accuracy) -> record(mosque, CHECK, OUTSIDE, metres.roundToInt().toString())
                quietIfInside -> entered(mosque)
                else -> record(mosque, CHECK, INSIDE)
            }
        }
    }

    suspend fun entered(mosque: MosqueEntity) = mutex.withLock {
        val latest = sessions.latestForSource(mosque.sessionSourceId)
        if (latest != null && latest.expiresAtEpochMillis > System.currentTimeMillis() && latest.status in setOf("ACTIVE", "CANCELLED")) {
            // Still running, or the user ended it by hand during this prayer: do not silence again.
            record(mosque, ENTRY, INSIDE)
            return@withLock
        }
        val prefs = settings.settings.first()
        val now = LocalDateTime.now(ZoneId.of(prefs.timezoneId))
        val today = now.toLocalDate()
        val rows = schedules.effectiveSchedules(today, prefs.ramadanPlan(today))
        val finished = rows.map { it.prayerName }
            .filter { sessions.latestForSource("$today:$it")?.status in setOf("COMPLETED", "CANCELLED") }.toSet()
        val minutes = MosquePrayerWindow.quietMinutes(today, now, rows, finished, prefs.prayerAutomationEnabled)
        if (minutes == null) {
            record(mosque, ENTRY, NOT_PRAYER_TIME)
            return@withLock
        }
        try {
            silentSessions.begin("MOSQUE", mosque.sessionSourceId, mosque.name, prefs.defaultSoundProfile, minutes)
            record(mosque, ENTRY, INSIDE)
        } catch (error: Exception) {
            record(mosque, ENTRY, "FAILED", mosque.name + " · " + error.message)
            notices.problem(error)
        }
    }

    suspend fun left(mosque: MosqueEntity) = sessions.activeSessionSnapshot()
        .filter { it.sourceType == "MOSQUE" && it.sourceId == mosque.sessionSourceId }
        .forEach { silentSessions.leave(it.id) }

    private suspend fun record(mosque: MosqueEntity, type: String, result: String, details: String? = null) {
        sessions.recordEvent(AutomationEventEntity(eventType = type, sourceType = mosque.sessionSourceId, result = result, details = details))
    }

    companion object {
        const val CHECK = "MOSQUE_CHECK"
        const val ENTRY = "MOSQUE_ENTRY"
        const val INSIDE = "INSIDE"
        /** Details hold the distance in metres. */
        const val OUTSIDE = "OUTSIDE"
        const val NO_LOCATION = "NO_LOCATION"
        const val NOT_PRAYER_TIME = "SKIPPED_NOT_PRAYER_TIME"
        private const val LOCATION_MILLIS = 25_000L

        /** Indoors the location is uncertain, so allow for that, but not without limit. */
        fun isInside(metres: Float, radius: Float, accuracy: Float): Boolean = metres <= radius + accuracy.coerceIn(0f, 50f)
    }
}
