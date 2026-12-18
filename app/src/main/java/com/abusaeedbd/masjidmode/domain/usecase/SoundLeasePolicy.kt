package com.abusaeedbd.masjidmode.domain.usecase

import com.abusaeedbd.masjidmode.domain.model.SoundProfile

/** Pure policy: Silent wins over Vibrate while multiple leases overlap. */
object SoundLeasePolicy {
    fun targetProfile(activeProfiles: Collection<SoundProfile>): SoundProfile? = when {
        activeProfiles.isEmpty() -> null
        SoundProfile.SILENT in activeProfiles -> SoundProfile.SILENT
        SoundProfile.VIBRATE in activeProfiles -> SoundProfile.VIBRATE
        else -> null
    }

    fun shouldRestore(activeLeaseCount: Int, userOverride: Boolean): Boolean =
        activeLeaseCount == 0 && !userOverride

    fun shouldApplyAutomaticProfile(userOverride: Boolean): Boolean = !userOverride
}
