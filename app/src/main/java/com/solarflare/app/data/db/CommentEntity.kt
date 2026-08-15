package com.solarflare.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "comments",
    foreignKeys = [
        ForeignKey(
            entity = SightingEntity::class,
            parentColumns = ["remoteId"],
            childColumns = ["sightingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sightingId"])]
)
data class CommentEntity(
    @PrimaryKey val id: String,
    val sightingId: String,
    val userId: String,
    val text: String,
    val timestampMillis: Long,
)
