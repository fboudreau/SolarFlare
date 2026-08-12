package com.solarflare.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SightingDao {

    @Query("SELECT * FROM sightings ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<SightingEntity>>

    @Query("SELECT * FROM sightings WHERE synced = 0")
    suspend fun getUnsynced(): List<SightingEntity>

    @Insert
    suspend fun insert(entity: SightingEntity): Long

    @Update
    suspend fun update(entity: SightingEntity)
}
