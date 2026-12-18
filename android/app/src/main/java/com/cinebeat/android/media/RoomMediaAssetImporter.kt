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
 * IMPORTING row -> bounded private copy -> decoder probe -> READY + project link.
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
        projectAssetId: String,
        uri: Uri,
        maximumBytes: Long,
        control: MediaImportControl = MediaImportControl.NONE,
    ): MediaAssetEntity {
        require(maximumBytes > 0L) { "maximumBytes must be positive" }
        control.ensureActive()
        val dao = database.mediaAssetDao()
        if (dao.findProjectAssetLink(projectId, projectAssetId) == null) {
            throw ProjectAssetReferenceNotFoundException(projectId, projectAssetId)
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
            var previousAssetId: String? = null
            // Once the durable READY/link transaction begins, finish its commit atomically.
            // Cancellation is honored immediately before this boundary and during copy/decode.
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
                        control.ensureActive()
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
                    readyAsset.also { committedResult = it }
                }
            } catch (cancelled: java.util.concurrent.CancellationException) {
                // withContext may report cancellation while returning to the caller even
                // though the non-cancellable transaction committed successfully.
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
}

class ProjectAssetReferenceNotFoundException(projectId: String, projectAssetId: String) :
    IllegalArgumentException("Project '$projectId' does not reference asset '$projectAssetId'")
