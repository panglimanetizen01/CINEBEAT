package com.cinebeat.android.media

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import java.io.ByteArrayInputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppPrivateMediaStoreTest {
    @Test
    fun copiesBytesToAppPrivateStorageWithOpaqueFilename() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPrivateMediaStore(context)
        val bytes = ByteArray(4096) { (it % 251).toByte() }

        val stored = store.copy(ByteArrayInputStream(bytes), maximumBytes = 4096)
        try {
            val file = store.resolve(stored.fileName)
            assertTrue(file.isFile)
            assertTrue(file.canonicalPath.startsWith(context.filesDir.canonicalPath))
            assertEquals(stored.mediaAssetId, file.name.removeSuffix(".media"))
            assertEquals(bytes.size.toLong(), stored.sizeBytes)
            assertArrayEquals(bytes, file.readBytes())
        } finally {
            store.delete(stored.fileName)
        }
    }

    @Test
    fun failedOverLimitCopyLeavesNoTemporaryOrFinalFile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPrivateMediaStore(context)
        val directory = java.io.File(context.filesDir, AppPrivateMediaStore.MEDIA_DIRECTORY_NAME)
        val before = directory.list()?.toSet().orEmpty()

        assertThrows(MediaImportLimitExceededException::class.java) {
            store.copy(ByteArrayInputStream(ByteArray(32)), maximumBytes = 16)
        }

        assertEquals(before, directory.list()?.toSet().orEmpty())
    }

    @Test
    fun rejectsPathTraversalAndNonAssetFilenames() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPrivateMediaStore(context)

        assertThrows(IllegalArgumentException::class.java) { store.resolve("../outside.media") }
        assertThrows(IllegalArgumentException::class.java) { store.resolve("user-supplied-name.mp3") }
    }
}
