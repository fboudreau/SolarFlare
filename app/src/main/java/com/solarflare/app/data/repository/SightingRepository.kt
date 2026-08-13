package com.solarflare.app.data.repository

import com.solarflare.app.data.db.SightingDao
import com.solarflare.app.data.db.SightingEntity
import com.solarflare.app.data.model.Sighting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SightingRepository(private val sightingDao: SightingDao) {

    fun observeAll(): Flow<List<Sighting>> {
        return sightingDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun saveSighting(sighting: Sighting, localPath: String) {
        sightingDao.insert(
            SightingEntity(
                lat = sighting.lat,
                lng = sighting.lng,
                timestampMillis = sighting.timestampMillis,
                localImagePath = localPath,
                kpAtCapture = sighting.kpAtCapture,
                synced = false
            )
        )
    }

    private fun SightingEntity.toDomain() = Sighting(
        id = localId.toString(),
        lat = lat,
        lng = lng,
        timestampMillis = timestampMillis,
        imageUrl = remoteImageUrl ?: "file://$localImagePath",
        kpAtCapture = kpAtCapture
    )
}
