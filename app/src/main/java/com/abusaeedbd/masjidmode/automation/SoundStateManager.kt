package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns all ringer-mode mutations. Sessions act as leases: the original mode is captured once
 * and restored only after the final lease ends, unless the user has changed the mode manually.
 * On Android, a transition into or out of Silent may require Notification Policy Access.
 */
class NotificationPolicyAccessRequiredException :
    IllegalStateException(
        "Grant Notification Policy Access in Android settings to switch the phone to or from Silent mode."
    )

class SoundStateManager(
    private val ringer: RingerControl,
    private val sessions: SessionRepository,
    private val autoRestoreEnabled: suspend () -> Boolean
) {
    private val mutex = Mutex()

    suspend fun startSession(
        sourceType: String,
        sourceId: String,
        sourceLabel: String,
        soundProfile: String,
        durationMinutes: Int
    ): Long = mutex.withLock {
        require(sourceType in setOf("PRAYER", "MOSQUE", "MANUAL"))
        require(soundProfile in setOf("SILENT", "VIBRATE"))
        require(durationMinutes in 1..720)

        check(autoRestoreEnabled()) {
            "Automatic restoration is disabled. Enable it before starting Silent Mode."
        }

        val now = System.currentTimeMillis()
        val active = sessions.activeSessionSnapshot()
        val originalMode = active.firstOrNull()?.originalRingerMode ?: ringer.mode
        // Android does not deliver ringer broadcasts to background apps, so compare the actual mode instead.
        val hasOverride = active.isNotEmpty() && userChangedMode(active)
        val targetMode = targetRingerMode(originalMode, active.map { it.soundProfile } + soundProfile)

        val session = AutomationSessionEntity(
            sourceType = sourceType,
            sourceId = sourceId,
            sourceLabel = sourceLabel,
            soundProfile = soundProfile,
            originalRingerMode = originalMode,
            appliedRingerMode = if (hasOverride) ringer.mode else targetMode,
            startedAtEpochMillis = now,
            expiresAtEpochMillis = now + durationMinutes * 60_000L,
            userOverride = hasOverride
        )
        val id = sessions.insertSession(session)

        if (!hasOverride) {
            try {
                // Someone who made the phone even quieter during a session keeps that until the end.
                val keepQuieter = active.isNotEmpty() && ringer.mode < currentTarget(active)
                applyRingerMode(if (keepQuieter) minOf(ringer.mode, targetMode) else targetMode)
                (active + session.copy(id = id)).forEach {
                    sessions.updateSession(it.copy(appliedRingerMode = targetMode))
                }
            } catch (error: Exception) {
                sessions.setSessionStatus(id, "FAILED")
                sessions.recordEvent(
                    AutomationEventEntity(
                        sessionId = id,
                        eventType = "ACTIVATION",
                        sourceType = sourceType,
                        result = "FAILED",
                        details = error.message ?: "The device rejected the ringer-mode change."
                    )
                )
                throw error
            }
        } else {
            active.filterNot { it.userOverride }.forEach { sessions.updateSession(it.copy(userOverride = true)) }
            sessions.recordEvent(
                AutomationEventEntity(
                    sessionId = id,
                    eventType = "ACTIVATION",
                    sourceType = sourceType,
                    result = "ACTIVE_WITH_USER_OVERRIDE",
                    details = "Silent Mode is not being re-applied because the user changed the ringer mode."
                )
            )
        }

        sessions.recordEvent(
            AutomationEventEntity(
                sessionId = id,
                eventType = "ACTIVATION",
                sourceType = sourceType,
                result = if (hasOverride) "ACTIVE_WITH_USER_OVERRIDE" else "SUCCESS",
                details = "$sourceLabel · $soundProfile · ${durationMinutes}m"
            )
        )
        id
    }

    suspend fun endSession(sessionId: Long, reason: String = "EXPIRED") = mutex.withLock {
        val active = sessions.activeSessionSnapshot()
        val closing = active.firstOrNull { it.id == sessionId } ?: return@withLock
        val originalMode = closing.originalRingerMode
        val userChangedMode = userChangedMode(active)
        val endingMode = ringer.mode
        val doNotDisturb = ringer.doNotDisturb
        val remaining = active.filterNot { it.id == sessionId }
        val restoreEnabled = autoRestoreEnabled()

        // Do not close the persisted lease until the required ringer transition succeeds.
        // If Android access has been revoked, keep the session visible so the user can recover it.
        try {
            when {
                remaining.isNotEmpty() && !userChangedMode && endingMode == currentTarget(active) ->
                    applyRingerMode(targetRingerMode(originalMode, remaining.map { it.soundProfile }))
                remaining.isEmpty() && !userChangedMode && restoreEnabled ->
                    applyRingerMode(originalMode)
            }
        } catch (error: Exception) {
            sessions.recordEvent(
                AutomationEventEntity(
                    sessionId = sessionId,
                    eventType = "RESTORATION",
                    sourceType = closing.sourceType,
                    result = "FAILED",
                    details = error.message ?: "The device rejected the ringer-mode restoration."
                )
            )
            throw error
        }

        if (userChangedMode && !closing.userOverride) sessions.updateSession(closing.copy(userOverride = true))
        sessions.setSessionStatus(sessionId, if (reason == "CANCELLED") "CANCELLED" else "COMPLETED")
        if (remaining.isNotEmpty()) {
            if (userChangedMode) {
                remaining.forEach { sessions.updateSession(it.copy(userOverride = true)) }
            } else {
                val nextMode = targetRingerMode(originalMode, remaining.map { it.soundProfile })
                remaining.forEach { sessions.updateSession(it.copy(appliedRingerMode = nextMode)) }
            }
        }

        sessions.recordEvent(
            AutomationEventEntity(
                sessionId = sessionId,
                eventType = "RESTORATION",
                sourceType = closing.sourceType,
                result = when {
                    userChangedMode -> "SKIPPED_USER_OVERRIDE"
                    remaining.isNotEmpty() -> "SESSION_RELEASED"
                    restoreEnabled -> "RESTORED"
                    else -> "RESTORE_DISABLED"
                },
                // History explains why the sound was left alone.
                details = when {
                    !userChangedMode -> reason
                    endingMode == RingerControl.NORMAL -> "NORMAL"
                    doNotDisturb -> "DO_NOT_DISTURB"
                    endingMode == RingerControl.VIBRATE -> "VIBRATE"
                    else -> reason
                }
            )
        )
    }

    private fun userChangedMode(active: List<AutomationSessionEntity>): Boolean =
        active.any { it.userOverride } || ringer.mode > currentTarget(active) ||
            // Quieter than planned: many people silence the phone by habit, and still need the sound back afterwards.
            (ringer.mode < currentTarget(active) && ringer.doNotDisturb)

    private fun currentTarget(active: List<AutomationSessionEntity>): Int =
        targetRingerMode(active.first().originalRingerMode, active.map { it.soundProfile })

    /** Never makes the phone louder than it was before automation started. */
    private fun targetRingerMode(originalMode: Int, profiles: List<String>): Int {
        val requested = if (profiles.any { it == "SILENT" }) RingerControl.SILENT else RingerControl.VIBRATE
        return minOf(originalMode, requested)
    }

    private fun applyRingerMode(mode: Int) {
        val currentMode = ringer.mode
        if (currentMode == mode) return
        if ((currentMode == RingerControl.SILENT || mode == RingerControl.SILENT) && !ringer.canChangeSilent) {
            throw NotificationPolicyAccessRequiredException()
        }
        ringer.mode = mode
        check(ringer.mode == mode) {
            "The device did not accept the requested sound profile."
        }
    }
}
