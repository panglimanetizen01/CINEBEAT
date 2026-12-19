package com.cinebeat.android.media

import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.os.Bundle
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
    private val appContext = ApplicationProvider.getApplicationContext<Context>()
    private val instrumentationContext = InstrumentationRegistry.getInstrumentation().context
    private val instrumentationPackage = instrumentationContext.packageName
    private val isolatedFilesDir = File(appContext.filesDir, "media-import-test-" + UUID.randomUUID())
    private val mediaContext = object : ContextWrapper(appContext) {
        override fun getFilesDir(): File = isolatedFilesDir
    }
    private lateinit var mediaStore: AppPrivateMediaStore
    private var importedFileName: String? = null
    private var grantedUri: Uri? = null

    @Before
    fun setUp() {
        check(isolatedFilesDir.mkdirs() || isolatedFilesDir.isDirectory) {
            "Unable to create isolated media-import test directory: $isolatedFilesDir"
        }
        mediaStore = AppPrivateMediaStore(mediaContext)
    }

    private fun providerCall(method: String, extras: Bundle) = instrumentationContext.contentResolver.call(
        Uri.parse("content://${TestAudioDocumentsGrantProvider.AUTHORITY}"),
        method,
        null,
        extras,
    )

    private fun grantReadPermission(uri: Uri) {
        check(instrumentationPackage == TestAudioDocumentsProvider.TEST_CLIENT_PACKAGE) {
            "Unexpected instrumentation package for the DocumentsProvider fixture"
        }
        val extras = Bundle().apply {
            putString(TestAudioDocumentsGrantProvider.EXTRA_TARGET_PACKAGE, instrumentationPackage)
            putString(TestAudioDocumentsGrantProvider.EXTRA_URI, uri.toString())
        }
        val result = providerCall(TestAudioDocumentsGrantProvider.METHOD_GRANT_READ, extras)
        check(result?.getBoolean(TestAudioDocumentsGrantProvider.EXTRA_RESULT) == true) {
            "Test provider did not grant the requested read URI permission"
        }
        grantedUri = uri
    }

    private fun revokeReadPermission(uri: Uri) {
        val extras = Bundle().apply {
            putString(TestAudioDocumentsGrantProvider.EXTRA_URI, uri.toString())
        }
        check(providerCall(TestAudioDocumentsGrantProvider.METHOD_REVOKE_READ, extras)
            ?.getBoolean(TestAudioDocumentsGrantProvider.EXTRA_RESULT) == true) {
            "Test provider did not revoke the read URI permission"
        }
    }

    @After
    fun cleanup() {
        importedFileName?.let(mediaStore::delete)
        grantedUri?.let(::revokeReadPermission)
        isolatedFilesDir.deleteRecursively()
    }

    @Test(timeout = 15_000)
    fun copiesAudioFromDocumentsProviderIntoPrivateStorage() {
        val payload = ByteArray(16_384) { index -> (index % 251).toByte() }
        val uri = DocumentsContract.buildDocumentUri(
            TestAudioDocumentsProvider.AUTHORITY,
            "fixture-16384",
        )
        grantReadPermission(uri)
        val assetId = UUID.randomUUID().toString()
        val imported = AndroidMediaAssetImporter(instrumentationContext.contentResolver, mediaStore).import(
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
    fun importsUnknownSizeDocumentsProviderPayloadWithinStreamingLimit() {
        val payload = ByteArray(8_192) { index -> (index % 239).toByte() }
        val uri = DocumentsContract.buildDocumentUri(
            TestAudioDocumentsProvider.AUTHORITY,
            "unknown-size-8192",
        )
        grantReadPermission(uri)
        val assetId = UUID.randomUUID().toString()
        val imported = AndroidMediaAssetImporter(instrumentationContext.contentResolver, mediaStore).import(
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
    fun rejectsUnknownSizeProviderPayloadAboveConfiguredLimitAndCleansPartialFiles() {
        val payload = ByteArray(16_384) { index -> (index % 223).toByte() }
        val uri = DocumentsContract.buildDocumentUri(
            TestAudioDocumentsProvider.AUTHORITY,
            "over-limit-16384",
        )
        grantReadPermission(uri)
        val assetId = UUID.randomUUID().toString()
        try {
            AndroidMediaAssetImporter(instrumentationContext.contentResolver, mediaStore).import(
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
