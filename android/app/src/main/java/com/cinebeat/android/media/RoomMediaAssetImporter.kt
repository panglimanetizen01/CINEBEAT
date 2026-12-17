package com.cinebeat.android.media

import android.content.ContentResolver
import android.net.Uri
import androidx.room.withTransaction
import com.cinebeat.android.data.persistence.CinebeatDatabase
import com.cinebeat.android.data.persistence.MediaAssetEntity
import java.io.File
import java.util.UUID

/**
 * Coordinates the crash-safe import state machine:
 * IMPORTING row -> bounded private copy -> decoder probe -> READY + project link.
 */
class RoomMediaAssetImporter(
    contentResolver: ContentResolver,
    private val database: CinebeatDatabase,
    private val mediaStore: AppPrivateMediaStore,
    private val validator: AudioMediaValidator = AndroidAudioDecoderValidator(),
    private val nowEpochMs: () -> Long = System::currentTimeMillis,
) {
    private val documentImporter = AndroidMediaAssetImporter(contentResolver, mediaStore)

    suspend fun import(
        projectId: String,
        projectAssetId: String,
        uri: Uri,
        maximumBytes: Long,
    ): MediaAssetEntity {
        require(maximumBytes > 0L) { "maximumBytes must be positive" }
        val dao = database.mediaAssetDao()
        if (dao.findProjectAssetLink(projectId, projectAssetId) == null) {
            throw ProjectAssetReferenceNotFoundException(projectId, projectAssetId)
        }

        val mediaAssetId = UUID.randomUUID().toString()
        val fileName = "$mediaAssetId.media"
        val createdAtEpochMs = nowEpochMs()
        dao.insertAsset(
            MediaAssetEntity(
                mediaAssetId = mediaAssetId,
                fileName = fileName,
                displayName = null,
                declaredMimeType = null,
                detectedMimeType = null,
                sizeBytes = 0L,
                durationMs = null,
                sampleRateHz = null,
                channelCount = null,
                state = MediaAssetEntity.STATE_IMPORTING,
                createdAtEpochMs = createdAtEpochMs,
            ),
        )

        var committed = false
        try {
            val imported = documentImporter.import(uri, maximumBytes, mediaAssetId)
            val decoded = validator.validate(mediaStore.resolve(imported.fileName))
            var previousAssetId: String? = null

            database.withTransaction {
                val currentLink = dao.findProjectAssetLink(projectId, projectAssetId)
                    ?: throw ProjectAssetReferenceNotFoundException(projectId, projectAssetId)
                previousAssetId = currentLink.mediaAssetId

                val readyRows = dao.markAssetReady(
                    mediaAssetId = mediaAssetId,
                    displayName = imported.displayName,
                    declaredMimeType = imported.declaredMimeType,
                    detectedMimeType = decoded.mimeType,
                    sizeBytes = imported.copiedSizeBytes,
                    durationMs = decoded.durationMs,
                    sampleRateHz = decoded.sampleRateHz,
                    channelCount = decoded.channelCount,
                )
                check(readyRows == 1) { "Import registry row was not in IMPORTING state" }

                val linkedRows = dao.attachAssetToProjectReference(projectId, projectAssetId, mediaAssetId)
                check(linkedRows == 1) { "Project asset reference changed during import" }

                previousAssetId?.takeIf { it != mediaAssetId }?.let {
                    dao.markUnreferencedForCleanup(listOf(it))
                }
            }
            committed = true
            return MediaAssetEntity(
                mediaAssetId = mediaAssetId,
                fileName = imported.fileName,
                displayName = imported.displayName,
                declaredMimeType = imported.declaredMimeType,
                detectedMimeType = decoded.mimeType,
                sizeBytes = imported.copiedSizeBytes,
                durationMs = decoded.durationMs,
                sampleRateHz = decoded.sampleRateHz,
                channelCount = decoded.channelCount,
                state = MediaAssetEntity.STATE_READY,
                createdAtEpochMs = createdAtEpochMs,
            )
        } catch (error: Exception) {
            if (!committed) {
                val fileRemoved = runCatching {
                    val file: File = mediaStore.resolve(fileName)
                    !file.exists() || mediaStore.delete(fileName)
                }.getOrDefault(false)
                runCatching {
                    if (fileRemoved) {
                        val deleted = dao.deleteIfUnreferenced(mediaAssetId)
                        if (deleted == 0) dao.markCleanupPending(mediaAssetId)
                    } else {
                        dao.markCleanupPending(mediaAssetId)
                    }
                }
            }
            throw error
        }
    }
}

class ProjectAssetReferenceNotFoundException(projectId: String, projectAssetId: String) :
    IllegalArgumentException("Project '$projectId' does not reference asset '$projectAssetId'")
