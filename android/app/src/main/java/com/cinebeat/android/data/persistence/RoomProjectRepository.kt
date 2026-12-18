package com.cinebeat.android.data.persistence

import androidx.room.withTransaction
import com.cinebeat.android.project.ProjectAudioV1
import com.cinebeat.android.project.ProjectFormatException
import com.cinebeat.android.project.ProjectFormatV1Json
import com.cinebeat.android.project.ProjectV1
import java.time.Instant

/** Persists canonical Project Format v1 and reconciles project-scoped asset references atomically. */
class RoomProjectRepository(
    private val database: CinebeatDatabase,
) {
    suspend fun save(
        documentJson: String,
        mediaAssetAssignments: Map<String, String> = emptyMap(),
    ): ProjectV1 {
        val project = ProjectFormatV1Json.decode(documentJson)
        return database.withTransaction { saveInTransaction(project, mediaAssetAssignments) }
    }

    /**
     * Replaces only the audio fields if the project still has the audio snapshot
     * observed when import began. The current project is read and updated inside
     * the same transaction so concurrent edits are preserved and a concurrent
     * audio replacement cannot be overwritten.
     */
    suspend fun replaceAudioIfUnchanged(
        projectId: String,
        expectedAudio: ProjectAudioV1?,
        expectedAudioWasPresent: Boolean,
        replacementAudio: ProjectAudioV1,
        updatedAt: String,
        mediaAssetId: String,
    ): ProjectV1 = database.withTransaction {
        val currentEntity = database.projectDao().findById(projectId)
            ?: throw ProjectNotFoundForAudioReplacementException(projectId)
        val current = currentEntity.decodeDocument()
        if (current.audio != expectedAudio || current.audioWasPresent != expectedAudioWasPresent) {
            throw ProjectAudioReferenceConflictException(projectId)
        }
        val replacementAssetId = requireNotNull(replacementAudio.assetId) {
            "Replacement audio must have a project asset reference"
        }
        require(replacementAssetId.isNotBlank()) {
            "Replacement audio asset reference must not be blank"
        }
        saveInTransaction(
            current.copy(audio = replacementAudio, audioWasPresent = true, updatedAt = updatedAt),
            mapOf(replacementAssetId to mediaAssetId),
        )
    }

    private suspend fun saveInTransaction(
        project: ProjectV1,
        mediaAssetAssignments: Map<String, String>,
    ): ProjectV1 {
        val canonicalJson = ProjectFormatV1Json.encode(project)
        val createdAt = toEpochMillis(project.createdAt, "createdAt")
        val updatedAt = toEpochMillis(project.updatedAt ?: project.createdAt, "updatedAt")
        val entity = ProjectEntity(
            projectId = project.projectId,
            name = project.name,
            schemaVersion = project.schemaVersion,
            createdAtEpochMs = createdAt,
            updatedAtEpochMs = updatedAt,
            documentJson = canonicalJson,
        )

        val assetDao = database.mediaAssetDao()
        val previousLinks = assetDao.listProjectAssetLinks(project.projectId)
        database.projectDao().upsert(entity)
        assetDao.deleteProjectAssetLinks(project.projectId)
        val referencedIds = buildList {
            project.audio?.assetId?.let(::add)
            project.tracks.flatMap { it.clips }.forEach { add(it.assetId) }
        }.distinct()
        require(mediaAssetAssignments.keys.all { it in referencedIds }) {
            "Media asset assignments must target references present in the saved project"
        }
        if (referencedIds.isNotEmpty()) {
            val previousById = previousLinks.associateBy { it.projectAssetId }
            assetDao.insertProjectAssetLinks(
                referencedIds.map { id ->
                    ProjectAssetLinkEntity(project.projectId, id, previousById[id]?.mediaAssetId)
                },
            )
            mediaAssetAssignments.forEach { (projectAssetId, mediaAssetId) ->
                val attachedRows = assetDao.attachAssetToProjectReference(
                    project.projectId,
                    projectAssetId,
                    mediaAssetId,
                )
                check(attachedRows == 1) {
                    "Media asset '$mediaAssetId' is missing or not READY for project reference '$projectAssetId'"
                }
            }
        }
        val oldMediaIds = previousLinks.mapNotNull { it.mediaAssetId }.distinct()
        if (oldMediaIds.isNotEmpty()) assetDao.markUnreferencedForCleanup(oldMediaIds)
        return ProjectFormatV1Json.decode(canonicalJson)
    }

    suspend fun findById(projectId: String): ProjectV1? =
        database.projectDao().findById(projectId)?.decodeDocument()

    suspend fun listAll(): List<ProjectV1> =
        database.projectDao().listAll().map { it.decodeDocument() }

    suspend fun deleteById(projectId: String): Boolean = database.withTransaction {
        val assetDao = database.mediaAssetDao()
        val linkedIds = assetDao.listProjectAssetLinks(projectId).mapNotNull { it.mediaAssetId }.distinct()
        val deleted = database.projectDao().deleteById(projectId) > 0
        if (deleted && linkedIds.isNotEmpty()) assetDao.markUnreferencedForCleanup(linkedIds)
        deleted
    }

    private fun toEpochMillis(value: String, field: String): Long =
        try {
            Instant.parse(value).toEpochMilli()
        } catch (error: ArithmeticException) {
            throw ProjectFormatException("$field is outside the supported database timestamp range", error)
        }

    private fun ProjectEntity.decodeDocument(): ProjectV1 =
        try {
            ProjectFormatV1Json.decode(documentJson).also { project ->
                check(project.projectId == projectId) { "Stored project identity does not match its database key" }
                check(project.schemaVersion == schemaVersion) { "Stored project schema version does not match its database metadata" }
                check(project.name == name) { "Stored project name does not match its database metadata" }
                check(toEpochMillis(project.createdAt, "createdAt") == createdAtEpochMs) {
                    "Stored project creation time does not match its database metadata"
                }
                check(toEpochMillis(project.updatedAt ?: project.createdAt, "updatedAt") == updatedAtEpochMs) {
                    "Stored project update time does not match its database metadata"
                }
            }
        } catch (error: ProjectFormatException) {
            throw CorruptProjectRecordException(projectId, error)
        } catch (error: IllegalStateException) {
            throw CorruptProjectRecordException(projectId, error)
        }
}

class ProjectNotFoundForAudioReplacementException(projectId: String) :
    IllegalArgumentException("Project '$projectId' no longer exists.")

class ProjectAudioReferenceConflictException(projectId: String) :
    IllegalStateException("Project '$projectId' audio reference changed during import.")

class CorruptProjectRecordException(projectId: String, cause: Throwable) : IllegalStateException(
    "Stored CINEBEAT project '$projectId' is invalid; record was preserved for recovery",
    cause,
)
