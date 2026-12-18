package com.cinebeat.android.data.persistence

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.ByteArrayInputStream
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cinebeat.android.project.ProjectAudioV1
import com.cinebeat.android.project.ProjectFormatException
import com.cinebeat.android.project.ProjectFormatV1Json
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
import java.time.Instant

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
        repository = RoomProjectRepository(database)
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
            RoomProjectRepository(firstDatabase).save(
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
            val loaded = RoomProjectRepository(reopenedDatabase)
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
    fun mismatchedDatabaseMetadataFailsClosed() {
        runBlocking {
            repository.save(projectJson("metadata-check", "Canonical name"))
            val stored = database.projectDao().findById("metadata-check")!!
            database.projectDao().upsert(stored.copy(name = "Tampered name"))

            assertThrows(CorruptProjectRecordException::class.java) {
                runBlocking { repository.findById("metadata-check") }
            }
        }
    }


    @Test
    fun saveCreatesOneProjectScopedLinkForRepeatedAssetReferences() = runBlocking {
        repository.save(projectJsonWithAssetReferences("asset-project", "Asset project", "shared-asset", "shared-asset"))
        val links = database.mediaAssetDao().listProjectAssetLinks("asset-project")
        assertEquals(1, links.size)
        assertEquals("shared-asset", links.single().projectAssetId)
        assertNull(links.single().mediaAssetId)
    }

    @Test
    fun deletingOneProjectDoesNotMarkSharedAssetForCleanup() = runBlocking {
        repository.save(projectJsonWithAssetReferences("project-a", "Project A", null, "same-asset"))
        repository.save(projectJsonWithAssetReferences("project-b", "Project B", null, "same-asset"))
        val asset = readyAsset("internal-asset", "00000000-0000-0000-0000-000000000001.media")
        database.mediaAssetDao().insertAsset(asset)
        database.withTransaction {
            database.mediaAssetDao().attachAssetToProjectReference("project-a", "same-asset", asset.mediaAssetId)
            database.mediaAssetDao().attachAssetToProjectReference("project-b", "same-asset", asset.mediaAssetId)
        }
        assertTrue(repository.deleteById("project-a"))
        assertEquals(MediaAssetEntity.STATE_READY, database.mediaAssetDao().findAsset(asset.mediaAssetId)?.state)
        assertEquals(asset.mediaAssetId, database.mediaAssetDao().findProjectAssetLink("project-b", "same-asset")?.mediaAssetId)
    }

    @Test
    fun deletingLastProjectReferenceMarksAssetForCleanup() = runBlocking {
        repository.save(projectJsonWithAssetReferences("only-project", "Only project", null, "asset"))
        val asset = readyAsset("cleanup-asset", "00000000-0000-0000-0000-000000000002.media")
        database.mediaAssetDao().insertAsset(asset)
        database.mediaAssetDao().attachAssetToProjectReference("only-project", "asset", asset.mediaAssetId)
        assertTrue(repository.deleteById("only-project"))
        assertEquals(MediaAssetEntity.STATE_CLEANUP_PENDING, database.mediaAssetDao().findAsset(asset.mediaAssetId)?.state)
    }


    @Test
    fun migrationFromV1PreservesProjectRowsAndCanonicalJson() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "cinebeat-room-migration-v1-v2.db"
        context.deleteDatabase(databaseName)
        val sourceJson = projectJson("legacy-project", "Legacy project")
        val canonicalJson = com.cinebeat.android.project.ProjectFormatV1Json.encode(
            com.cinebeat.android.project.ProjectFormatV1Json.decode(sourceJson),
        )
        val timestamp = Instant.parse("2026-12-17T00:00:00Z").toEpochMilli()
        val legacyDatabaseFile = context.getDatabasePath(databaseName)
        legacyDatabaseFile.parentFile?.mkdirs()
        val legacyDatabase = SQLiteDatabase.openOrCreateDatabase(legacyDatabaseFile, null)
        try {
            legacyDatabase.execSQL(
                """
                CREATE TABLE projects (
                    projectId TEXT NOT NULL,
                    name TEXT NOT NULL,
                    schemaVersion INTEGER NOT NULL,
                    createdAtEpochMs INTEGER NOT NULL,
                    updatedAtEpochMs INTEGER NOT NULL,
                    documentJson TEXT NOT NULL,
                    PRIMARY KEY(projectId)
                )
                """.trimIndent(),
            )
            legacyDatabase.execSQL(
                "CREATE INDEX index_projects_updatedAtEpochMs ON projects(updatedAtEpochMs)",
            )
            legacyDatabase.execSQL(
                "CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)",
            )
            legacyDatabase.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES(42, 'c0c65ae7486d9811af03d4418e43225d')",
            )
            legacyDatabase.execSQL(
                """
                INSERT INTO projects (
                    projectId, name, schemaVersion, createdAtEpochMs, updatedAtEpochMs, documentJson
                ) VALUES (?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf<Any?>("legacy-project", "Legacy project", 1, timestamp, timestamp, canonicalJson),
            )
            legacyDatabase.version = 1
        } finally {
            legacyDatabase.close()
        }

        val migratedDatabase = Room.databaseBuilder(
            context,
            CinebeatDatabase::class.java,
            databaseName,
        ).addMigrations(CinebeatDatabase.MIGRATION_1_2).build()
        try {
            val loaded = RoomProjectRepository(migratedDatabase).findById("legacy-project")
            assertEquals("Legacy project", loaded?.name)
            assertEquals(
                canonicalJson,
                migratedDatabase.projectDao().findById("legacy-project")?.documentJson,
            )
            assertTrue(migratedDatabase.mediaAssetDao().listAssets().isEmpty())
        } finally {
            migratedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }




    @Test
    fun successfulImportCopiesValidatesAndAttachesTheAsset() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val documentImporter = com.cinebeat.android.media.SelectedMediaDocumentImporter { _, maximumBytes, id ->
            val stored = store.copy(ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)), maximumBytes, id)
            com.cinebeat.android.media.ImportedMediaFile(
                mediaAssetId = id,
                fileName = stored.fileName,
                displayName = "song.mp3",
                declaredMimeType = "audio/mpeg",
                providerSizeBytes = null,
                copiedSizeBytes = stored.sizeBytes,
            )
        }
        repository.save(projectJsonWithAssetReferences("import-project", "Import project", null, "asset"))
        val importer = com.cinebeat.android.media.RoomMediaAssetImporter(
            documentImporter,
            database,
            store,
            validator = com.cinebeat.android.media.AudioMediaValidator { file ->
                assertTrue(file.isFile)
                com.cinebeat.android.media.DecodedAudioMetadata("audio/mpeg", 1000, 44100, 2)
            },
        )

        val imported = importer.import(
            projectId = "import-project",
            uri = Uri.parse("content://test.provider/document/1"),
            maximumBytes = 16,
        )

        assertEquals(MediaAssetEntity.STATE_READY, imported.state)
        assertEquals(4L, imported.sizeBytes)
        assertNull(database.mediaAssetDao().findProjectAssetLink("import-project", "asset")?.mediaAssetId)
        assertEquals(MediaAssetEntity.STATE_READY, database.mediaAssetDao().findAsset(imported.mediaAssetId)?.state)

        repository.save(
            projectJsonWithAssetReferences("import-project", "Import project", null, "asset"),
            mediaAssetAssignments = mapOf("asset" to imported.mediaAssetId),
        )
        val link = database.mediaAssetDao().findProjectAssetLink("import-project", "asset")
        assertEquals(imported.mediaAssetId, link?.mediaAssetId)
        store.delete(imported.fileName)
        Unit
    }


    @Test
    fun decoderFailureRemovesPrivateCopyAndIncompleteRegistryRow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        repository.save(projectJsonWithAssetReferences("decoder-failure-project", "Decoder failure project", null, "asset"))
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        var copiedFileName: String? = null
        val documentImporter = com.cinebeat.android.media.SelectedMediaDocumentImporter { _, maximumBytes, id ->
            val stored = store.copy(ByteArrayInputStream(byteArrayOf(9, 8, 7, 6)), maximumBytes, id)
            copiedFileName = stored.fileName
            com.cinebeat.android.media.ImportedMediaFile(
                mediaAssetId = id,
                fileName = stored.fileName,
                displayName = "invalid.mp3",
                declaredMimeType = "audio/mpeg",
                providerSizeBytes = null,
                copiedSizeBytes = stored.sizeBytes,
            )
        }
        val importer = com.cinebeat.android.media.RoomMediaAssetImporter(
            documentImporter,
            database,
            store,
            validator = com.cinebeat.android.media.AudioMediaValidator {
                throw com.cinebeat.android.media.AudioMediaValidationException("Invalid audio payload")
            },
        )

        assertThrows(com.cinebeat.android.media.AudioMediaValidationException::class.java) {
            runBlocking {
                importer.import(
                    projectId = "decoder-failure-project",
                    uri = Uri.parse("content://test.provider/document/invalid"),
                    maximumBytes = 16,
                )
            }
        }

        assertTrue(database.mediaAssetDao().listAssets().isEmpty())
        assertFalse(store.resolve(copiedFileName!!).exists())
    }

    @Test
    fun replacingProjectReferencesMarksRemovedAssetForCleanup() = runBlocking {
        repository.save(projectJsonWithAssetReferences("replace-project", "Replace project", null, "old-asset"))
        val oldAsset = readyAsset("old-internal", "00000000-0000-0000-0000-000000000003.media")
        database.mediaAssetDao().insertAsset(oldAsset)
        database.mediaAssetDao().attachAssetToProjectReference("replace-project", "old-asset", oldAsset.mediaAssetId)

        repository.save(projectJsonWithAssetReferences("replace-project", "Replace project", null, "new-asset"))

        assertNull(database.mediaAssetDao().findProjectAssetLink("replace-project", "old-asset"))
        assertEquals("new-asset", database.mediaAssetDao().listProjectAssetLinks("replace-project").single().projectAssetId)
        assertEquals(
            MediaAssetEntity.STATE_CLEANUP_PENDING,
            database.mediaAssetDao().findAsset(oldAsset.mediaAssetId)?.state,
        )
    }

    @Test
    fun importForMissingProjectDoesNotCreateRegistryRow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val importer = com.cinebeat.android.media.RoomMediaAssetImporter(
            com.cinebeat.android.media.AndroidMediaAssetImporter(context.contentResolver, store),
            database,
            store,
        )

        assertThrows(com.cinebeat.android.media.ProjectNotFoundForMediaImportException::class.java) {
            runBlocking {
                importer.import(
                    projectId = "missing-project",
                    uri = Uri.parse("content://missing.provider/document/1"),
                    maximumBytes = 1024,
                )
            }
        }
        assertTrue(database.mediaAssetDao().listAssets().isEmpty())
    }

    @Test
    fun failedProviderImportRemovesIncompleteRegistryRow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        repository.save(projectJsonWithAssetReferences("provider-project", "Provider project", null, "asset"))
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val importer = com.cinebeat.android.media.RoomMediaAssetImporter(
            com.cinebeat.android.media.AndroidMediaAssetImporter(context.contentResolver, store),
            database,
            store,
            validator = com.cinebeat.android.media.AudioMediaValidator {
                throw AssertionError("Decoder must not run when provider metadata cannot be read")
            },
        )

        assertThrows(Exception::class.java) {
            runBlocking {
                importer.import(
                    projectId = "provider-project",
                    uri = Uri.parse("content://missing.provider/document/1"),
                    maximumBytes = 1024,
                )
            }
        }
        assertTrue(database.mediaAssetDao().listAssets().isEmpty())
    }

    @Test
    fun recoveryDoesNotDeleteFileStillReferencedByAProject() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val stored = store.copy(ByteArrayInputStream(byteArrayOf(1, 2, 3)), maximumBytes = 10)
        repository.save(projectJsonWithAssetReferences("recovery-project", "Recovery project", null, "asset"))
        val asset = readyAsset(stored.mediaAssetId, stored.fileName)
        database.mediaAssetDao().insertAsset(asset)
        database.mediaAssetDao().attachAssetToProjectReference("recovery-project", "asset", asset.mediaAssetId)
        database.mediaAssetDao().markCleanupPending(asset.mediaAssetId)

        val report = com.cinebeat.android.media.MediaAssetRecovery(database, store).recover()

        assertEquals(0, report.removedAssets)
        assertEquals(1, report.retainedForRetry)
        assertTrue(store.resolve(stored.fileName).isFile)
        assertNotNull(database.mediaAssetDao().findAsset(stored.mediaAssetId))
        store.delete(stored.fileName)
        Unit
    }

    @Test
    fun recoveryDeletesUnreferencedCleanupPendingFileAndRegistryRow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val stored = store.copy(ByteArrayInputStream(byteArrayOf(4, 5, 6)), maximumBytes = 10)
        val temporaryFile = java.io.File(
            context.filesDir,
            "${com.cinebeat.android.media.AppPrivateMediaStore.MEDIA_DIRECTORY_NAME}/.${stored.mediaAssetId}.part",
        )
        temporaryFile.writeBytes(byteArrayOf(9, 9))
        database.mediaAssetDao().insertAsset(
            readyAsset(stored.mediaAssetId, stored.fileName).copy(
                state = MediaAssetEntity.STATE_CLEANUP_PENDING,
            ),
        )

        val report = com.cinebeat.android.media.MediaAssetRecovery(database, store).recover()

        assertEquals(1, report.removedAssets)
        assertEquals(0, report.retainedForRetry)
        assertFalse(store.resolve(stored.fileName).exists())
        assertFalse(temporaryFile.exists())
        assertNull(database.mediaAssetDao().findAsset(stored.mediaAssetId))
    }

    @Test
    fun recoveryRetainsCleanupPendingRowWhenFileDeletionFails() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val stored = store.copy(ByteArrayInputStream(byteArrayOf(7, 8, 9)), maximumBytes = 10)
        val blockedDirectory = store.resolve(stored.fileName)
        assertTrue(blockedDirectory.delete())
        assertTrue(blockedDirectory.mkdir())
        val blocker = java.io.File(blockedDirectory, "non-empty")
        blocker.writeText("prevents directory deletion")

        database.mediaAssetDao().insertAsset(
            readyAsset(stored.mediaAssetId, stored.fileName).copy(
                state = MediaAssetEntity.STATE_CLEANUP_PENDING,
            ),
        )

        val report = com.cinebeat.android.media.MediaAssetRecovery(database, store).recover()

        assertEquals(0, report.removedAssets)
        assertEquals(1, report.retainedForRetry)
        assertTrue(blockedDirectory.isDirectory)
        assertEquals(
            MediaAssetEntity.STATE_CLEANUP_PENDING,
            database.mediaAssetDao().findAsset(stored.mediaAssetId)?.state,
        )

        assertTrue(blocker.delete())

        // The failed cleanup must remain durable and become retryable once the
        // filesystem obstruction is removed. Recovery must then remove both
        // the file path and its registry row, and remain idempotent.
        val retryReport = com.cinebeat.android.media.MediaAssetRecovery(database, store).recover()
        assertEquals(1, retryReport.removedAssets)
        assertEquals(0, retryReport.retainedForRetry)
        assertFalse(blockedDirectory.exists())
        assertNull(database.mediaAssetDao().findAsset(stored.mediaAssetId))

        val repeatedReport = com.cinebeat.android.media.MediaAssetRecovery(database, store).recover()
        assertEquals(0, repeatedReport.removedAssets)
        assertEquals(0, repeatedReport.retainedForRetry)
    }

    @Test
    fun recoveryIsIdempotentWhenCleanupFileIsAlreadyMissing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val stored = store.copy(ByteArrayInputStream(byteArrayOf(2, 3, 4)), maximumBytes = 10)
        assertTrue(store.delete(stored.fileName))
        database.mediaAssetDao().insertAsset(
            readyAsset(stored.mediaAssetId, stored.fileName).copy(
                state = MediaAssetEntity.STATE_CLEANUP_PENDING,
            ),
        )
        val recovery = com.cinebeat.android.media.MediaAssetRecovery(database, store)

        val firstReport = recovery.recover()
        val secondReport = recovery.recover()

        assertEquals(1, firstReport.removedAssets)
        assertEquals(0, firstReport.retainedForRetry)
        assertEquals(0, secondReport.removedAssets)
        assertEquals(0, secondReport.retainedForRetry)
        assertNull(database.mediaAssetDao().findAsset(stored.mediaAssetId))
    }

    @Test
    fun recoveryRemovesAbandonedImportRowsAndTemporaryOrFinalFiles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val temporaryId = java.util.UUID.randomUUID().toString()
        val temporaryFile = java.io.File(
            context.filesDir,
            "${com.cinebeat.android.media.AppPrivateMediaStore.MEDIA_DIRECTORY_NAME}/.$temporaryId.part",
        )
        temporaryFile.writeBytes(byteArrayOf(1, 2, 3))
        val finalId = java.util.UUID.randomUUID().toString()
        val finalFileName = "$finalId.media"
        val finalFile = store.resolve(finalFileName)
        finalFile.writeBytes(byteArrayOf(4, 5, 6))

        database.mediaAssetDao().insertAsset(importingAsset(temporaryId, "$temporaryId.media", 10L))
        database.mediaAssetDao().insertAsset(importingAsset(finalId, finalFileName, 11L))

        val report = com.cinebeat.android.media.MediaAssetRecovery(database, store)
            .recover(abandonedImportBeforeEpochMs = 20L)

        assertEquals(2, report.removedAssets)
        assertEquals(0, report.retainedForRetry)
        assertFalse(temporaryFile.exists())
        assertFalse(finalFile.exists())
        assertNull(database.mediaAssetDao().findAsset(temporaryId))
        assertNull(database.mediaAssetDao().findAsset(finalId))
    }

    @Test
    fun recoveryRemovesAbandonedPartialImportAfterDatabaseCloseAndReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "cinebeat-media-recovery-restart-test.db"
        context.deleteDatabase(databaseName)

        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val assetId = java.util.UUID.randomUUID().toString()
        val temporaryFile = java.io.File(
            context.filesDir,
            "${com.cinebeat.android.media.AppPrivateMediaStore.MEDIA_DIRECTORY_NAME}/.$assetId.part",
        )
        val finalFileName = "$assetId.media"
        val finalFile = store.resolve(finalFileName)
        temporaryFile.writeBytes(byteArrayOf(1, 2, 3, 4))

        val firstDatabase = Room.databaseBuilder(
            context,
            CinebeatDatabase::class.java,
            databaseName,
        ).build()
        try {
            firstDatabase.mediaAssetDao().insertAsset(
                importingAsset(assetId, finalFileName, 10L),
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
            assertNotNull(reopenedDatabase.mediaAssetDao().findAsset(assetId))

            val report = com.cinebeat.android.media.MediaAssetRecovery(
                reopenedDatabase,
                store,
            ).recover(abandonedImportBeforeEpochMs = 20L)

            assertEquals(1, report.removedAssets)
            assertEquals(0, report.retainedForRetry)
            assertFalse(temporaryFile.exists())
            assertFalse(finalFile.exists())
            assertNull(reopenedDatabase.mediaAssetDao().findAsset(assetId))
        } finally {
            reopenedDatabase.close()
            context.deleteDatabase(databaseName)
            temporaryFile.delete()
            finalFile.delete()
        }
    }

    @Test
    fun recoverySkipsImportCreatedAfterCurrentStartupBoundary() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val assetId = java.util.UUID.randomUUID().toString()
        val temporaryFile = java.io.File(
            context.filesDir,
            "${com.cinebeat.android.media.AppPrivateMediaStore.MEDIA_DIRECTORY_NAME}/.$assetId.part",
        )
        temporaryFile.writeBytes(byteArrayOf(7, 8, 9))
        database.mediaAssetDao().insertAsset(importingAsset(assetId, "$assetId.media", 20L))

        val report = com.cinebeat.android.media.MediaAssetRecovery(database, store)
            .recover(abandonedImportBeforeEpochMs = 20L)

        assertEquals(0, report.removedAssets)
        assertEquals(1, report.retainedForRetry)
        assertTrue(temporaryFile.isFile)
        assertNotNull(database.mediaAssetDao().findAsset(assetId))
        assertTrue(temporaryFile.delete())
    }

    @Test
    fun recoveryRemovesReadyUnreferencedAssetAfterDatabaseRestartSimulationWithoutChangingProjectAudio() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "cinebeat-ready-orphan-recovery-test.db"
        context.deleteDatabase(databaseName)
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val assetId = java.util.UUID.randomUUID().toString()
        val stored = store.copy(ByteArrayInputStream(byteArrayOf(4, 3, 2, 1)), maximumBytes = 16, mediaAssetId = assetId)

        val firstDatabase = Room.databaseBuilder(context, CinebeatDatabase::class.java, databaseName).build()
        try {
            val firstRepository = RoomProjectRepository(firstDatabase)
            firstRepository.save(
                projectJsonWithAssetReferences(
                    "process-kill-project",
                    "Process kill project",
                    "previous-audio",
                    "previous-clip",
                ),
            )
            firstDatabase.mediaAssetDao().insertAsset(readyAsset(assetId, stored.fileName))
        } finally {
            firstDatabase.close()
        }

        val reopenedDatabase = Room.databaseBuilder(context, CinebeatDatabase::class.java, databaseName).build()
        try {
            val report = com.cinebeat.android.media.MediaAssetRecovery(reopenedDatabase, store)
                .recover(abandonedImportBeforeEpochMs = Long.MAX_VALUE)

            assertEquals(1, report.removedAssets)
            assertEquals(0, report.retainedForRetry)
            assertFalse(store.resolve(stored.fileName).exists())
            assertNull(reopenedDatabase.mediaAssetDao().findAsset(assetId))
            assertEquals(
                "previous-audio",
                RoomProjectRepository(reopenedDatabase).findById("process-kill-project")?.audio?.assetId,
            )
        } finally {
            reopenedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun recoverySkipsReadyUnreferencedAssetCreatedAfterStartupBoundary() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.cinebeat.android.media.AppPrivateMediaStore(context)
        val assetId = java.util.UUID.randomUUID().toString()
        val stored = store.copy(ByteArrayInputStream(byteArrayOf(1, 2, 3)), maximumBytes = 16, mediaAssetId = assetId)
        database.mediaAssetDao().insertAsset(readyAsset(assetId, stored.fileName).copy(createdAtEpochMs = 20L))

        val report = com.cinebeat.android.media.MediaAssetRecovery(database, store)
            .recover(abandonedImportBeforeEpochMs = 20L)

        assertEquals(0, report.removedAssets)
        assertEquals(1, report.retainedForRetry)
        assertTrue(store.resolve(stored.fileName).isFile)
        assertNotNull(database.mediaAssetDao().findAsset(assetId))
        store.delete(stored.fileName)
        database.mediaAssetDao().deleteIfUnreferenced(assetId)
        Unit
    }

    @Test
    fun audioReplacementRejectsConcurrentReferenceChangeWithoutOverwritingIt() = runBlocking {
        repository.save(
            projectJsonWithAssetReferences(
                "audio-replacement-conflict",
                "Audio replacement conflict",
                "original-audio",
                "clip-asset",
            ),
        )
        val concurrentProject = repository.findById("audio-replacement-conflict")!!.copy(
            audio = ProjectAudioV1(assetId = "concurrent-audio", displayName = "concurrent.mp3"),
            audioWasPresent = true,
            updatedAt = "2026-12-18T00:00:01Z",
        )
        repository.save(ProjectFormatV1Json.encode(concurrentProject))

        assertThrows(ProjectAudioReferenceConflictException::class.java) {
            runBlocking {
                repository.replaceAudioIfUnchanged(
                    projectId = "audio-replacement-conflict",
                    expectedAudio = ProjectAudioV1(assetId = "original-audio"),
                    expectedAudioWasPresent = true,
                    replacementAudio = ProjectAudioV1(assetId = "replacement-audio", displayName = "replacement.mp3"),
                    updatedAt = "2026-12-18T00:00:02Z",
                    mediaAssetId = "not-ready-media",
                )
            }
        }

        assertEquals("concurrent-audio", repository.findById("audio-replacement-conflict")?.audio?.assetId)
    }

    private fun importingAsset(id: String, fileName: String, createdAtEpochMs: Long) =
        MediaAssetEntity(
            mediaAssetId = id,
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
        )

    private fun readyAsset(id: String, fileName: String) = MediaAssetEntity(
        mediaAssetId = id,
        fileName = fileName,
        displayName = "song.mp3",
        declaredMimeType = "audio/mpeg",
        detectedMimeType = "audio/mpeg",
        sizeBytes = 100,
        durationMs = 1000,
        sampleRateHz = 44100,
        channelCount = 2,
        state = MediaAssetEntity.STATE_READY,
        createdAtEpochMs = 1,
    )

    private fun projectJsonWithAssetReferences(
        projectId: String,
        name: String,
        audioAssetId: String?,
        clipAssetId: String,
    ): String {
        val audio = audioAssetId?.let { """"audio": {"assetId": "$it"},""" } ?: ""
        return """
            {
              "schemaVersion": 1,
              "projectId": "$projectId",
              "name": "$name",
              "createdAt": "2026-12-17T00:00:00Z",
              $audio
              "timeline": {
                "durationMs": 1000,
                "tracks": [{
                  "trackId": "track",
                  "kind": "audio",
                  "clips": [{
                    "clipId": "clip",
                    "assetId": "$clipAssetId",
                    "startMs": 0,
                    "durationMs": 1000
                  }]
                }]
              }
            }
        """.trimIndent()
    }


    private fun projectJson(
        projectId: String,
        name: String,
        updatedAt: String? = null,
    ): String {
        val updatedAtLine = updatedAt?.let { "\"updatedAt\": \"$it\"," } ?: ""
        return """
            {
              "schemaVersion": 1,
              "projectId": "$projectId",
              "name": "$name",
              "createdAt": "2026-12-17T00:00:00Z",
              $updatedAtLine
              "timeline": {
                "durationMs": 0,
                "tracks": []
              }
            }
        """.trimIndent()
    }
}
