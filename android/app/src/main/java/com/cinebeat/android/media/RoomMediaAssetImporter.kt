package com.cinebeat.android.media

import android.net.Uri
import androidx.room.withTransaction
import com.cinebeat.android.data.persistence.CinebeatDatabase
import com.cinebeat.android.data.persistence.MediaAssetEntity
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Coordinates the crash-safe import state machine:
 * IMPORTING row -> bounded private copy -> decoder probe -> READY unlinked asset.
 * RoomProjectRepository later commits the project document and project link atomically.
 */
class RoomMediaAssetImporter(
    private val documentImporter: SelectedMediaDocumentImporter,
    private val database: CinebeatDatabase,
    private val mediaStore: AppPrivateMediaStore,
    private val validator: AudioMediaValidator = AndroidAudioDecoderValidator(),
    private val nowEpochMs: () -> Long = { System.currentTimeMillis() },
) {

    suspend fun import(
        projectId: String,
        uri: Uri,
        maximumBytes: Long,
        control: MediaImportControl = MediaImportControl.NONE,
    ): MediaAssetEntity {
        require(maximumBytes > 0L) { "maximumBytes must be positive" }
        control.ensureActive()
        val dao = database.mediaAssetDao()
        if (database.projectDao().findById(projectId) == null) {
            throw ProjectNotFoundForMediaImportException(projectId)
        }

        val mediaAssetId = UUID.randomUUID().toString()
        val fileName = "$mediaAssetId.media"
        val createdAtEpochMs = nowEpochMs()
        var committed = false
        try {
            control.ensureActive()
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
            control.ensureActive()
            val imported = when (documentImporter) {
                is CancellableSelectedMediaDocumentImporter ->
                    documentImporter.import(uri, maximumBytes, mediaAssetId, control)
                else -> documentImporter.import(uri, maximumBytes, mediaAssetId).also { control.ensureActive() }
            }
            control.ensureActive()
            control.report(MediaImportProgress(MediaImportStage.VALIDATING, imported.copiedSizeBytes, imported.providerSizeBytes))
            val decoded = when (validator) {
                is CancellableAudioMediaValidator -> validator.validate(mediaStore.resolve(imported.fileName), control)
                else -> validator.validate(mediaStore.resolve(imported.fileName)).also { control.ensureActive() }
            }
            control.ensureActive()

            control.report(MediaImportProgress(MediaImportStage.COMMITTING, imported.copiedSizeBytes, imported.providerSizeBytes))
            // Once the durable READY transaction begins, finish its commit atomically.
            // The project document and project-scoped media link are committed together later
            // by RoomProjectRepository.save; until then this READY asset is intentionally orphaned
            // and startup recovery can safely remove it after a process death.
            val readyAsset = MediaAssetEntity(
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
            var committedResult: MediaAssetEntity? = null
            val result = try {
                withContext(NonCancellable) {
                    database.withTransaction {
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
                    }
                    committed = true
                    readyAsset.also { committedResult = it }
                }
            } catch (cancelled: java.util.concurrent.CancellationException) {
                // withContext may report cancellation while returning to the caller even
                // though the non-cancellable READY transaction committed successfully.
                committedResult ?: throw cancelled
            }

            control.report(MediaImportProgress(MediaImportStage.COMPLETED, imported.copiedSizeBytes, imported.providerSizeBytes))
            return result
        } catch (error: Exception) {
            if (!committed) {
                withContext(NonCancellable) {
                    val finalFileRemoved = runCatching {
                        val file: File = mediaStore.resolve(fileName)
                        !file.exists() || mediaStore.delete(fileName)
                    }.getOrDefault(false)
                    val temporaryFileRemoved = runCatching {
                        mediaStore.deleteTemporaryFor(fileName)
                    }.getOrDefault(false)
                    val filesRemoved = finalFileRemoved && temporaryFileRemoved
                    runCatching {
                        if (filesRemoved) {
                            val deleted = dao.deleteIfUnreferenced(mediaAssetId)
                            if (deleted == 0) dao.markCleanupPending(mediaAssetId)
                        } else {
                            dao.markCleanupPending(mediaAssetId)
                        }
                    }
                }
            }
            throw error
        }
    }

    /**
     * Marks a validated but not yet project-linked asset for cleanup when the
     * coordinator cannot atomically commit its project document and media link.
     * Referenced assets are protected by the DAO's NOT EXISTS predicate.
     */
    suspend fun discardUnreferenced(mediaAssetId: String) {
        val marked = database.withTransaction {
            daoMarkUnreferencedForCleanup(mediaAssetId)
        }
        if (marked > 0) {
            MediaAssetRecovery(database, mediaStore).recover()
        }
    }

    private suspend fun daoMarkUnreferencedForCleanup(mediaAssetId: String): Int =
        database.mediaAssetDao().markUnreferencedForCleanup(listOf(mediaAssetId))
}

class ProjectNotFoundForMediaImportException(projectId: String) :
    IllegalArgumentException("Project '$projectId' does not exist.")
