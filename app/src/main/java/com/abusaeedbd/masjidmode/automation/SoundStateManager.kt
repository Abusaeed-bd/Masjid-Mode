package com.abusaeedbd.masjidmode.automation

import android.content.Context
import android.media.AudioManager
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns all ringer-mode mutations. Sessions act as leases: the original mode is captured once
 * and restored only after the final lease ends, unless the user has changed the mode manually.
 */
class SoundStateManager(
    context: Context,
    private val sessions: SessionRepository,
    private val settings: SettingsDataStore
) {
    private val audioManager = context.applicationContext.getSystemService(AudioManager::class.java)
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

        val preferences = settings.settings.first()
        check(preferences.autoRestoreEnabled) {
            "Automatic restoration is disabled. Enable it before starting Silent Mode."
        }

        val now = System.currentTimeMillis()
        val active = sessions.activeSessionSnapshot()
        val originalMode = active.firstOrNull()?.originalRingerMode ?: audioManager.ringerMode
        val hasOverride = active.any { it.userOverride }
        val targetMode = desiredRingerMode(active.map { it.soundProfile } + soundProfile)

        val session = AutomationSessionEntity(
            sourceType = sourceType,
            sourceId = sourceId,
            sourceLabel = sourceLabel,
            soundProfile = soundProfile,
            originalRingerMode = originalMode,
            appliedRingerMode = if (hasOverride) audioManager.ringerMode else targetMode,
            startedAtEpochMillis = now,
            expiresAtEpochMillis = now + durationMinutes * 60_000L,
            userOverride = hasOverride
        )
        val id = sessions.insertSession(session)

        if (!hasOverride) {
            try {
                applyRingerMode(targetMode)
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
        val expectedMode = desiredRingerMode(active.map { it.soundProfile })
        val userChangedMode = active.any { it.userOverride } || audioManager.ringerMode != expectedMode

        sessions.setSessionStatus(sessionId, if (reason == "CANCELLED") "CANCELLED" else "COMPLETED")
        val remaining = active.filterNot { it.id == sessionId }

        if (remaining.isNotEmpty()) {
            if (userChangedMode) {
                remaining.forEach { sessions.updateSession(it.copy(userOverride = true)) }
            } else {
                val nextMode = desiredRingerMode(remaining.map { it.soundProfile })
                applyRingerMode(nextMode)
                remaining.forEach { sessions.updateSession(it.copy(appliedRingerMode = nextMode)) }
            }
        } else {
            val shouldRestore = !userChangedMode && settings.settings.first().autoRestoreEnabled
            if (shouldRestore) applyRingerMode(originalMode)
        }

        sessions.recordEvent(
            AutomationEventEntity(
                sessionId = sessionId,
                eventType = "RESTORATION",
                sourceType = closing.sourceType,
                result = when {
                    userChangedMode -> "SKIPPED_USER_OVERRIDE"
                    remaining.isNotEmpty() -> "SESSION_RELEASED"
                    settings.settings.first().autoRestoreEnabled -> "RESTORED"
                    else -> "RESTORE_DISABLED"
                },
                details = reason
            )
        )
    }

    /** Called by the system ringer-mode broadcast receiver. Never fights a user-initiated change. */
    suspend fun noteExternalRingerModeChange(currentMode: Int) = mutex.withLock {
        val active = sessions.activeSessionSnapshot()
        if (active.isEmpty()) return@withLock
        val expected = desiredRingerMode(active.map { it.soundProfile })
        if (currentMode != expected && active.none { it.userOverride }) {
            active.forEach { sessions.updateSession(it.copy(userOverride = true)) }
            sessions.recordEvent(
                AutomationEventEntity(
                    eventType = "USER_OVERRIDE",
                    sourceType = "DEVICE",
                    result = "RESPECTED",
                    details = "The user changed the ringer mode while an automation session was active."
                )
            )
        }
    }

    private fun desiredRingerMode(profiles: List<String>): Int =
        if (profiles.any { it == "SILENT" }) AudioManager.RINGER_MODE_SILENT
        else AudioManager.RINGER_MODE_VIBRATE

    private fun applyRingerMode(mode: Int) {
        audioManager.ringerMode = mode
        check(audioManager.ringerMode == mode) {
            "The device did not accept the requested sound profile."
        }
    }
}
