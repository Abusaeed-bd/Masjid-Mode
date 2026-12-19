package com.abusaeedbd.masjidmode.data.repository

import com.abusaeedbd.masjidmode.data.local.dao.MosqueDao
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import kotlinx.coroutines.flow.Flow

class MosqueRepository(private val dao: MosqueDao) {
    val mosques: Flow<List<MosqueEntity>> = dao.observeAll()

    suspend fun add(mosque: MosqueEntity): Long {
        require(mosque.name.isNotBlank()) { "Mosque name cannot be blank." }
        require(mosque.geofenceRadiusMeters in 50f..1000f) { "Radius must be between 50m and 1000m." }
        val coordinatesPresent = mosque.latitude != null && mosque.longitude != null
        require(!coordinatesPresent || (mosque.latitude in -90.0..90.0 && mosque.longitude in -180.0..180.0))
        return dao.insert(mosque)
    }

    suspend fun update(mosque: MosqueEntity) {
        require(mosque.name.isNotBlank())
        dao.update(mosque)
    }

    suspend fun getById(id: Long): MosqueEntity? = dao.getById(id)
    suspend fun getByQrCodeId(codeId: String): MosqueEntity? = dao.getByQrCodeId(codeId)
    suspend fun getByNfcTagId(tagId: String): MosqueEntity? = dao.getByNfcTagId(tagId)
    suspend fun enabledMosques(): List<MosqueEntity> = dao.getEnabled()

    suspend fun remove(id: Long) = dao.deleteById(id)
}
