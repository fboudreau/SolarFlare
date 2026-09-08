package com.solarflare.app.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.storage
import com.solarflare.app.data.db.CommentDao
import com.solarflare.app.data.db.CommentEntity
import com.solarflare.app.data.db.SightingDao
import com.solarflare.app.data.db.SightingEntity
import com.solarflare.app.data.model.Comment
import com.solarflare.app.data.model.Sighting
import com.solarflare.app.util.NetworkUtils.retryIO
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Handles sightings data flow between Room (local cache) and Firebase (cloud).
 */
class SightingRepository(
    private val sightingDao: SightingDao,
    private val commentDao: CommentDao
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val firestore = Firebase.firestore
    private val auth = Firebase.auth
    private val storage = Firebase.storage.apply {
        Log.d("SightingRepository", "Using Storage Bucket: ${reference.bucket}")
    }
    private val sightingsCollection = firestore.collection("sightings")
    private val profilesCollection = firestore.collection("profiles")

    fun observeAll(): Flow<List<Sighting>> {
        return sightingDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun uploadSighting(sighting: Sighting, imageBytes: ByteArray) = retryIO {
        try {
            val fileName = "${UUID.randomUUID()}.jpg"
            val storageRef = storage.reference.child("sightings/$fileName")

            // 1. Upload to Storage
            Log.d("SightingRepository", "Starting image upload: $fileName")
            storageRef.putBytes(imageBytes).await()
            val downloadUrl = storageRef.downloadUrl.await().toString()
            Log.d("SightingRepository", "Image uploaded successfully: $downloadUrl")

            // 2. Prepare Firestore document
            val remoteDoc = sightingsCollection.document()
            val data = mapOf(
                "userId" to sighting.userId,
                "lat" to sighting.lat,
                "lng" to sighting.lng,
                "timestampMillis" to sighting.timestampMillis,
                "imageUrl" to downloadUrl,
                "kpAtCapture" to sighting.kpAtCapture,
                "reportCount" to 0
            )

            // 3. Save to Firestore
            Log.d("SightingRepository", "Saving metadata to Firestore...")
            remoteDoc.set(data).await()
            Log.d("SightingRepository", "Sighting saved to cloud with ID: ${remoteDoc.id}")

            // 4. Cache in Room (marked as synced)
            sightingDao.insert(
                SightingEntity(
                    remoteId = remoteDoc.id,
                    userId = sighting.userId,
                    lat = sighting.lat,
                    lng = sighting.lng,
                    timestampMillis = sighting.timestampMillis,
                    localImagePath = "",
                    remoteImageUrl = downloadUrl,
                    kpAtCapture = sighting.kpAtCapture,
                    synced = true
                )
            )
        } catch (e: Exception) {
            Log.e("SightingRepository", "Error uploading sighting", e)
            throw e
        }
    }

    /**
     * Syncs remote Firestore sightings into the local Room database.
     * Call this on app/viewmodel init to get latest crowdsourced data.
     */
    fun syncRemoteSightings() {
        sightingsCollection.addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null) return@addSnapshotListener

            val entities = snapshot.documents.mapNotNull { doc ->
                try {
                    val reportCount = doc.getLong("reportCount") ?: 0
                    if (reportCount >= 3) return@mapNotNull null

                    SightingEntity(
                        remoteId = doc.id,
                        userId = doc.getString("userId") ?: "",
                        lat = (doc.get("lat") as? Number)?.toDouble() ?: 0.0,
                        lng = (doc.get("lng") as? Number)?.toDouble() ?: 0.0,
                        timestampMillis = (doc.get("timestampMillis") as? Number)?.toLong() ?: 0L,
                        localImagePath = "",
                        remoteImageUrl = doc.getString("imageUrl") ?: "",
                        kpAtCapture = (doc.get("kpAtCapture") as? Number)?.toDouble() ?: 0.0,
                        reportCount = reportCount.toInt(),
                        synced = true
                    )
                } catch (e: Exception) {
                    null
                }
            }
            
            // In a production app, we'd launch this on a background scope.
            // For MVP simplicity, we use the listener's thread context.
            // SightingDao.insertAll uses REPLACE strategy.
            scope.launch {
                sightingDao.insertAll(entities)
            }
        }
    }

    /**
     * Observes comments for a specific sighting, including real-time updates.
     */
    fun observeComments(sightingId: String): Flow<List<Comment>> {
        // Start listening to Firestore sub-collection for this sighting
        sightingsCollection.document(sightingId).collection("comments")
            .addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                val comments = snapshot.documents.mapNotNull { doc ->
                    CommentEntity(
                        id = doc.id,
                        sightingId = sightingId,
                        userId = doc.getString("userId") ?: "",
                        text = doc.getString("text") ?: "",
                        timestampMillis = doc.getLong("timestampMillis") ?: 0L
                    )
                }
                scope.launch {
                    commentDao.insertAll(comments)
                }
            }

        return commentDao.observeCommentsForSighting(sightingId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun addComment(sightingId: String, text: String) = retryIO {
        val userId = auth.currentUser?.uid ?: return@retryIO
        val data = mapOf(
            "userId" to userId,
            "text" to text,
            "timestampMillis" to System.currentTimeMillis()
        )
        sightingsCollection.document(sightingId).collection("comments").add(data).await()
    }

    suspend fun reportSighting(sightingId: String) = retryIO {
        sightingsCollection.document(sightingId)
            .update("reportCount", FieldValue.increment(1))
            .await()
    }

    suspend fun deleteSighting(sighting: Sighting) = retryIO {
        // Only the owner can delete (enforced by Firebase Rules later)
        if (sighting.id.isNotEmpty()) {
            sightingsCollection.document(sighting.id).delete().await()
            sightingDao.deleteByRemoteId(sighting.id)
        }
    }

    suspend fun updateDisplayName(name: String) = retryIO {
        val userId = auth.currentUser?.uid ?: return@retryIO
        profilesCollection.document(userId).set(mapOf("displayName" to name)).await()
    }

    suspend fun getDisplayName(userId: String): String? = runCatching {
        retryIO {
            profilesCollection.document(userId).get().await().getString("displayName")
        }
    }.getOrNull()

    private fun SightingEntity.toDomain() = Sighting(
        id = remoteId ?: localId.toString(),
        userId = userId,
        lat = lat,
        lng = lng,
        timestampMillis = timestampMillis,
        imageUrl = remoteImageUrl ?: "file://$localImagePath",
        kpAtCapture = kpAtCapture,
        reportCount = reportCount
    )

    private fun CommentEntity.toDomain() = Comment(
        id = id,
        sightingId = sightingId,
        userId = userId,
        text = text,
        timestampMillis = timestampMillis
    )
}
