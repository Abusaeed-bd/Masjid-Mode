package com.abusaeedbd.masjidmode.automation

import com.abusaeedbd.masjidmode.FakeAlarms
import com.abusaeedbd.masjidmode.FakeEventDao
import com.abusaeedbd.masjidmode.FakeNotices
import com.abusaeedbd.masjidmode.FakeRinger
import com.abusaeedbd.masjidmode.FakeSessionDao
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverduePrayersTest {
    private val ringer = FakeRinger()
    private val notices = FakeNotices()
    private val sessions = FakeSessionDao()
    private val events = FakeEventDao()
    private val repository = SessionRepository(sessions, events)
    private val silent = SilentSessionCoordinator(SoundStateManager(ringer, repository) { true }, FakeAlarms(), repository, notices)
    private val overdue = OverduePrayers(repository, silent, notices)

    private fun planned(minutesAgo: Int, prayer: String = "FAJR") =
        PlannedPrayer("2026-12-29", prayer, System.currentTimeMillis() - minutesAgo * 60_000L, 30, "SILENT")

    @Test
    fun goesQuietForTheRemainingTime() = runBlocking<Unit> {
        overdue.handle(listOf(planned(10)))
        val session = sessions.rows.values.single()
        assertEquals(RingerControl.SILENT, ringer.mode)
        assertEquals(20, ((session.expiresAtEpochMillis - session.startedAtEpochMillis) / 60_000).toInt())
        assertTrue(notices.missed.isEmpty())
    }

    @Test
    fun reportsAPrayerThatIsOver() = runBlocking<Unit> {
        overdue.handle(listOf(planned(300, "FAJR"), planned(45, "DHUHR")))
        assertEquals(RingerControl.NORMAL, ringer.mode)
        assertEquals(listOf("FAJR", "DHUHR"), events.events.map { it.details })
        assertEquals(listOf("DHUHR"), notices.missed)
    }

    @Test
    fun leavesAPrayerThatWorkedOrWasEndedByTheUserAlone() = runBlocking<Unit> {
        val prayer = planned(0)
        silent.beginPrayer(prayer.sourceId, "FAJR", "SILENT", 30)
        silent.beginPrayer(prayer.sourceId, "FAJR", "SILENT", 30)
        assertEquals(1, sessions.rows.size)
        silent.endAll()
        overdue.handle(listOf(prayer))
        assertEquals(1, sessions.rows.size)
        assertEquals(RingerControl.NORMAL, ringer.mode)
        assertTrue(notices.missed.isEmpty())
    }

    @Test
    fun plannedPrayerSurvivesStorage() {
        val prayer = planned(5)
        assertEquals(prayer, PlannedPrayer.decode(prayer.encode()))
        assertEquals(null, PlannedPrayer.decode("broken"))
    }
}
