package com.cinebeat.android.data.persistence

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "media_assets",
    indices = [Index(value = ["fileName"], unique = true), Index(value = ["state"])],
)
data class MediaAssetEntity(
    @PrimaryKey val mediaAssetId: String,
    val fileName: String,
    val displayName: String?,
    val declaredMimeType: String?,
    val detectedMimeType: String?,
    val sizeBytes: Long,
    val durationMs: Long?,
    val sampleRateHz: Int?,
    val channelCount: Int?,
    val state: String,
    val createdAtEpochMs: Long,
) {
    companion object {
        const val STATE_IMPORTING = "IMPORTING"
        const val STATE_READY = "READY"
        const val STATE_CLEANUP_PENDING = "CLEANUP_PENDING"
    }
}
