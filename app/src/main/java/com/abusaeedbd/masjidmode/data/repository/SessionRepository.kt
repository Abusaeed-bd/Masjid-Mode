package com.abusaeedbd.masjidmode.data.repository

import com.abusaeedbd.masjidmode.data.local.dao.AutomationEventDao
import com.abusaeedbd.masjidmode.data.local.dao.AutomationSessionDao
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import kotlinx.coroutines.flow.Flow

class SessionRepository(
    private val sessionDao: AutomationSessionDao,
    private val eventDao: AutomationEventDao
) {
    val activeSessions: Flow<List<AutomationSessionEntity>> = sessionDao.observeActive()
    val recentSessions: Flow<List<AutomationSessionEntity>> = sessionDao.observeRecent()
    val recentEvents: Flow<List<AutomationEventEntity>> = eventDao.observeRecent()

    suspend fun activeSessionSnapshot(): List<AutomationSessionEntity> = sessionDao.getActive()
    suspend fun latestForSource(sourceId: String): AutomationSessionEntity? = sessionDao.getLatestForSource(sourceId)
    suspend fun insertSession(session: AutomationSessionEntity): Long = sessionDao.insert(session)
    suspend fun updateSession(session: AutomationSessionEntity) = sessionDao.update(session)

    suspend fun setSessionStatus(id: Long, status: String) {
        require(status in setOf("ACTIVE", "COMPLETED", "CANCELLED", "FAILED"))
        sessionDao.setStatus(id, status)
    }

    suspend fun recordEvent(event: AutomationEventEntity): Long = eventDao.insert(event)
}
