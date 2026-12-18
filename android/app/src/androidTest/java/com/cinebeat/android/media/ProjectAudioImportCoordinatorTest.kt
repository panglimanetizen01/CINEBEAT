package com.cinebeat.android.media

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cinebeat.android.data.persistence.CinebeatDatabase
import com.cinebeat.android.data.persistence.MediaAssetEntity
import com.cinebeat.android.data.persistence.RoomProjectRepository
import com.cinebeat.android.project.ProjectAudioV1
import com.cinebeat.android.project.ProjectFormatV1Json
import com.cinebeat.android.project.ProjectV1
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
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
import java.io.ByteArrayInputStream
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ProjectAudioImportCoordinatorTest {
    private lateinit var database: CinebeatDatabase
    private lateinit var projects: RoomProjectRepository
    private lateinit var mediaStore: AppPrivateMediaStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CinebeatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        projects = RoomProjectRepository(database)
        mediaStore = AppPrivateMediaStore(context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun successfulImportCreatesProjectReferenceAndPersistsDecodedMetadata() {
        runBlocking {
            projects.save(ProjectFormatV1Json.encode(project("audio-project")))
            val importer = RoomMediaAssetImporter(
                documentImporter = SelectedMediaDocumentImporter { _, maximumBytes, mediaAssetId ->
                    val stored = mediaStore.copy(ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)), maximumBytes, mediaAssetId)
                    ImportedMediaFile(
                        mediaAssetId = mediaAssetId,
                        fileName = stored.fileName,
                        displayName = "song.mp3",
                        declaredMimeType = "audio/mpeg",
                        providerSizeBytes = null,
                        copiedSizeBytes = stored.sizeBytes,
                    )
                },
                database = database,
                mediaStore = mediaStore,
                validator = AudioMediaValidator {
                    DecodedAudioMetadata("audio/mpeg", 1250L, 48000, 2)
                },
            )
            val coordinator = ProjectAudioImportCoordinator(
                projects = projects,
                importer = importer,
                referenceIdGenerator = { "project-audio-reference" },
                clock = { Instant.parse("2026-12-18T00:00:00Z") },
            )

            val updated = coordinator.importAudio(
                projectId = "audio-project",
                uri = Uri.parse("content://test.provider/document/1"),
                maximumBytes = Long.MAX_VALUE,
            )

            assertEquals("project-audio-reference", updated.audio?.assetId)
            assertEquals("song.mp3", updated.audio?.displayName)
            assertEquals(1250L, updated.audio?.durationMs)
            assertEquals(48000L, updated.audio?.sampleRateHz)
            assertEquals(2, updated.audio?.channels)
            val link = database.mediaAssetDao().findProjectAssetLink("audio-project", "project-audio-reference")
            assertNotNull(link?.mediaAssetId)
            val asset = database.mediaAssetDao().findAsset(link!!.mediaAssetId!!)!!
            assertEquals(MediaAssetEntity.STATE_READY, asset.state)
            assertTrue(mediaStore.resolve(asset.fileName).isFile)
            mediaStore.delete(asset.fileName)
        }
    }

    @Test
    fun failedImportRestoresPreviousAudioReferenceAndRemovesPartialAsset() = runBlocking {
        val original = project("rollback-project").copy(
            audio = ProjectAudioV1(assetId = "previous-audio", displayName = "previous.mp3"),
            audioWasPresent = true,
        )
        projects.save(ProjectFormatV1Json.encode(original))
        var partialFileName: String? = null
        val importer = RoomMediaAssetImporter(
            documentImporter = SelectedMediaDocumentImporter { _, maximumBytes, mediaAssetId ->
                val stored = mediaStore.copy(ByteArrayInputStream(byteArrayOf(9, 8, 7)), maximumBytes, mediaAssetId)
                partialFileName = stored.fileName
                ImportedMediaFile(
                    mediaAssetId = mediaAssetId,
                    fileName = stored.fileName,
                    displayName = "broken.mp3",
                    declaredMimeType = "audio/mpeg",
                    providerSizeBytes = null,
                    copiedSizeBytes = stored.sizeBytes,
                )
            },
            database = database,
            mediaStore = mediaStore,
            validator = AudioMediaValidator {
                throw AudioMediaValidationException("Invalid audio payload")
            },
        )
        val coordinator = ProjectAudioImportCoordinator(
            projects = projects,
            importer = importer,
            referenceIdGenerator = { "replacement-audio-reference" },
        )

        assertThrows(AudioMediaValidationException::class.java) {
            runBlocking {
                coordinator.importAudio(
                    projectId = "rollback-project",
                    uri = Uri.parse("content://test.provider/document/broken"),
                    maximumBytes = Long.MAX_VALUE,
                )
            }
        }

        val restored = projects.findById("rollback-project")
        assertEquals("previous-audio", restored?.audio?.assetId)
        assertEquals("previous.mp3", restored?.audio?.displayName)
        assertNull(database.mediaAssetDao().findProjectAssetLink("rollback-project", "replacement-audio-reference"))
        assertTrue(database.mediaAssetDao().listAssets().isEmpty())
        assertFalse(mediaStore.resolve(partialFileName!!).exists())
    }


    @Test
    fun postCommitMetadataFailureRetainsProjectReferenceAndCommittedRoomLink() = runBlocking {
        projects.save(ProjectFormatV1Json.encode(project("post-commit-metadata-failure")))
        database.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_final_audio_metadata_insert
            BEFORE INSERT ON projects
            WHEN instr(NEW.documentJson, 'song.mp3') > 0
            BEGIN
                SELECT RAISE(ABORT, 'injected post-commit metadata failure');
            END
            """.trimIndent(),
        )
        database.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_final_audio_metadata_update
            BEFORE UPDATE OF documentJson ON projects
            WHEN instr(NEW.documentJson, 'song.mp3') > 0
            BEGIN
                SELECT RAISE(ABORT, 'injected post-commit metadata failure');
            END
            """.trimIndent(),
        )
        val importer = RoomMediaAssetImporter(
            documentImporter = SelectedMediaDocumentImporter { _, maximumBytes, mediaAssetId ->
                val stored = mediaStore.copy(
                    ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)),
                    maximumBytes,
                    mediaAssetId,
                )
                ImportedMediaFile(
                    mediaAssetId = mediaAssetId,
                    fileName = stored.fileName,
                    displayName = "song.mp3",
                    declaredMimeType = "audio/mpeg",
                    providerSizeBytes = null,
                    copiedSizeBytes = stored.sizeBytes,
                )
            },
            database = database,
            mediaStore = mediaStore,
            validator = AudioMediaValidator {
                DecodedAudioMetadata("audio/mpeg", 1250L, 48000, 2)
            },
        )
        val coordinator = ProjectAudioImportCoordinator(
            projects = projects,
            importer = importer,
            referenceIdGenerator = { "committed-audio-reference" },
        )

        assertThrows(android.database.sqlite.SQLiteConstraintException::class.java) {
            runBlocking {
                coordinator.importAudio(
                    projectId = "post-commit-metadata-failure",
                    uri = Uri.parse("content://test.provider/document/post-commit"),
                    maximumBytes = Long.MAX_VALUE,
                )
            }
        }

        val persisted = projects.findById("post-commit-metadata-failure")
        assertEquals("committed-audio-reference", persisted?.audio?.assetId)
        assertNull(persisted?.audio?.displayName)
        val link = database.mediaAssetDao().findProjectAssetLink(
            "post-commit-metadata-failure",
            "committed-audio-reference",
        )
        assertNotNull(link?.mediaAssetId)
        val asset = database.mediaAssetDao().findAsset(link!!.mediaAssetId!!)!!
        assertEquals(MediaAssetEntity.STATE_READY, asset.state)
        assertTrue(mediaStore.resolve(asset.fileName).isFile)
        mediaStore.delete(asset.fileName)
        Unit
    }

    @Test
    fun cancellationDuringCopyRollsBackProjectReferenceAndRemovesPartialAsset() = runBlocking {
        val original = project("cancel-copy-project").copy(
            audio = ProjectAudioV1(assetId = "previous-audio", displayName = "previous.mp3"),
            audioWasPresent = true,
        )
        projects.save(ProjectFormatV1Json.encode(original))
        val directory = java.io.File(
            ApplicationProvider.getApplicationContext<Context>().filesDir,
            AppPrivateMediaStore.MEDIA_DIRECTORY_NAME,
        )
        val before = directory.list()?.toSet().orEmpty()
        val importer = RoomMediaAssetImporter(
            documentImporter = object : CancellableSelectedMediaDocumentImporter {
                override fun import(uri: Uri, maximumBytes: Long, mediaAssetId: String): ImportedMediaFile =
                    import(uri, maximumBytes, mediaAssetId, MediaImportControl.NONE)

                override fun import(
                    uri: Uri,
                    maximumBytes: Long,
                    mediaAssetId: String,
                    control: MediaImportControl,
                ): ImportedMediaFile {
                    val stored = mediaStore.copy(
                        input = ByteArrayInputStream(ByteArray(12) { it.toByte() }),
                        maximumBytes = maximumBytes,
                        mediaAssetId = mediaAssetId,
                        control = control,
                    )
                    return ImportedMediaFile(
                        mediaAssetId = mediaAssetId,
                        fileName = stored.fileName,
                        displayName = "cancelled.mp3",
                        declaredMimeType = "audio/mpeg",
                        providerSizeBytes = null,
                        copiedSizeBytes = stored.sizeBytes,
                    )
                }
            },
            database = database,
            mediaStore = mediaStore,
            validator = AudioMediaValidator { DecodedAudioMetadata("audio/mpeg", 1000L, 48000, 2) },
        )
        val coordinator = ProjectAudioImportCoordinator(
            projects = projects,
            importer = importer,
            referenceIdGenerator = { "cancelled-copy-reference" },
        )
        lateinit var importJob: Job
        importJob = launch(start = CoroutineStart.LAZY) {
            coordinator.importAudio(
                projectId = "cancel-copy-project",
                uri = Uri.parse("content://test.provider/document/cancel-copy"),
                maximumBytes = Long.MAX_VALUE,
                onProgress = { progress ->
                    if (progress.stage == MediaImportStage.COPYING && progress.bytesCopied > 0L) {
                        importJob.cancel()
                    }
                },
            )
        }

        importJob.start()
        importJob.join()

        assertTrue(importJob.isCancelled)
        assertEquals("previous-audio", projects.findById("cancel-copy-project")?.audio?.assetId)
        assertTrue(database.mediaAssetDao().listAssets().isEmpty())
        assertEquals(before, directory.list()?.toSet().orEmpty())
    }

    @Test
    fun cancellationDuringDecoderValidationRemovesStoredFileAndRegistryRow() = runBlocking {
        val original = project("cancel-decode-project").copy(
            audio = ProjectAudioV1(assetId = "previous-audio", displayName = "previous.mp3"),
            audioWasPresent = true,
        )
        projects.save(ProjectFormatV1Json.encode(original))
        val directory = java.io.File(
            ApplicationProvider.getApplicationContext<Context>().filesDir,
            AppPrivateMediaStore.MEDIA_DIRECTORY_NAME,
        )
        val before = directory.list()?.toSet().orEmpty()
        val importer = RoomMediaAssetImporter(
            documentImporter = SelectedMediaDocumentImporter { _, maximumBytes, mediaAssetId ->
                val stored = mediaStore.copy(ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)), maximumBytes, mediaAssetId)
                ImportedMediaFile(
                    mediaAssetId = mediaAssetId,
                    fileName = stored.fileName,
                    displayName = "cancelled-decode.mp3",
                    declaredMimeType = "audio/mpeg",
                    providerSizeBytes = null,
                    copiedSizeBytes = stored.sizeBytes,
                )
            },
            database = database,
            mediaStore = mediaStore,
            validator = object : CancellableAudioMediaValidator {
                override fun validate(file: java.io.File): DecodedAudioMetadata =
                    DecodedAudioMetadata("audio/mpeg", 1000L, 48000, 2)

                override fun validate(file: java.io.File, control: MediaImportControl): DecodedAudioMetadata {
                    control.ensureActive()
                    return DecodedAudioMetadata("audio/mpeg", 1000L, 48000, 2)
                }
            },
        )
        val coordinator = ProjectAudioImportCoordinator(
            projects = projects,
            importer = importer,
            referenceIdGenerator = { "cancelled-decode-reference" },
        )
        lateinit var importJob: Job
        importJob = launch(start = CoroutineStart.LAZY) {
            coordinator.importAudio(
                projectId = "cancel-decode-project",
                uri = Uri.parse("content://test.provider/document/cancel-decode"),
                maximumBytes = Long.MAX_VALUE,
                onProgress = { progress ->
                    if (progress.stage == MediaImportStage.VALIDATING) importJob.cancel()
                },
            )
        }

        importJob.start()
        importJob.join()

        assertTrue(importJob.isCancelled)
        assertEquals("previous-audio", projects.findById("cancel-decode-project")?.audio?.assetId)
        assertTrue(database.mediaAssetDao().listAssets().isEmpty())
        assertEquals(before, directory.list()?.toSet().orEmpty())
    }

    private fun project(id: String): ProjectV1 = ProjectV1(
        projectId = id,
        name = "Project",
        createdAt = "2026-12-18T00:00:00Z",
        timelineDurationMs = 0,
        tracks = emptyList(),
    )
}
