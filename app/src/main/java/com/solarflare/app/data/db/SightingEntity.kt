package com.solarflare.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local cache of sightings, and also the offline upload queue:
 * `synced = false` rows are ones captured while offline, waiting for
 * SightingUploadWorker to push them to Firestore/Storage.
 */
@Entity(
    tableName = "sightings",
    indices = [Index(value = ["remoteId"], unique = true)]
)
data class SightingEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val remoteId: String? = null,
    val userId: String, // Store UID to track ownership locally
    val lat: Double,
    val lng: Double,
    val timestampMillis: Long,
    val localImagePath: String,
    val remoteImageUrl: String? = null,
    val kpAtCapture: Double,
    val reportCount: Int = 0,
    val synced: Boolean = false,
)
