package com.abusaeedbd.masjidmode.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.util.concurrent.Executor
import kotlin.coroutines.resume

class DeviceLocationProvider(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(LocationManager::class.java)

    @SuppressLint("MissingPermission")
    suspend fun currentLocation(): Location = withTimeout(25_000L) {
        val provider = preferredProvider()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            suspendCancellableCoroutine { continuation ->
                val executor: Executor = appContext.mainExecutor
                locationManager.getCurrentLocation(provider, null, executor) { location ->
                    if (continuation.isActive) {
                        if (location != null) continuation.resume(location)
                        else continuation.cancel(IllegalStateException("Could not determine device location. Try again outdoors or check Location is enabled."))
                    }
                }
            }
        } else {
            suspendCancellableCoroutine { continuation ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (continuation.isActive) continuation.resume(location)
                        locationManager.removeUpdates(this)
                    }
                }
                continuation.invokeOnCancellation { locationManager.removeUpdates(listener) }
                locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        }
    }

    private fun preferredProvider(): String {
        val providers = locationManager.getProviders(true)
        return when {
            LocationManager.GPS_PROVIDER in providers -> LocationManager.GPS_PROVIDER
            LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
            else -> throw IllegalStateException("Turn on Location services and try again.")
        }
    }
}
