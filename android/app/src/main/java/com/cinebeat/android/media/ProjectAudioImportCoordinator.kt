package com.cinebeat.android.media

import android.net.Uri
import com.cinebeat.android.data.persistence.RoomProjectRepository
import com.cinebeat.android.project.ProjectAudioV1
import com.cinebeat.android.project.ProjectFormatV1Json
import com.cinebeat.android.project.ProjectV1
import java.time.Instant
import java.util.UUID

/**
 * Coordinates the portable project reference with the device-local media import state machine.
 *
 * The project reference is written first so RoomMediaAssetImporter can enforce its existing
 * project-scoped reference precondition. If import fails, the previous audio reference is
 * restored only when this operation still owns the current reference.
 */
class ProjectAudioImportCoordinator(
    private val projects: RoomProjectRepository,
    private val importer: RoomMediaAssetImporter,
    private val referenceIdGenerator: () -> String = { UUID.randomUUID().toString() },
    private val clock: () -> Instant = Instant::now,
) {
    suspend fun importAudio(projectId: String, uri: Uri, maximumBytes: Long): ProjectV1 {
        require(maximumBytes > 0L) { "maximumBytes must be positive" }
        val original = projects.findById(projectId) ?: throw ProjectAudioProjectNotFoundException(projectId)
        val projectAssetId = referenceIdGenerator()
        require(projectAssetId.isNotBlank()) { "Generated project asset reference must not be blank" }

        val staged = original.copy(
            audio = ProjectAudioV1(assetId = projectAssetId),
            audioWasPresent = true,
            updatedAt = clock().toString(),
        )
        projects.save(ProjectFormatV1Json.encode(staged))

        val imported = try {
            importer.import(projectId, projectAssetId, uri, maximumBytes)
        } catch (error: Exception) {
            try {
                restorePreviousAudioReference(projectId, projectAssetId, original)
            } catch (rollbackError: Exception) {
                error.addSuppressed(rollbackError)
            }
            throw error
        }

        val latest = projects.findById(projectId) ?: throw ProjectAudioProjectNotFoundException(projectId)
        if (latest.audio?.assetId != projectAssetId) {
            throw ProjectAudioReferenceChangedException(projectId, projectAssetId)
        }

        return projects.save(
            ProjectFormatV1Json.encode(
                latest.copy(
                    audio = ProjectAudioV1(
                        assetId = projectAssetId,
                        displayName = imported.displayName,
                        durationMs = imported.durationMs,
                        sampleRateHz = imported.sampleRateHz?.toLong(),
                        channels = imported.channelCount,
                    ),
                    audioWasPresent = true,
                    updatedAt = clock().toString(),
                ),
            ),
        )
    }

    private suspend fun restorePreviousAudioReference(
        projectId: String,
        stagedReferenceId: String,
        original: ProjectV1,
    ) {
        val latest = projects.findById(projectId) ?: return
        if (latest.audio?.assetId != stagedReferenceId) return
        projects.save(
            ProjectFormatV1Json.encode(
                latest.copy(
                    audio = original.audio,
                    audioWasPresent = original.audioWasPresent,
                    updatedAt = clock().toString(),
                ),
            ),
        )
    }
}

class ProjectAudioProjectNotFoundException(projectId: String) :
    IllegalArgumentException("Project '$projectId' no longer exists.")

class ProjectAudioReferenceChangedException(projectId: String, projectAssetId: String) :
    IllegalStateException("Project '$projectId' audio reference '$projectAssetId' changed during import.")
