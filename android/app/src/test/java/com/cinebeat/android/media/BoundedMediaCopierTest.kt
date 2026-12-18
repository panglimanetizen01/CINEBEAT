package com.cinebeat.android.media

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.CancellationException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundedMediaCopierTest {
    @Test
    fun copiesInputInBoundedChunksAndReturnsActualByteCount() {
        val bytes = ByteArray(257) { it.toByte() }
        val output = ByteArrayOutputStream()
        val copied = BoundedMediaCopier(bufferSizeBytes = 17)
            .copy(ByteArrayInputStream(bytes), output, maximumBytes = 257)
        assertEquals(257L, copied)
        assertArrayEquals(bytes, output.toByteArray())
    }

    @Test
    fun rejectsActualBytesAboveConfiguredLimit() {
        val output = ByteArrayOutputStream()
        assertThrows(MediaImportLimitExceededException::class.java) {
            BoundedMediaCopier(bufferSizeBytes = 4)
                .copy(ByteArrayInputStream(ByteArray(10)), output, maximumBytes = 9)
        }
        assertEquals(8, output.size())
    }

    @Test
    fun acceptsExactLimit() {
        val output = ByteArrayOutputStream()
        val copied = BoundedMediaCopier()
            .copy(ByteArrayInputStream(ByteArray(10)), output, maximumBytes = 10)
        assertEquals(10L, copied)
    }

    @Test
    fun rejectsEmptyInput() {
        assertThrows(EmptyMediaInputException::class.java) {
            BoundedMediaCopier().copy(
                ByteArrayInputStream(ByteArray(0)),
                ByteArrayOutputStream(),
                maximumBytes = 10,
            )
        }
    }

    @Test
    fun reportsActualCopiedBytesWhenProviderSizeIsUnknown() {
        val progress = mutableListOf<MediaImportProgress>()
        val copied = BoundedMediaCopier(bufferSizeBytes = 4).copy(
            input = ByteArrayInputStream(ByteArray(9)),
            output = ByteArrayOutputStream(),
            maximumBytes = 16,
            control = MediaImportControl(onProgress = { progress.add(it) }),
            totalBytes = null,
        )

        assertEquals(9L, copied)
        assertEquals(listOf(0L, 4L, 8L, 9L), progress.map { it.bytesCopied })
        assertTrue(progress.all { it.totalBytes == null && it.percent == null })
    }

    @Test
    fun cancellationStopsAtChunkBoundaryAndPreservesOnlyWrittenPrefix() {
        val cancellation = MediaImportCancellation()
        val output = ByteArrayOutputStream()
        val control = MediaImportControl(
            isCancelled = { cancellation.isCancelled },
            onProgress = { progress -> if (progress.bytesCopied >= 4L) cancellation.cancel() },
        )

        assertThrows(CancellationException::class.java) {
            BoundedMediaCopier(bufferSizeBytes = 4).copy(
                input = ByteArrayInputStream(ByteArray(12)),
                output = output,
                maximumBytes = 16,
                control = control,
            )
        }

        assertEquals(4, output.size())
    }

    @Test
    fun rejectsInvalidLimitsAndBufferSizes() {
        assertThrows(IllegalArgumentException::class.java) {
            BoundedMediaCopier().copy(ByteArrayInputStream(byteArrayOf(1)), ByteArrayOutputStream(), 0)
        }
        assertThrows(IllegalArgumentException::class.java) { BoundedMediaCopier(bufferSizeBytes = 0) }
    }

    @Test
    fun propagatesInputFailure() {
        val failingInput = object : ByteArrayInputStream(byteArrayOf(1, 2, 3)) {
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                throw IOException("provider stream failed")
            }
        }
        assertThrows(IOException::class.java) {
            BoundedMediaCopier().copy(failingInput, ByteArrayOutputStream(), 10)
        }
    }

    @Test
    fun handlesInputStreamReturningZeroFromBulkRead() {
        val bytes = byteArrayOf(3, 1, 4, 1, 5)
        val input = object : ByteArrayInputStream(bytes) {
            private var returnZero = true

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (returnZero) {
                    returnZero = false
                    return 0
                }
                return super.read(buffer, offset, length)
            }
        }
        val output = ByteArrayOutputStream()

        val copied = BoundedMediaCopier(bufferSizeBytes = 4)
            .copy(input, output, maximumBytes = bytes.size.toLong())

        assertEquals(bytes.size.toLong(), copied)
        assertArrayEquals(bytes, output.toByteArray())
    }

    @Test
    fun enforcesMaximumWhenBulkReadReturnsZero() {
        val input = object : ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)) {
            private var returnZero = true

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (returnZero) {
                    returnZero = false
                    return 0
                }
                return super.read(buffer, offset, length)
            }
        }
        val output = ByteArrayOutputStream()

        assertThrows(MediaImportLimitExceededException::class.java) {
            BoundedMediaCopier(bufferSizeBytes = 4)
                .copy(input, output, maximumBytes = 3L)
        }
        assertEquals(3, output.size())
        assertArrayEquals(byteArrayOf(1, 2, 3), output.toByteArray())
    }
}
