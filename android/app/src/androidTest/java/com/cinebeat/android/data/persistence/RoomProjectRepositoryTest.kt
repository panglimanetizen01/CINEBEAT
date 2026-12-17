package com.cinebeat.android.data.persistence

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cinebeat.android.project.ProjectFormatException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomProjectRepositoryTest {
    private lateinit var database: CinebeatDatabase
    private lateinit var repository: RoomProjectRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            CinebeatDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomProjectRepository(database.projectDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveAndReloadPreservesCanonicalProjectDocument() = runBlocking {
        val saved = repository.save(projectJson("project-1", "First project"))
        val loaded = repository.findById("project-1")

        assertEquals(saved, loaded)
        assertEquals("First project", loaded?.name)
        assertEquals(1, loaded?.schemaVersion)
    }

    @Test
    fun fileBackedDatabasePersistsProjectAfterCloseAndReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "cinebeat-room-persistence-test.db"
        context.deleteDatabase(databaseName)

        val firstDatabase = Room.databaseBuilder(
            context,
            CinebeatDatabase::class.java,
            databaseName,
        ).build()
        try {
            RoomProjectRepository(firstDatabase.projectDao()).save(
                projectJson("durable-project", "Durable project"),
            )
        } finally {
            firstDatabase.close()
        }

        val reopenedDatabase = Room.databaseBuilder(
            context,
            CinebeatDatabase::class.java,
            databaseName,
        ).build()
        try {
            val loaded = RoomProjectRepository(reopenedDatabase.projectDao())
                .findById("durable-project")
            assertEquals("Durable project", loaded?.name)
        } finally {
            reopenedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun savingSameProjectIdReplacesExistingDocument() = runBlocking {
        repository.save(projectJson("project-1", "Original"))
        repository.save(
            projectJson(
                projectId = "project-1",
                name = "Renamed",
                updatedAt = "2026-12-17T01:00:00Z",
            ),
        )

        val projects = repository.listAll()
        assertEquals(1, projects.size)
        assertEquals("Renamed", projects.single().name)
    }

    @Test
    fun listIsDeterministicAndNewestUpdatedProjectComesFirst() = runBlocking {
        repository.save(projectJson("older", "Older", "2026-12-17T00:30:00Z"))
        repository.save(projectJson("newer", "Newer", "2026-12-17T01:00:00Z"))

        assertEquals(listOf("newer", "older"), repository.listAll().map { it.projectId })
    }

    @Test
    fun deleteRemovesOnlyTheRequestedProject() = runBlocking {
        repository.save(projectJson("keep", "Keep"))
        repository.save(projectJson("delete", "Delete"))

        assertTrue(repository.deleteById("delete"))
        assertFalse(repository.deleteById("delete"))
        assertNotNull(repository.findById("keep"))
        assertNull(repository.findById("delete"))
    }

    @Test
    fun invalidProjectIsRejectedBeforeDatabaseWrite() = runBlocking {
        assertThrows(ProjectFormatException::class.java) {
            runBlocking { repository.save("""{"schemaVersion":99}""") }
        }

        assertTrue(database.projectDao().listAll().isEmpty())
    }

    @Test
    fun corruptStoredDocumentFailsClosedAndIsNotDeleted() = runBlocking {
        database.projectDao().upsert(
            ProjectEntity(
                projectId = "corrupt",
                name = "Corrupt",
                schemaVersion = 1,
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L,
                documentJson = """{"schemaVersion":99}""",
            ),
        )

        assertThrows(CorruptProjectRecordException::class.java) {
            runBlocking { repository.findById("corrupt") }
        }
        assertNotNull(database.projectDao().findById("corrupt"))
    }

    @Test
    fun mismatchedDatabaseMetadataFailsClosed() = runBlocking {
        repository.save(projectJson("metadata-check", "Canonical name"))
        val stored = database.projectDao().findById("metadata-check")!!
        database.projectDao().upsert(stored.copy(name = "Tampered name"))

        assertThrows(CorruptProjectRecordException::class.java) {
            runBlocking { repository.findById("metadata-check") }
        }
    }

    private fun projectJson(
        projectId: String,
        name: String,
        updatedAt: String? = null,
    ): String {
        val updatedAtLine = updatedAt?.let { "\"updatedAt\": \"$it\"," } ?: ""
        val createdAtComma = if (updatedAt == null) "" else ","
        return """
            {
              "schemaVersion": 1,
              "projectId": "$projectId",
              "name": "$name",
              "createdAt": "2026-12-17T00:00:00Z"$createdAtComma
              $updatedAtLine
              "timeline": {
                "durationMs": 0,
                "tracks": []
              }
            }
        """.trimIndent()
    }
}
