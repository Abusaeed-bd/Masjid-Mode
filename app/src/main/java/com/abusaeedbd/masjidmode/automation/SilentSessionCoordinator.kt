package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ExactAlarmPermissionRequiredException :
    IllegalStateException("Allow exact alarms before enabling automatic Silent Mode.")

interface RestoreAlarms {
    fun canScheduleExactAlarms(): Boolean
    fun scheduleRestore(sessionId: Long, expiresAtEpochMillis: Long)
    fun cancelRestore(sessionId: Long)
}

interface SessionNotices {
    suspend fun sessionsChanged()
    suspend fun problem(error: Throwable)
    suspend fun missed(prayerName: String)
}

/** The only entry point for starting and ending quiet sessions, so alarms, sound and notification stay in step. */
class SilentSessionCoordinator(
    private val soundStateManager: SoundStateManager,
    private val alarms: RestoreAlarms,
    private val sessions: SessionRepository,
    private val notices: SessionNotices,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val prayerMutex = Mutex()

    suspend fun begin(
        sourceType: String,
        sourceId: String,
        sourceLabel: String,
        soundProfile: String,
        durationMinutes: Int
    ): Long {
        // A session left over from a failed restore must not become the baseline for a new one.
        recover()
        if (!alarms.canScheduleExactAlarms()) throw ExactAlarmPermissionRequiredException()

        val id = soundStateManager.startSession(sourceType, sourceId, sourceLabel, soundProfile, durationMinutes)
        sessions.activeSessionSnapshot().firstOrNull { it.id == id }
            ?.let { alarms.scheduleRestore(id, it.expiresAtEpochMillis) }
        notices.sessionsChanged()
        return id
    }

    /** The alarm and the overdue check may both try to start the same prayer; only the first one does. */
    suspend fun beginPrayer(sourceId: String, prayerName: String, soundProfile: String, durationMinutes: Int) =
        prayerMutex.withLock {
            if (sessions.latestForSource(sourceId)?.status != "ACTIVE") {
                begin("PRAYER", sourceId, prayerName, soundProfile, durationMinutes)
            }
        }

    /** Ended by the user. Throws when Android refuses, after arranging a retry. */
    suspend fun end(sessionId: Long) = finish(sessionId, "CANCELLED")

    suspend fun endAll() = sessions.activeSessionSnapshot().forEach { end(it.id) }

    /** Ended by leaving the mosque. */
    suspend fun leave(sessionId: Long) {
        // History should show when it really ended.
        sessions.activeSessionSnapshot().firstOrNull { it.id == sessionId }
            ?.let { sessions.updateSession(it.copy(expiresAtEpochMillis = now())) }
        runCatching { finish(sessionId, "LEFT_MOSQUE") }
    }

    /** Ends overdue sessions and re-arms the rest. Safe to call at any time. */
    suspend fun recover() {
        sessions.activeSessionSnapshot().forEach { session ->
            if (session.expiresAtEpochMillis <= now()) {
                runCatching { finish(session.id, "EXPIRED") }
            } else {
                alarms.scheduleRestore(session.id, session.expiresAtEpochMillis)
            }
        }
        notices.sessionsChanged()
    }

    private suspend fun finish(sessionId: Long, reason: String) {
        try {
            soundStateManager.endSession(sessionId, reason)
        } catch (error: Exception) {
            // Never leave the phone silent without trying again and telling the user.
            alarms.scheduleRestore(sessionId, now() + RETRY_MILLIS)
            notices.problem(error)
            throw error
        }
        alarms.cancelRestore(sessionId)
        notices.sessionsChanged()
    }

    companion object {
        const val RETRY_MILLIS = 5 * 60_000L
    }
}
