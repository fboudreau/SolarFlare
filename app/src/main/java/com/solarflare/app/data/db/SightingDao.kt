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

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SightingEntity): Long

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SightingEntity>)

    @Update
    suspend fun update(entity: SightingEntity)

    @Query("DELETE FROM sightings WHERE remoteId = :remoteId")
    suspend fun deleteByRemoteId(remoteId: String)
}
