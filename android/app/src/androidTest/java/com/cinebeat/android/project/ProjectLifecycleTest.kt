package com.cinebeat.android.project

import android.content.Context
import android.content.SharedPreferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cinebeat.android.data.persistence.CinebeatDatabase
import com.cinebeat.android.data.persistence.RoomProjectRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ProjectLifecycleTest {
    private lateinit var database: CinebeatDatabase
    private lateinit var repository: RoomProjectRepository
    private lateinit var preferences: SharedPreferences
    private lateinit var lifecycle: ProjectLifecycle

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CinebeatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomProjectRepository(database)
        preferences = context.getSharedPreferences("project-lifecycle-test", Context.MODE_PRIVATE).also {
            it.edit().clear().commit()
        }
        lifecycle = ProjectLifecycle(
            repository = repository,
            preferences = preferences,
            clock = { Instant.parse("2026-12-18T00:00:00Z") },
            projectIdGenerator = { "generated-project-id" },
        )
    }

    @After
    fun tearDown() {
        database.close()
        preferences.edit().clear().commit()
    }

    @Test
    fun createProjectTrimsNamePersistsDocumentAndSelectsProject() = runBlocking {
        val created = lifecycle.createProject("  First project  ")
        assertEquals("First project", created.name)
        assertEquals("generated-project-id", created.projectId)
        assertEquals(created, repository.findById(created.projectId))
        assertEquals(created, lifecycle.activeProject())
    }

    @Test
    fun openProjectChangesPersistedActiveSelection() = runBlocking {
        repository.save(project("project-a", "Project A"))
        repository.save(project("project-b", "Project B"))

        val opened = lifecycle.openProject("project-b")

        assertEquals("project-b", opened?.projectId)
        assertEquals("project-b", lifecycle.activeProject()?.projectId)
    }

    @Test
    fun renamePreservesIdentityAndCreationTimeAndUpdatesTimestamp() = runBlocking {
        val original = repository.save(project("rename-project", "Before"))

        val renamed = lifecycle.renameProject(original.projectId, "  After  ")

        assertEquals(original.projectId, renamed.projectId)
        assertEquals(original.createdAt, renamed.createdAt)
        assertEquals("After", renamed.name)
        assertEquals("2026-12-18T00:00:00Z", renamed.updatedAt)
        assertEquals(renamed, repository.findById(original.projectId))
    }

    @Test
    fun staleActiveProjectSelectionIsClearedWithoutDeletingOtherProjects() = runBlocking {
        repository.save(project("existing-project", "Existing"))
        preferences.edit().putString(ProjectLifecycle.ACTIVE_PROJECT_ID_KEY, "missing-project").commit()

        assertNull(lifecycle.activeProject())
        assertNull(preferences.getString(ProjectLifecycle.ACTIVE_PROJECT_ID_KEY, null))
        assertEquals(1, repository.listAll().size)
    }

    @Test
    fun blankProjectNameIsRejectedBeforePersistence() = runBlocking {
        val result = runCatching { lifecycle.createProject("   ") }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertTrue(repository.listAll().isEmpty())
        assertNull(lifecycle.activeProject())
    }

    private fun project(id: String, name: String): String = ProjectFormatV1Json.encode(
        ProjectV1(
            projectId = id,
            name = name,
            createdAt = "2026-12-17T00:00:00Z",
            timelineDurationMs = 0,
            tracks = emptyList(),
        ),
    )
}
