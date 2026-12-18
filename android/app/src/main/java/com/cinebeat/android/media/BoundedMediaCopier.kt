package com.cinebeat.android.media

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Copies an untrusted stream with a fixed-size buffer and a mandatory byte ceiling.
 * The caller owns both streams. A failed copy may have written a prefix; callers
 * must discard the destination on every failure.
 */
class BoundedMediaCopier(
    private val bufferSizeBytes: Int = DEFAULT_BUFFER_SIZE_BYTES,
) {
    init {
        require(bufferSizeBytes in 1..MAX_BUFFER_SIZE_BYTES) {
            "bufferSizeBytes must be between 1 and $MAX_BUFFER_SIZE_BYTES"
        }
    }

    @Throws(IOException::class)
    fun copy(
        input: InputStream,
        output: OutputStream,
        maximumBytes: Long,
        control: MediaImportControl = MediaImportControl.NONE,
        totalBytes: Long? = null,
    ): Long {
        require(maximumBytes > 0L) { "maximumBytes must be positive" }
        val buffer = ByteArray(bufferSizeBytes)
        var copied = 0L
        control.ensureActive()
        control.report(MediaImportProgress(MediaImportStage.COPYING, copied, totalBytes))

        while (true) {
            control.ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) {
                control.ensureActive()
                val singleByte = input.read()
                if (singleByte < 0) break
                if (copied == maximumBytes) throw MediaImportLimitExceededException(maximumBytes)
                output.write(singleByte)
                copied += 1
                control.report(MediaImportProgress(MediaImportStage.COPYING, copied, totalBytes))
                continue
            }
            if (read.toLong() > maximumBytes - copied) {
                throw MediaImportLimitExceededException(maximumBytes)
            }
            output.write(buffer, 0, read)
            copied += read.toLong()
            control.report(MediaImportProgress(MediaImportStage.COPYING, copied, totalBytes))
        }

        control.ensureActive()
        if (copied == 0L) throw EmptyMediaInputException()
        output.flush()
        return copied
    }

    companion object {
        const val DEFAULT_BUFFER_SIZE_BYTES = 64 * 1024
        const val MAX_BUFFER_SIZE_BYTES = 1024 * 1024
    }
}

class MediaImportLimitExceededException(val maximumBytes: Long) :
    IOException("Media input exceeds the configured $maximumBytes-byte limit")

class EmptyMediaInputException : IOException("Media input is empty")
