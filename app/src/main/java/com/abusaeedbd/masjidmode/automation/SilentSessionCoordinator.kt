package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import kotlinx.coroutines.flow.first

class ExactAlarmPermissionRequiredException :
    IllegalStateException("Allow exact alarms before enabling automatic Silent Mode.")

class SilentSessionCoordinator(
    private val soundStateManager: SoundStateManager,
    private val alarmScheduler: AutomationAlarmScheduler,
    private val sessions: SessionRepository,
    private val settings: SettingsDataStore
) {
    suspend fun begin(
        sourceType: String,
        sourceId: String,
        sourceLabel: String,
        soundProfile: String,
        durationMinutes: Int
    ): Long {
        check(settings.settings.first().autoRestoreEnabled) {
            "Automatic restoration must remain enabled for safe Silent Mode sessions."
        }
        if (!alarmScheduler.canScheduleExactAlarms()) throw ExactAlarmPermissionRequiredException()

        val id = soundStateManager.startSession(
            sourceType = sourceType,
            sourceId = sourceId,
            sourceLabel = sourceLabel,
            soundProfile = soundProfile,
            durationMinutes = durationMinutes
        )
        val session = sessions.activeSessionSnapshot().firstOrNull { it.id == id }
        val scheduled = session != null && alarmScheduler.scheduleRestore(id, session.expiresAtEpochMillis)
        if (!scheduled) {
            soundStateManager.endSession(id, reason = "RESTORE_ALARM_UNAVAILABLE")
            alarmScheduler.cancelRestore(id)
            throw IllegalStateException("The restore alarm could not be scheduled; Silent Mode was rolled back.")
        }
        return id
    }

    suspend fun end(sessionId: Long) {
        // Keep the deadline alarm until the sound-state transition succeeds.
        // If Android blocks restoration, the active session and its retry deadline remain intact.
        soundStateManager.endSession(sessionId, reason = "CANCELLED")
        alarmScheduler.cancelRestore(sessionId)
    }
}
