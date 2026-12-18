package com.cinebeat.android.project

import android.content.SharedPreferences
import com.cinebeat.android.data.persistence.RoomProjectRepository
import java.time.Instant
import java.util.UUID

/**
 * Coordinates project creation, selection, and rename operations for the Android editing session.
 *
 * Room remains the source of truth for project documents. SharedPreferences stores only the
 * selected project ID so the active editing context can be restored after process recreation.
 */
class ProjectLifecycle(
    private val repository: RoomProjectRepository,
    private val preferences: SharedPreferences,
    private val clock: () -> Instant = Instant::now,
    private val projectIdGenerator: () -> String = { UUID.randomUUID().toString() },
) {
    suspend fun listProjects(): List<ProjectV1> = repository.listAll()

    suspend fun activeProject(): ProjectV1? {
        val projectId = preferences.getString(ACTIVE_PROJECT_ID_KEY, null) ?: return null
        val project = repository.findById(projectId)
        if (project == null) preferences.edit().remove(ACTIVE_PROJECT_ID_KEY).apply()
        return project
    }

    suspend fun createProject(name: String): ProjectV1 {
        val project = ProjectV1(
            projectId = projectIdGenerator(),
            name = normalizeName(name),
            createdAt = clock().toString(),
            timelineDurationMs = 0,
            tracks = emptyList(),
        )
        return repository.save(ProjectFormatV1Json.encode(project)).also(::selectProject)
    }

    suspend fun openProject(projectId: String): ProjectV1? {
        val project = repository.findById(projectId) ?: return null
        selectProject(project)
        return project
    }

    suspend fun renameProject(projectId: String, name: String): ProjectV1 {
        val normalizedName = normalizeName(name)
        val current = repository.findById(projectId)
            ?: throw IllegalArgumentException("Project no longer exists.")
        if (current.name == normalizedName) return current
        return repository.save(
            ProjectFormatV1Json.encode(current.copy(name = normalizedName, updatedAt = clock().toString())),
        )
    }

    private fun selectProject(project: ProjectV1) {
        preferences.edit().putString(ACTIVE_PROJECT_ID_KEY, project.projectId).apply()
    }

    private fun normalizeName(name: String): String {
        val normalized = name.trim()
        require(normalized.length in 1..MAX_PROJECT_NAME_LENGTH) {
            "Project name must contain 1 to $MAX_PROJECT_NAME_LENGTH characters."
        }
        return normalized
    }

    companion object {
        const val PREFERENCES_NAME = "cinebeat-project-session"
        const val ACTIVE_PROJECT_ID_KEY = "active_project_id"
        const val MAX_PROJECT_NAME_LENGTH = 80
    }
}
