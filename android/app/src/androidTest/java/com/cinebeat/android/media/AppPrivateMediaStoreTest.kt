package com.cinebeat.android.media

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import android.os.Build
import android.os.StatFs
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import java.io.ByteArrayInputStream
import java.io.InputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

private class ZeroFilledInputStream(
    private var remainingBytes: Long,
) : InputStream() {
    override fun read(): Int {
        if (remainingBytes <= 0L) return -1
        remainingBytes--
        return 0
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remainingBytes <= 0L) return -1
        val count = minOf(length.toLong(), remainingBytes).toInt()
        java.util.Arrays.fill(buffer, offset, offset + count, 0.toByte())
        remainingBytes -= count
        return count
    }
}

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
    fun partialProviderReadFailureRemovesTemporaryAndFinalFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPrivateMediaStore(context)
        val assetId = java.util.UUID.randomUUID().toString()
        val directory = java.io.File(context.filesDir, AppPrivateMediaStore.MEDIA_DIRECTORY_NAME)
        val temporary = java.io.File(directory, ".$assetId.part")
        val finalFile = store.resolve("$assetId.media")
        var emittedPrefix = false
        val failingInput = object : java.io.InputStream() {
            override fun read(): Int = throw java.io.IOException("Unexpected single-byte read")

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (!emittedPrefix) {
                    emittedPrefix = true
                    val prefix = byteArrayOf(1, 2, 3, 4)
                    System.arraycopy(prefix, 0, buffer, offset, prefix.size)
                    return prefix.size
                }
                throw java.io.IOException("Simulated provider read failure after partial data")
            }
        }

        assertThrows(java.io.IOException::class.java) {
            store.copy(failingInput, maximumBytes = 16, mediaAssetId = assetId)
        }

        assertFalse(temporary.exists())
        assertFalse(finalFile.exists())
    }
    @Test
    fun partialDestinationWriteFailureRemovesTemporaryAndFinalFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPrivateMediaStore(context)
        val assetId = java.util.UUID.randomUUID().toString()
        val directory = java.io.File(context.filesDir, AppPrivateMediaStore.MEDIA_DIRECTORY_NAME)
        val temporary = java.io.File(directory, ".$assetId.part")
        val finalFile = store.resolve("$assetId.media")
        store.outputStreamFactory = { file ->
            object : java.io.FileOutputStream(file) {
                override fun write(buffer: ByteArray, offset: Int, length: Int) {
                    super.write(buffer, offset, minOf(length, 2))
                    throw java.io.IOException("Simulated destination write failure after partial output")
                }
            }
        }

        assertThrows(java.io.IOException::class.java) {
            store.copy(ByteArrayInputStream(ByteArray(16) { it.toByte() }), maximumBytes = 16, mediaAssetId = assetId)
        }

        assertFalse(temporary.exists())
        assertFalse(finalFile.exists())
    }

    @Test
    fun syncFailureAfterCompleteWriteRemovesTemporaryAndFinalFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPrivateMediaStore(context)
        val assetId = java.util.UUID.randomUUID().toString()
        val directory = java.io.File(context.filesDir, AppPrivateMediaStore.MEDIA_DIRECTORY_NAME)
        val temporary = java.io.File(directory, ".$assetId.part")
        val finalFile = store.resolve("$assetId.media")
        store.syncOutput = {
            throw java.io.IOException("Simulated fsync failure after complete write")
        }

        assertThrows(java.io.IOException::class.java) {
            store.copy(
                ByteArrayInputStream(ByteArray(16) { it.toByte() }),
                maximumBytes = 16,
                mediaAssetId = assetId,
            )
        }

        assertFalse(temporary.exists())
        assertFalse(finalFile.exists())
    }

    @Test
    fun realFilesystemEnospcRemovesTemporaryAndFinalFiles() {
        val isEmulator = Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
            Build.HARDWARE.equals("ranchu", ignoreCase = true) ||
            Build.HARDWARE.equals("goldfish", ignoreCase = true) ||
            Build.MODEL.contains("sdk_gphone", ignoreCase = true)
        assumeTrue("Filesystem exhaustion is restricted to the CI emulator", isEmulator)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPrivateMediaStore(context)
        val assetId = java.util.UUID.randomUUID().toString()
        val directory = java.io.File(context.filesDir, AppPrivateMediaStore.MEDIA_DIRECTORY_NAME)
        val temporary = java.io.File(directory, ".$assetId.part")
        val finalFile = store.resolve("$assetId.media")
        val reservation = java.io.File(context.filesDir, ".enospc-reservation-$assetId.bin")
        val reserveBytes = 128L * 1024L * 1024L
        val availableBytes = StatFs(context.filesDir.absolutePath).availableBytes
        assertTrue("CI emulator must have at least 192 MiB available before reservation", availableBytes > reserveBytes + 64L * 1024L * 1024L)

        var reservationFd: java.io.FileDescriptor? = null
        try {
            reservationFd = Os.open(
                reservation.absolutePath,
                OsConstants.O_CREAT or OsConstants.O_RDWR or OsConstants.O_TRUNC,
                0x180,
            )
            val bytesToReserve = availableBytes - reserveBytes
            try {
                Os.posix_fallocate(reservationFd, 0L, bytesToReserve)
            } catch (error: ErrnoException) {
                if (error.errno != OsConstants.ENOSPC) throw error
            }
            Os.fsync(reservationFd)
            Os.close(reservationFd)
            reservationFd = null

            val remainingBytes = StatFs(context.filesDir.absolutePath).availableBytes
            assertTrue(
                "Filesystem reservation must leave only the configured safety margin",
                remainingBytes <= reserveBytes + 32L * 1024L * 1024L,
            )

            val failure = assertThrows(java.io.IOException::class.java) {
                store.copy(
                    ZeroFilledInputStream(512L * 1024L * 1024L),
                    maximumBytes = 512L * 1024L * 1024L,
                    mediaAssetId = assetId,
                )
            }
            assertTrue(
                failure.message.orEmpty().contains("ENOSPC", ignoreCase = true) ||
                    failure.message.orEmpty().contains("No space left on device", ignoreCase = true),
            )
            assertFalse(temporary.exists())
            assertFalse(finalFile.exists())
        } finally {
            reservationFd?.let { descriptor -> runCatching { Os.close(descriptor) } }
            reservation.delete()
        }
    }

    @Test
    fun rejectsPathTraversalAndNonAssetFilenames() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPrivateMediaStore(context)

        assertThrows(IllegalArgumentException::class.java) { store.resolve("../outside.media") }
        assertThrows(IllegalArgumentException::class.java) { store.resolve("user-supplied-name.mp3") }
    }
}
