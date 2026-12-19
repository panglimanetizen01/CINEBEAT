package com.cinebeat.android.media

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidMediaAssetImporterTest {
    private val instrumentationContext = InstrumentationRegistry.getInstrumentation().context
    private val appContext = ApplicationProvider.getApplicationContext<Context>()
    private val isolatedFilesDir = File(appContext.filesDir, "media-import-test-" + UUID.randomUUID())
    private val mediaContext = object : ContextWrapper(appContext) {
        override fun getFilesDir(): File = isolatedFilesDir
    }
    private lateinit var mediaStore: AppPrivateMediaStore
    private var importedFileName: String? = null
    private var sourceFile: File? = null
    private var providerFixtureDir: File? = null
    private var grantedUri: Uri? = null

    @Before
    fun setUp() {
        providerFixtureDir = File(
            instrumentationContext.filesDir,
            TestAudioDocumentsProvider.PROVIDER_FIXTURE_DIRECTORY,
        ).apply {
            check(mkdirs() || isDirectory) {
                "Unable to create DocumentsProvider fixture directory: $this"
            }
        }
        check(isolatedFilesDir.mkdirs() || isolatedFilesDir.isDirectory) {
            "Unable to create isolated media-import test directory: $isolatedFilesDir"
        }
        mediaStore = AppPrivateMediaStore(mediaContext)
    }

    private fun grantReadPermission(uri: Uri) {
        instrumentationContext.grantUriPermission(
            appContext.packageName,
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        grantedUri = uri
    }

    @After
    fun cleanup() {
        importedFileName?.let(mediaStore::delete)
        sourceFile?.delete()
        grantedUri?.let {
            instrumentationContext.revokeUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        providerFixtureDir?.deleteRecursively()
        isolatedFilesDir.deleteRecursively()
    }

    @Test(timeout = 15_000)
    fun copiesAudioFromDocumentsProviderIntoPrivateStorage() {
        val payload = ByteArray(16_384) { index -> (index % 251).toByte() }
        val source = File(checkNotNull(providerFixtureDir), "cinebeat-documents-provider-fixture.wav").apply { writeBytes(payload) }
        sourceFile = source
        val uri = DocumentsContract.buildDocumentUri(
            TestAudioDocumentsProvider.AUTHORITY,
            source.name,
        )
        grantReadPermission(uri)
        val assetId = UUID.randomUUID().toString()
        val imported = AndroidMediaAssetImporter(appContext.contentResolver, mediaStore).import(
            uri = uri,
            maximumBytes = payload.size.toLong(),
            mediaAssetId = assetId,
        )
        importedFileName = imported.fileName

        assertEquals(assetId, imported.mediaAssetId)
        assertEquals("provider-fixture.wav", imported.displayName)
        assertEquals(payload.size.toLong(), imported.providerSizeBytes)
        assertEquals(payload.size.toLong(), imported.copiedSizeBytes)
        assertArrayEquals(payload, mediaStore.resolve(imported.fileName).readBytes())
    }

    @Test(timeout = 15_000)
    fun importsWhenDocumentsProviderDoesNotReportSizeAndStreamingLimitIsEnforced() {
        val payload = ByteArray(8_192) { index -> (index % 239).toByte() }
        val source = File(checkNotNull(providerFixtureDir), "cinebeat-documents-provider-unknown-size.wav").apply { writeBytes(payload) }
        sourceFile = source
        val uri = DocumentsContract.buildDocumentUri(
            TestAudioDocumentsProvider.AUTHORITY,
            source.name,
        )
        grantReadPermission(uri)
        val assetId = UUID.randomUUID().toString()
        val imported = AndroidMediaAssetImporter(appContext.contentResolver, mediaStore).import(
            uri = uri,
            maximumBytes = payload.size.toLong(),
            mediaAssetId = assetId,
        )
        importedFileName = imported.fileName

        assertEquals(null, imported.providerSizeBytes)
        assertEquals(payload.size.toLong(), imported.copiedSizeBytes)
        assertArrayEquals(payload, mediaStore.resolve(imported.fileName).readBytes())
    }

    @Test(timeout = 15_000)
    fun rejectsProviderPayloadAboveConfiguredLimitAndCleansPartialFiles() {
        val payload = ByteArray(16_384) { index -> (index % 223).toByte() }
        val source = File(checkNotNull(providerFixtureDir), "cinebeat-documents-provider-over-limit.wav").apply { writeBytes(payload) }
        sourceFile = source
        val uri = DocumentsContract.buildDocumentUri(
            TestAudioDocumentsProvider.AUTHORITY,
            source.name,
        )
        grantReadPermission(uri)
        val assetId = UUID.randomUUID().toString()
        try {
            AndroidMediaAssetImporter(appContext.contentResolver, mediaStore).import(
                uri = uri,
                maximumBytes = 4_096L,
                mediaAssetId = assetId,
            )
            throw AssertionError("Expected the provider stream to exceed the configured limit")
        } catch (_: MediaImportLimitExceededException) {
            val finalFile = mediaStore.resolve("$assetId.media")
            val temporaryFile = File(finalFile.parentFile, ".$assetId.part")
            assertTrue(!finalFile.exists())
            assertTrue(!temporaryFile.exists())
        }
    }
}
