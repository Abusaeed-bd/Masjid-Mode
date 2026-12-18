package com.abusaeedbd.masjidmode.domain

import com.abusaeedbd.masjidmode.domain.model.SoundProfile
import com.abusaeedbd.masjidmode.domain.usecase.SoundLeasePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundLeasePolicyTest {
    @Test
    fun silentLeaseTakesPrecedenceOverVibrate() {
        assertEquals(SoundProfile.SILENT, SoundLeasePolicy.targetProfile(listOf(SoundProfile.VIBRATE, SoundProfile.SILENT)))
    }

    @Test
    fun vibrateIsUsedWhenNoSilentLeaseExists() {
        assertEquals(SoundProfile.VIBRATE, SoundLeasePolicy.targetProfile(listOf(SoundProfile.VIBRATE)))
    }

    @Test
    fun emptyLeasesProduceNoAutomaticProfile() {
        assertNull(SoundLeasePolicy.targetProfile(emptyList()))
    }

    @Test
    fun restorationRequiresNoLeasesAndNoManualOverride() {
        assertTrue(SoundLeasePolicy.shouldRestore(0, false))
        assertFalse(SoundLeasePolicy.shouldRestore(1, false))
        assertFalse(SoundLeasePolicy.shouldRestore(0, true))
    }
}
