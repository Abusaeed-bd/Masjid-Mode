package com.abusaeedbd.masjidmode.service.geofence

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.domain.model.Mosque
import com.abusaeedbd.masjidmode.receiver.MosqueGeofenceReceiver
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.Task

/**
 * Registers only user-enabled mosque geofences. Requires precise foreground and background
 * location grants; permission prompting is owned by the UI, never hidden in this manager.
 */
class MosqueGeofenceManager(context: Context) {
    private val appContext = context.applicationContext
    private val database = MasjidModeDatabase(appContext)
    private val geofencingClient = LocationServices.getGeofencingClient(appContext)

    fun registerAllEnabledMosques(): Task<Void> {
        ensureBackgroundLocationGranted()
        val geofences = database.getMosques()
            .filter { it.isEnabled && it.gpsEnabled && it.latitude != null && it.longitude != null }
            .map(::toGeofence)

        if (geofences.isEmpty()) {
            return geofencingClient.removeGeofences(geofencePendingIntent())
        }

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()

        return geofencingClient.addGeofences(request, geofencePendingIntent())
    }

    fun registerMosque(mosque: Mosque): Task<Void> {
        ensureBackgroundLocationGranted()
        require(mosque.isEnabled && mosque.gpsEnabled) { "GPS detection is not enabled for this mosque." }
        return geofencingClient.addGeofences(
            GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofence(toGeofence(mosque))
                .build(),
            geofencePendingIntent()
        )
    }

    fun removeMosque(mosqueId: String): Task<Void> =
        geofencingClient.removeGeofences(listOf(mosqueId))

    fun removeAll(): Task<Void> = geofencingClient.removeGeofences(geofencePendingIntent())

    private fun toGeofence(mosque: Mosque): Geofence {
        val latitude = requireNotNull(mosque.latitude)
        val longitude = requireNotNull(mosque.longitude)
        return Geofence.Builder()
            .setRequestId(mosque.id)
            .setCircularRegion(latitude, longitude, mosque.radiusMeters.toFloat())
            .setTransitionTypes(
                Geofence.GEOFENCE_TRANSITION_ENTER or
                    Geofence.GEOFENCE_TRANSITION_EXIT or
                    Geofence.GEOFENCE_TRANSITION_DWELL
            )
            .setLoiteringDelay(DWELL_DELAY_MILLIS)
            .setNotificationResponsiveness(NOTIFICATION_RESPONSIVENESS_MILLIS)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .build()
    }

    private fun ensureBackgroundLocationGranted() {
        val fineGranted = appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val backgroundGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            appContext.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        check(fineGranted && backgroundGranted) {
            "Precise foreground and background location access must be granted before enabling mosque geofencing."
        }
    }

    private fun geofencePendingIntent(): PendingIntent {
        val intent = Intent(appContext, MosqueGeofenceReceiver::class.java)
            .setAction(ACTION_GEOFENCE_EVENT)
            .setData(Uri.parse("masjidmode://geofence/events"))
        return PendingIntent.getBroadcast(
            appContext,
            GEOFENCE_PENDING_INTENT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    companion object {
        const val ACTION_GEOFENCE_EVENT = "com.abusaeedbd.masjidmode.action.GEOFENCE_EVENT"
        private const val GEOFENCE_PENDING_INTENT_REQUEST_CODE = 4101
        private const val DWELL_DELAY_MILLIS = 60_000
        private const val NOTIFICATION_RESPONSIVENESS_MILLIS = 30_000
    }
}
