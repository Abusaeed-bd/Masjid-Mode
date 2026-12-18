package com.abusaeedbd.masjidmode.service.sound

import android.content.Context
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.domain.model.SessionSource
import com.abusaeedbd.masjidmode.domain.model.SoundLease
import com.abusaeedbd.masjidmode.domain.model.SoundProfile
import com.abusaeedbd.masjidmode.domain.usecase.SoundLeasePolicy

enum class SoundSessionOutcome { APPLIED, SKIPPED_USER_OVERRIDE, ALREADY_EXISTS, INVALID_EXPIRY, FAILED }

data class SoundSessionResult(
    val outcome: SoundSessionOutcome,
    val actualRingerMode: Int?,
    val errorCode: String? = null,
    val alarmPrecision: AlarmPrecision? = null
)

/** Central coordinator for automatic ringer-mode changes and overlapping leases. */
class SoundSessionManager(context: Context) {
    private val database = MasjidModeDatabase(context.applicationContext)
    private val ringerController = AndroidRingerController(context)
    private val expiryScheduler = SessionExpiryAlarmScheduler(context)

    @Synchronized
    fun startSession(
        sessionId: String,
        source: SessionSource,
        sourceId: String? = null,
        profile: SoundProfile = SoundProfile.SILENT,
        durationMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): SoundSessionResult {
        if (durationMinutes !in 1..720) {
            return SoundSessionResult(SoundSessionOutcome.FAILED, ringerController.currentMode(), "INVALID_DURATION")
        }
        val expiresAt = nowMillis + durationMinutes * 60_000L
        if (expiresAt <= nowMillis) return SoundSessionResult(SoundSessionOutcome.INVALID_EXPIRY, ringerController.currentMode())

        detectManualOverride(nowMillis)
        val currentMode = ringerController.currentMode()
        if (database.getSoundStateSnapshot()?.userOverride == true) {
            database.recordEvent(sessionId, "SESSION_SKIPPED", nowMillis, "USER_OVERRIDE_ACTIVE", null)
            return SoundSessionResult(SoundSessionOutcome.SKIPPED_USER_OVERRIDE, currentMode)
        }

        val lease = SoundLease(sessionId, source, sourceId, profile, nowMillis, expiresAt)
        if (!database.createSoundLease(lease, currentMode)) {
            return SoundSessionResult(SoundSessionOutcome.ALREADY_EXISTS, currentMode)
        }

        val applied = applyTargetProfile(sessionId, nowMillis)
        if (!applied.success) {
            database.completeSoundLease(sessionId, MasjidModeDatabase.STATUS_FAILED)
            database.recordEvent(sessionId, "SOUND_APPLY_FAILED", nowMillis, "FAILED", applied.errorCode)
            reconcileAfterRelease(nowMillis)
            return SoundSessionResult(SoundSessionOutcome.FAILED, ringerController.currentMode(), applied.errorCode)
        }

        val precision = expiryScheduler.schedule(lease)
        database.recordEvent(sessionId, "RESTORE_ALARM_SCHEDULED", nowMillis, precision.name, null)
        return SoundSessionResult(SoundSessionOutcome.APPLIED, applied.actualMode, alarmPrecision = precision)
    }

    @Synchronized
    fun releaseSession(sessionId: String, nowMillis: Long = System.currentTimeMillis()) {
        database.completeSoundLease(sessionId)
        expiryScheduler.cancel(sessionId)
        reconcile(nowMillis)
    }

    @Synchronized
    fun reconcile(nowMillis: Long = System.currentTimeMillis()) {
        database.expireSoundLeases(nowMillis)
        detectManualOverride(nowMillis)
        val snapshot = database.getSoundStateSnapshot() ?: return
        val active = database.getActiveSoundLeases()

        if (active.isNotEmpty()) {
            if (snapshot.userOverride) return
            applyTargetProfile(active.last().sessionId, nowMillis)
            return
        }

        if (snapshot.userOverride) {
            database.recordEvent(null, "RESTORE_SKIPPED", nowMillis, "USER_OVERRIDE_PRESERVED", null)
            database.clearSoundState()
            return
        }

        val restored = ringerController.applyMode(snapshot.originalRingerMode)
        if (restored.success) {
            database.recordEvent(null, "SOUND_RESTORED", nowMillis, "RESTORED_ORIGINAL_MODE", null)
            database.clearSoundState()
        } else {
            database.recordEvent(null, "SOUND_RESTORE_FAILED", nowMillis, "FAILED", restored.errorCode)
        }
    }

    /** Explicit user action: adopt current ringer mode as the new baseline and resume automation. */
    @Synchronized
    fun resumeAutomationAfterUserConfirmation(nowMillis: Long = System.currentTimeMillis()) {
        val active = database.getActiveSoundLeases()
        if (active.isEmpty()) {
            database.clearSoundState()
            return
        }
        database.prepareExplicitResume(ringerController.currentMode())
        database.recordEvent(null, "USER_RESUMED_AUTOMATION", nowMillis, "OVERRIDE_CLEARED", null)
        applyTargetProfile(active.last().sessionId, nowMillis)
    }

    @Synchronized
    fun rescheduleActiveExpiryAlarms() {
        database.getActiveSoundLeases().forEach(expiryScheduler::schedule)
    }

    private fun detectManualOverride(nowMillis: Long) {
        val snapshot = database.getSoundStateSnapshot() ?: return
        val lastApplied = snapshot.lastAppliedRingerMode ?: return
        if (!snapshot.userOverride && ringerController.currentMode() != lastApplied) {
            database.markUserOverride(nowMillis = nowMillis)
        }
    }

    private fun applyTargetProfile(sessionId: String?, nowMillis: Long): RingerApplyResult {
        val active = database.getActiveSoundLeases()
        val target = SoundLeasePolicy.targetProfile(active.map { it.profile })
            ?: return RingerApplyResult(false, ringerController.currentMode(), ringerController.currentMode(), "NO_ACTIVE_PROFILE")
        val requested = ringerController.modeFor(target)
        val result = ringerController.applyMode(requested)
        if (result.success) {
            database.setLastAppliedRingerMode(requested)
            database.recordEvent(sessionId, "SOUND_PROFILE_APPLIED", nowMillis, target.name, null)
        }
        return result
    }

    private fun reconcileAfterRelease(nowMillis: Long) {
        val active = database.getActiveSoundLeases()
        val snapshot = database.getSoundStateSnapshot() ?: return
        if (active.isNotEmpty()) {
            if (!snapshot.userOverride) applyTargetProfile(active.last().sessionId, nowMillis)
        } else if (!snapshot.userOverride) {
            val result = ringerController.applyMode(snapshot.originalRingerMode)
            if (result.success) database.clearSoundState()
        }
    }
}
