package com.abusaeedbd.masjidmode.domain.qibla

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaTest {
    @Test
    fun knownDirections() {
        assertEquals(277.6f, Qibla.bearing(23.8103, 90.4125), 0.5f) // Dhaka
        assertEquals(119f, Qibla.bearing(51.5074, -0.1278), 0.5f) // London
        assertEquals(295.1f, Qibla.bearing(-6.2088, 106.8456), 0.5f) // Jakarta
        assertEquals(58.5f, Qibla.bearing(40.7128, -74.0060), 0.5f) // New York
    }

    @Test
    fun turnsTheShortWay() {
        assertEquals(20f, Qibla.turn(350f, 10f), 0.01f)
        assertEquals(-20f, Qibla.turn(10f, 350f), 0.01f)
        assertTrue(Qibla.isAligned(359f, 2f))
        assertFalse(Qibla.isAligned(98f, 278f))
    }
}
