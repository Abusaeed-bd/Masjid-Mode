package com.abusaeedbd.masjidmode.domain.qibla

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

object Qibla {
    private const val KAABA_LATITUDE = 21.422487
    private const val KAABA_LONGITUDE = 39.826206

    /** Within this many degrees the phone counts as pointing at the Kaaba; phone compasses are no better. */
    const val CLOSE_ENOUGH = 4f

    /** Degrees clockwise from true north along the shortest way to the Kaaba. */
    fun bearing(latitude: Double, longitude: Double): Float {
        val from = Math.toRadians(latitude)
        val to = Math.toRadians(KAABA_LATITUDE)
        val east = Math.toRadians(KAABA_LONGITUDE - longitude)
        val angle = atan2(sin(east), cos(from) * tan(to) - sin(from) * cos(east))
        return normal(Math.toDegrees(angle).toFloat())
    }

    /** How far to turn, from -180 (left) to 180 (right). */
    fun turn(heading: Float, bearing: Float): Float = normal(bearing - heading + 180f) - 180f

    fun isAligned(heading: Float, bearing: Float): Boolean = abs(turn(heading, bearing)) <= CLOSE_ENOUGH

    fun normal(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f
}
