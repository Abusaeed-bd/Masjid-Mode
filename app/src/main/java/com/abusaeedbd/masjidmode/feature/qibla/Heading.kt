package com.abusaeedbd.masjidmode.feature.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.abusaeedbd.masjidmode.domain.qibla.Qibla
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

sealed interface Heading {
    /** This phone has no compass. */
    data object Missing : Heading
    data object Starting : Heading
    /** Degrees from true north to the top of the screen. */
    data class Known(val degrees: Float, val isReliable: Boolean) : Heading
}

/** Listens to the compass while the caller is on screen. */
@Composable
fun rememberHeading(latitude: Double, longitude: Double): State<Heading> {
    val context = LocalContext.current
    val view = LocalView.current
    val sensors = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    val state = remember { mutableStateOf(if (sensor == null) Heading.Missing else Heading.Starting) }
    DisposableEffect(sensor, latitude, longitude) {
        // The compass points to magnetic north; the Qibla is measured from true north.
        val declination = GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis()).declination
        val listener = object : SensorEventListener {
            private val matrix = FloatArray(9)
            private val turned = FloatArray(9)
            private val angles = FloatArray(3)
            private var x = 0f
            private var y = 0f
            private var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

            override fun onSensorChanged(event: SensorEvent) {
                // Some phones send more values than this call accepts.
                SensorManager.getRotationMatrixFromVector(matrix, event.values.copyOf(minOf(event.values.size, 4)))
                val (axisX, axisY) = when (view.display?.rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(matrix, axisX, axisY, turned)
                SensorManager.getOrientation(turned, angles)
                // Averaged as a direction, so that 359 and 1 meet at 0 and not at 180.
                x += (sin(angles[0]) - x) * SMOOTHING
                y += (cos(angles[0]) - y) * SMOOTHING
                val degrees = Math.toDegrees(atan2(x, y).toDouble()).toFloat() + declination
                state.value = Heading.Known(Qibla.normal(degrees), accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM)
            }

            override fun onAccuracyChanged(sensor: Sensor, value: Int) {
                accuracy = value
            }
        }
        if (sensor != null) sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensors.unregisterListener(listener) }
    }
    return state
}

private const val SMOOTHING = 0.2f
