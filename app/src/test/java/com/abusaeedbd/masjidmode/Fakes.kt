package com.abusaeedbd.masjidmode

import com.abusaeedbd.masjidmode.automation.RestoreAlarms
import com.abusaeedbd.masjidmode.automation.RingerControl
import com.abusaeedbd.masjidmode.automation.SessionNotices
import com.abusaeedbd.masjidmode.data.local.dao.AutomationEventDao
import com.abusaeedbd.masjidmode.data.local.dao.AutomationSessionDao
import com.abusaeedbd.masjidmode.data.local.dao.PrayerScheduleDao
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.data.local.entity.PrayerScheduleEntity
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

class FakeRinger(override var mode: Int = RingerControl.NORMAL) : RingerControl {
    override var canChangeSilent = true
    override var doNotDisturb = false
}

class FakeAlarms : RestoreAlarms {
    val pending = mutableMapOf<Long, Long>()
    var exactAllowed = true
    override fun canScheduleExactAlarms() = exactAllowed
    override fun scheduleRestore(sessionId: Long, expiresAtEpochMillis: Long) {
        pending[sessionId] = expiresAtEpochMillis
    }
    override fun cancelRestore(sessionId: Long) {
        pending.remove(sessionId)
    }
}

class FakeNotices : SessionNotices {
    val problems = mutableListOf<Throwable>()
    override suspend fun sessionsChanged() = Unit
    override suspend fun problem(error: Throwable) {
        problems += error
    }
    val missed = mutableListOf<String>()
    override suspend fun missed(prayerName: String) {
        missed += prayerName
    }
}

class FakeSessionDao : AutomationSessionDao {
    val rows = linkedMapOf<Long, AutomationSessionEntity>()
    override fun observeActive() = flow { emit(getActive()) }
    override fun observeRecent() = flow { emit(rows.values.toList()) }
    override suspend fun getActive() = rows.values.filter { it.status == "ACTIVE" }
    override suspend fun getById(id: Long) = rows[id]
    override suspend fun getLatestForSource(sourceId: String) = rows.values.lastOrNull { it.sourceId == sourceId }
    override suspend fun insert(session: AutomationSessionEntity): Long {
        val id = rows.size + 1L
        rows[id] = session.copy(id = id)
        return id
    }
    override suspend fun update(session: AutomationSessionEntity) {
        rows[session.id] = session
    }
    override suspend fun setStatus(id: Long, status: String) {
        rows[id] = rows.getValue(id).copy(status = status)
    }
}

class FakeEventDao : AutomationEventDao {
    val events = mutableListOf<AutomationEventEntity>()
    override fun observeRecent() = flowOf(emptyList<AutomationEventEntity>())
    override suspend fun insert(event: AutomationEventEntity): Long {
        events += event
        return events.size.toLong()
    }
}

class FakeScheduleDao : PrayerScheduleDao {
    private var nextId = 0L
    val rows = mutableListOf<PrayerScheduleEntity>()
    override fun observeDailyTemplates() = flow { emit(getDailyTemplates()) }
    override fun observeOverrides(date: String) = flow { emit(getOverrides(date)) }
    override suspend fun getOverrides(date: String) = rows.filter { it.scheduleDate == date }
    override suspend fun getDailyTemplates() = rows.filter { it.scheduleDate == "" }
    override suspend fun getById(id: Long) = rows.find { it.id == id }
    override suspend fun upsert(schedule: PrayerScheduleEntity): Long {
        rows.removeAll {
            it.id == schedule.id || (it.prayerName == schedule.prayerName && it.scheduleDate == schedule.scheduleDate)
        }
        val id = if (schedule.id == 0L) ++nextId else schedule.id
        rows += schedule.copy(id = id)
        return id
    }
    override suspend fun insertDefaults(schedules: List<PrayerScheduleEntity>) = schedules.forEach { upsert(it) }
    override suspend fun update(schedule: PrayerScheduleEntity) {
        rows.replaceAll { if (it.id == schedule.id) schedule else it }
    }
    override suspend fun updateAllSoundProfiles(profile: String, updatedAt: Long) {
        rows.replaceAll { it.copy(soundProfile = profile) }
    }
    override suspend fun deleteDatedRows(prayerName: String) {
        rows.removeAll { it.prayerName == prayerName && it.scheduleDate != "" }
    }
    override suspend fun deleteRowsBefore(date: String) {
        rows.removeAll { it.scheduleDate != "" && it.scheduleDate < date }
    }
}
