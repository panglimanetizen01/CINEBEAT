package com.cinebeat.android.data.persistence

import com.cinebeat.android.project.ProjectFormatException
import com.cinebeat.android.project.ProjectFormatV1Json
import com.cinebeat.android.project.ProjectV1
import java.time.Instant

/**
 * Persists the canonical Project Format v1 document without duplicating its nested model
 * into a second, independently evolving database schema.
 */
class RoomProjectRepository(
    private val projectDao: ProjectDao,
) {
    suspend fun save(documentJson: String): ProjectV1 {
        val project = ProjectFormatV1Json.decode(documentJson)
        val canonicalJson = ProjectFormatV1Json.encode(project)
        val createdAt = toEpochMillis(project.createdAt, "createdAt")
        val updatedAt = toEpochMillis(project.updatedAt ?: project.createdAt, "updatedAt")

        projectDao.upsert(
            ProjectEntity(
                projectId = project.projectId,
                name = project.name,
                schemaVersion = project.schemaVersion,
                createdAtEpochMs = createdAt,
                updatedAtEpochMs = updatedAt,
                documentJson = canonicalJson,
            ),
        )
        return ProjectFormatV1Json.decode(canonicalJson)
    }

    suspend fun findById(projectId: String): ProjectV1? =
        projectDao.findById(projectId)?.decodeDocument()

    suspend fun listAll(): List<ProjectV1> =
        projectDao.listAll().map { entity -> entity.decodeDocument() }

    suspend fun deleteById(projectId: String): Boolean =
        projectDao.deleteById(projectId) > 0

    private fun toEpochMillis(value: String, field: String): Long =
        try {
            Instant.parse(value).toEpochMilli()
        } catch (error: ArithmeticException) {
            throw ProjectFormatException("$field is outside the supported database timestamp range", error)
        }

    private fun ProjectEntity.decodeDocument(): ProjectV1 =
        try {
            ProjectFormatV1Json.decode(documentJson).also { project ->
                check(project.projectId == projectId) {
                    "Stored project identity does not match its database key"
                }
                check(project.schemaVersion == schemaVersion) {
                    "Stored project schema version does not match its database metadata"
                }
                check(project.name == name) {
                    "Stored project name does not match its database metadata"
                }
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

class CorruptProjectRecordException(
    projectId: String,
    cause: Throwable,
) : IllegalStateException(
    "Stored CINEBEAT project '$projectId' is invalid; record was preserved for recovery",
    cause,
)
