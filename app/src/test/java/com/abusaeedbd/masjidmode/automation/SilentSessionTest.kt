package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.FakeAlarms
import com.abusaeedbd.masjidmode.FakeEventDao
import com.abusaeedbd.masjidmode.FakeNotices
import com.abusaeedbd.masjidmode.FakeRinger
import com.abusaeedbd.masjidmode.FakeSessionDao
import com.abusaeedbd.masjidmode.automation.RingerControl.Companion.NORMAL
import com.abusaeedbd.masjidmode.automation.RingerControl.Companion.SILENT
import com.abusaeedbd.masjidmode.automation.RingerControl.Companion.VIBRATE
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SilentSessionTest {
    private val ringer = FakeRinger()
    private val alarms = FakeAlarms()
    private val notices = FakeNotices()
    private val dao = FakeSessionDao()
    private val events = FakeEventDao()
    private val repository = SessionRepository(dao, events)
    private var clock = System.currentTimeMillis()
    private val sessions = SilentSessionCoordinator(
        SoundStateManager(ringer, repository) { true }, alarms, repository, notices
    ) { clock }

    private suspend fun begin(source: String, profile: String = "SILENT") =
        sessions.begin(source, source, source, profile, 30)

    private fun passMinutes(minutes: Int) {
        clock += minutes * 60_000L
    }

    @Test
    fun silencesThenRestoresOnExpiry() = runBlocking<Unit> {
        begin("PRAYER")
        assertEquals(SILENT, ringer.mode)
        sessions.recover()
        assertEquals(SILENT, ringer.mode)
        passMinutes(31)
        sessions.recover()
        assertEquals(NORMAL, ringer.mode)
        assertTrue(alarms.pending.isEmpty())
    }

    @Test
    fun overlappingSessionsRestoreOnlyAfterTheLast() = runBlocking<Unit> {
        val prayer = begin("PRAYER")
        val mosque = begin("MOSQUE")
        sessions.end(prayer)
        assertEquals(SILENT, ringer.mode)
        sessions.end(mosque)
        assertEquals(NORMAL, ringer.mode)
    }

    @Test
    fun soundTurnedOnByUserIsNotSilencedByTheNextSession() = runBlocking<Unit> {
        begin("MOSQUE")
        ringer.mode = NORMAL
        begin("PRAYER")
        assertEquals(NORMAL, ringer.mode)
    }

    @Test
    fun vibrateProfileNeverMakesASilentPhoneLouder() = runBlocking<Unit> {
        ringer.mode = SILENT
        val id = begin("PRAYER", "VIBRATE")
        assertEquals(SILENT, ringer.mode)
        sessions.end(id)
        assertEquals(SILENT, ringer.mode)
    }

    @Test
    fun endingTheSilentSessionLeavesTheVibrateOneInCharge() = runBlocking<Unit> {
        begin("PRAYER", "VIBRATE")
        val mosque = begin("MOSQUE")
        sessions.end(mosque)
        assertEquals(VIBRATE, ringer.mode)
    }

    @Test
    fun soundReturnsAfterTheUserSilencedAVibratingPhone() = runBlocking<Unit> {
        val prayer = begin("PRAYER", "VIBRATE")
        ringer.mode = SILENT
        // Neither a new session nor the end of one may make it louder while another is running.
        val mosque = begin("MOSQUE", "VIBRATE")
        assertEquals(SILENT, ringer.mode)
        sessions.end(prayer)
        assertEquals(SILENT, ringer.mode)
        sessions.end(mosque)
        assertEquals(NORMAL, ringer.mode)
        assertTrue(dao.rows.values.none { it.userOverride })
    }

    @Test
    fun doNotDisturbIsLeftAlone() = runBlocking<Unit> {
        val id = begin("PRAYER", "VIBRATE")
        ringer.mode = SILENT
        ringer.doNotDisturb = true
        sessions.end(id)
        assertEquals(SILENT, ringer.mode)
        assertEquals("DO_NOT_DISTURB", events.events.last().details)
    }

    @Test
    fun remembersThatTheSoundWasTurnedOn() = runBlocking<Unit> {
        val id = begin("PRAYER", "VIBRATE")
        ringer.mode = NORMAL
        sessions.end(id)
        assertEquals("NORMAL", events.events.last().details)
        assertTrue(dao.rows.getValue(id).userOverride)
    }

    @Test
    fun failedRestoreIsReportedAndRetriedUntilItWorks() = runBlocking<Unit> {
        val id = begin("PRAYER")
        ringer.canChangeSilent = false
        passMinutes(31)
        sessions.recover()
        assertEquals(SILENT, ringer.mode)
        assertEquals(1, notices.problems.size)
        assertEquals(clock + SilentSessionCoordinator.RETRY_MILLIS, alarms.pending[id])

        ringer.canChangeSilent = true
        sessions.recover()
        assertEquals(NORMAL, ringer.mode)
        assertTrue(alarms.pending.isEmpty())
    }

    @Test
    fun leavingTheMosqueIsNotRecordedAsAUserCancel() = runBlocking<Unit> {
        sessions.leave(begin("MOSQUE"))
        assertEquals("COMPLETED", dao.rows.values.single().status)
        sessions.end(begin("MOSQUE"))
        assertEquals("CANCELLED", dao.rows.values.last().status)
    }

    @Test
    fun doesNotStartWithoutExactAlarms() = runBlocking<Unit> {
        alarms.exactAllowed = false
        val error = runCatching { begin("PRAYER") }.exceptionOrNull()
        assertTrue(error is ExactAlarmPermissionRequiredException)
        assertEquals(NORMAL, ringer.mode)
    }
}
