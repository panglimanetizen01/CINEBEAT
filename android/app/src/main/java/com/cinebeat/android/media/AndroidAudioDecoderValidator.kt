package com.cinebeat.android.media

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.io.FileInputStream
import java.io.IOException

data class DecodedAudioMetadata(
    val mimeType: String,
    val durationMs: Long?,
    val sampleRateHz: Int?,
    val channelCount: Int?,
)

/** Validates that the file contains an audio track and the platform decoder emits audio output. */
fun interface AudioMediaValidator {
    fun validate(file: File): DecodedAudioMetadata
}

/**
 * Bounded decoder probe. It parses the container, configures the platform decoder,
 * and requires at least one non-empty decoded output buffer within a fixed probe
 * budget. It does not decode the complete file or certify every later frame.
 */
class AndroidAudioDecoderValidator : AudioMediaValidator {
    override fun validate(file: File): DecodedAudioMetadata {
        if (!file.isFile || file.length() <= 0L) {
            throw AudioMediaValidationException("Media file is missing or empty")
        }

        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        try {
            FileInputStream(file).use { input ->
                extractor.setDataSource(input.fd)
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (index in 0 until extractor.trackCount) {
                val candidate = extractor.getTrackFormat(index)
                val mime = candidate.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    audioTrackIndex = index
                    audioFormat = candidate
                    break
                }
            }
            val format = audioFormat
                ?: throw AudioMediaValidationException("No supported audio track was found")
            val mimeType = format.getString(MediaFormat.KEY_MIME)
                ?: throw AudioMediaValidationException("Audio track omitted its MIME type")

            decoder = MediaCodec.createDecoderByType(mimeType)
            decoder.configure(format, null, null, 0)
            decoder.start()
            extractor.selectTrack(audioTrackIndex)

            val bufferInfo = MediaCodec.BufferInfo()
            var inputEnded = false
            var decodedOutput = false
            var iterations = 0
            while (iterations < MAX_PROBE_ITERATIONS && !decodedOutput) {
                if (!inputEnded) {
                    val inputIndex = decoder.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = decoder.getInputBuffer(inputIndex)
                            ?: throw AudioMediaValidationException("Decoder returned no input buffer")
                        inputBuffer.clear()
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(
                                inputIndex,
                                0,
                                0,
                                0L,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            inputEnded = true
                        } else {
                            val presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                            decoder.queueInputBuffer(inputIndex, 0, sampleSize, presentationTimeUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outputIndex = decoder.dequeueOutputBuffer(bufferInfo, DEQUEUE_TIMEOUT_US)
                if (outputIndex >= 0) {
                    decodedOutput = bufferInfo.size > 0
                    decoder.releaseOutputBuffer(outputIndex, false)
                }
                iterations += 1
            }

            if (!decodedOutput) {
                throw AudioMediaValidationException(
                    "Audio decoder did not emit output within the bounded validation probe",
                )
            }

            val durationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION).takeIf { it >= 0L }?.div(1_000L)
            } else {
                null
            }
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).takeIf { it > 0 }
            } else {
                null
            }
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).takeIf { it > 0 }
            } else {
                null
            }
            return DecodedAudioMetadata(mimeType, durationMs, sampleRate, channelCount)
        } catch (error: AudioMediaValidationException) {
            throw error
        } catch (error: Exception) {
            throw AudioMediaValidationException("Audio media could not be parsed and decoded", error)
        } finally {
            decoder?.let {
                runCatching { it.stop() }
                runCatching { it.release() }
            }
            runCatching { extractor.release() }
        }
    }

    companion object {
        private const val MAX_PROBE_ITERATIONS = 512
        private const val DEQUEUE_TIMEOUT_US = 10_000L
    }
}

class AudioMediaValidationException(message: String, cause: Throwable? = null) :
    IOException(message, cause)
