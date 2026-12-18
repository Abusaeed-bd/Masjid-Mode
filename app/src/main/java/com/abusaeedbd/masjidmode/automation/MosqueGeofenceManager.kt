package com.abusaeedbd.masjidmode.automation

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.Task

class MosqueGeofenceManager(context: Context) {
    private val appContext = context.applicationContext
    private val client = LocationServices.getGeofencingClient(appContext)

    fun register(mosques: List<MosqueEntity>): Task<Void> {
        val geofences = mosques
            .filter { it.isEnabled && it.detectionMethod == "GPS" && it.latitude != null && it.longitude != null }
            .map { mosque ->
                Geofence.Builder()
                    .setRequestId(mosque.id.toString())
                    .setCircularRegion(mosque.latitude!!, mosque.longitude!!, mosque.geofenceRadiusMeters)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                    .setLoiteringDelay(20_000)
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .build()
            }
        require(geofences.isNotEmpty()) { "Add a GPS mosque with coordinates before enabling geofence detection." }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()
        return client.addGeofences(request, geofencePendingIntent())
    }

    fun remove(mosqueId: Long): Task<Void> = client.removeGeofences(listOf(mosqueId.toString()))

    private fun geofencePendingIntent(): PendingIntent {
        val intent = Intent(appContext, MosqueGeofenceReceiver::class.java)
            .setAction(ACTION_MOSQUE_GEOFENCE)
            .setData(Uri.parse("masjidmode://geofence/events"))
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        flags = flags or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(appContext, 2401, intent, flags)
    }

    companion object {
        const val ACTION_MOSQUE_GEOFENCE = "com.abusaeedbd.masjidmode.action.MOSQUE_GEOFENCE"
    }
}
