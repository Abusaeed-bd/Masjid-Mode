package com.abusaeedbd.masjidmode.automation

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.local.entity.isGeofenced
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.Task

class MosqueGeofenceManager(context: Context) {
    private val appContext = context.applicationContext
    private val client = LocationServices.getGeofencingClient(appContext)

    fun hasPermissions(): Boolean = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_BACKGROUND_LOCATION
    ).all { appContext.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    /** Restores every saved GPS mosque; does nothing when there are none or permission is missing. */
    fun registerSaved(mosques: List<MosqueEntity>) {
        if (hasPermissions() && mosques.any { it.isGeofenced }) register(mosques)
    }

    @SuppressLint("MissingPermission")
    fun register(mosques: List<MosqueEntity>): Task<Void> {
        val geofences = mosques
            .filter { it.isGeofenced }
            .map { mosque ->
                Geofence.Builder()
                    .setRequestId(mosque.id.toString())
                    .setCircularRegion(mosque.latitude!!, mosque.longitude!!, mosque.geofenceRadiusMeters)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_DWELL or Geofence.GEOFENCE_TRANSITION_EXIT)
                    .setLoiteringDelay(STAY_MILLIS)
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .build()
            }
        require(geofences.isNotEmpty()) { "Add a GPS mosque with coordinates before enabling geofence detection." }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_DWELL)
            .addGeofences(geofences)
            .build()
        return client.addGeofences(request, geofencePendingIntent())
    }

    fun remove(mosqueId: Long): Task<Void> = client.removeGeofences(listOf(mosqueId.toString()))

    private fun geofencePendingIntent(): PendingIntent {
        val intent = Intent(appContext, MosqueGeofenceReceiver::class.java)
            .setAction(ACTION_MOSQUE_GEOFENCE)
            .setData(Uri.parse("masjidmode://geofence/events"))
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        return PendingIntent.getBroadcast(appContext, 2401, intent, flags)
    }

    companion object {
        /** Walking past a mosque must not silence the phone. */
        private const val STAY_MILLIS = 60_000
        const val ACTION_MOSQUE_GEOFENCE = "com.abusaeedbd.masjidmode.action.MOSQUE_GEOFENCE"
    }
}
