package com.abusaeedbd.masjidmode.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MosqueDao {
    @Query("SELECT * FROM mosques ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<MosqueEntity>>

    @Query("SELECT * FROM mosques WHERE isEnabled = 1")
    suspend fun getEnabled(): List<MosqueEntity>

    @Query("SELECT * FROM mosques WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MosqueEntity?

    @Query("SELECT * FROM mosques WHERE qrCodeId = :codeId LIMIT 1")
    suspend fun getByQrCodeId(codeId: String): MosqueEntity?

    @Query("SELECT * FROM mosques WHERE nfcTagId = :tagId LIMIT 1")
    suspend fun getByNfcTagId(tagId: String): MosqueEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(mosque: MosqueEntity): Long

    @Update
    suspend fun update(mosque: MosqueEntity)

    @Query("DELETE FROM mosques WHERE id = :id")
    suspend fun deleteById(id: Long)
}
