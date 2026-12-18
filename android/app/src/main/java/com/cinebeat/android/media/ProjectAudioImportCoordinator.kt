package com.cinebeat.android.media

import android.net.Uri
import com.cinebeat.android.data.persistence.MediaAssetEntity
import com.cinebeat.android.data.persistence.ProjectAudioReferenceConflictException
import com.cinebeat.android.data.persistence.ProjectNotFoundForAudioReplacementException
import com.cinebeat.android.data.persistence.RoomProjectRepository
import com.cinebeat.android.project.ProjectAudioV1
import com.cinebeat.android.project.ProjectV1
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

/**
 * Coordinates a validated device-local media asset with the portable project document.
 *
 * The existing project document is never staged with an uncommitted audio reference.
 * The imported asset first becomes READY but remains unreferenced; the final Room transaction
 * then writes the project document and attaches the asset mapping atomically. If the process
 * dies before that transaction, startup recovery removes the unreferenced READY asset and the
 * original project audio remains intact.
 */
class ProjectAudioImportCoordinator(
    private val projects: RoomProjectRepository,
    private val importer: RoomMediaAssetImporter,
    private val referenceIdGenerator: () -> String = { UUID.randomUUID().toString() },
    private val clock: () -> Instant = Instant::now,
) {
    suspend fun importAudio(
        projectId: String,
        uri: Uri,
        maximumBytes: Long,
        cancellation: MediaImportCancellation = MediaImportCancellation(),
        onProgress: (MediaImportProgress) -> Unit = {},
    ): ProjectV1 {
        require(maximumBytes > 0L) { "maximumBytes must be positive" }
        val job = currentCoroutineContext()[kotlinx.coroutines.Job]
        val control = MediaImportControl(
            isCancelled = { cancellation.isCancelled || job?.isActive == false || Thread.currentThread().isInterrupted },
            onProgress = onProgress,
        )
        control.ensureActive()
        control.report(MediaImportProgress(MediaImportStage.PREPARING))
        val original = projects.findById(projectId) ?: throw ProjectAudioProjectNotFoundException(projectId)
        val projectAssetId = referenceIdGenerator()
        require(projectAssetId.isNotBlank()) { "Generated project asset reference must not be blank" }

        var importedForCleanup: MediaAssetEntity? = null
        try {
            val imported = importer.import(projectId, uri, maximumBytes, control)
            importedForCleanup = imported
            control.ensureActive()

            val replacementAudio = ProjectAudioV1(
                assetId = projectAssetId,
                displayName = imported.displayName,
                durationMs = imported.durationMs,
                sampleRateHz = imported.sampleRateHz?.toLong(),
                channels = imported.channelCount,
            )

            // This is the single compare-and-swap commit boundary for both the portable
            // project document and its device-local media mapping. The repository reads
            // the latest document inside the transaction, preserving unrelated concurrent edits.
            var finalizedProject: ProjectV1? = null
            val finalized = try {
                withContext(NonCancellable) {
                    try {
                        projects.replaceAudioIfUnchanged(
                            projectId = projectId,
                            expectedAudio = original.audio,
                            expectedAudioWasPresent = original.audioWasPresent,
                            replacementAudio = replacementAudio,
                            updatedAt = clock().toString(),
                            mediaAssetId = imported.mediaAssetId,
                        ).also { finalizedProject = it }
                    } catch (_: ProjectAudioReferenceConflictException) {
                        throw ProjectAudioReferenceChangedException(projectId, projectAssetId)
                    } catch (_: ProjectNotFoundForAudioReplacementException) {
                        throw ProjectAudioProjectNotFoundException(projectId)
                    }
                }
            } catch (cancelled: java.util.concurrent.CancellationException) {
                // If the transaction committed, preserve the committed document and link.
                finalizedProject ?: throw cancelled
            }
            return finalized
        } catch (error: Exception) {
            importedForCleanup?.let { committedAsset ->
                try {
                    withContext(NonCancellable) {
                        importer.discardUnreferenced(committedAsset.mediaAssetId)
                    }
                } catch (cleanupError: Exception) {
                    error.addSuppressed(cleanupError)
                }
            }
            throw error
        }
    }
}

class ProjectAudioProjectNotFoundException(projectId: String) :
    IllegalArgumentException("Project '$projectId' no longer exists.")

class ProjectAudioReferenceChangedException(projectId: String, projectAssetId: String) :
    IllegalStateException("Project '$projectId' audio reference changed during import.")
