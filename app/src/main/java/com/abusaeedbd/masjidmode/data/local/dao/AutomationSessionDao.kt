package com.abusaeedbd.masjidmode.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationSessionDao {
    @Query("SELECT * FROM automation_sessions WHERE status = 'ACTIVE' ORDER BY startedAtEpochMillis")
    fun observeActive(): Flow<List<AutomationSessionEntity>>

    @Query("SELECT * FROM automation_sessions ORDER BY startedAtEpochMillis DESC LIMIT 200")
    fun observeRecent(): Flow<List<AutomationSessionEntity>>

    @Query("SELECT * FROM automation_sessions WHERE status = 'ACTIVE' ORDER BY startedAtEpochMillis")
    suspend fun getActive(): List<AutomationSessionEntity>

    @Query("SELECT * FROM automation_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AutomationSessionEntity?

    @Query("SELECT * FROM automation_sessions WHERE sourceId = :sourceId ORDER BY id DESC LIMIT 1")
    suspend fun getLatestForSource(sourceId: String): AutomationSessionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(session: AutomationSessionEntity): Long

    @Update
    suspend fun update(session: AutomationSessionEntity)

    @Query("UPDATE automation_sessions SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)
}
