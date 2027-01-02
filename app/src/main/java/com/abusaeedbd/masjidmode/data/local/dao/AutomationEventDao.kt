package com.abusaeedbd.masjidmode.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationEventDao {
    @Query("SELECT * FROM automation_events ORDER BY eventTimestampEpochMillis DESC LIMIT 500")
    fun observeRecent(): Flow<List<AutomationEventEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: AutomationEventEntity): Long
}
