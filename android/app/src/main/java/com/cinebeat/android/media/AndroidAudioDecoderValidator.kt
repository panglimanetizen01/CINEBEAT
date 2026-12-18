package com.cinebeat.android.media

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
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

    fun validate(file: File, control: MediaImportControl): DecodedAudioMetadata {
        control.ensureActive()
        return validate(file)
    }
}

interface CancellableAudioMediaValidator : AudioMediaValidator {
    override fun validate(file: File, control: MediaImportControl): DecodedAudioMetadata
}

/**
 * Decodes the selected audio track through its end-of-stream marker.
 *
 * The deadline bounds work on malformed or adversarial media. The default five-minute
 * budget is independent of declared duration because container metadata is untrusted.
 * A timeout is a validation failure, never success.
 */
class AndroidAudioDecoderValidator(
    private val validationTimeoutMs: Long = DEFAULT_VALIDATION_TIMEOUT_MS,
) : CancellableAudioMediaValidator {

    init {
        require(validationTimeoutMs > 0L) { "validationTimeoutMs must be positive" }
    }

    override fun validate(file: File): DecodedAudioMetadata =
        validate(file, MediaImportControl.NONE)

    override fun validate(file: File, control: MediaImportControl): DecodedAudioMetadata {
        control.ensureActive()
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
                control.ensureActive()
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

            extractor.selectTrack(audioTrackIndex)
            decoder = MediaCodec.createDecoderByType(mimeType)
            decoder.configure(format, null, null, 0)
            decoder.start()

            val startedAt = SystemClock.elapsedRealtime()
            val bufferInfo = MediaCodec.BufferInfo()
            var inputEnded = false
            var outputEnded = false
            var decodedOutput = false

            while (!outputEnded) {
                control.ensureActive()
                if (SystemClock.elapsedRealtime() - startedAt >= validationTimeoutMs) {
                    throw AudioMediaValidationException(
                        "Audio decoding exceeded the " + validationTimeoutMs + "ms validation deadline",
                    )
                }

                if (!inputEnded) {
                    val inputIndex = decoder.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = decoder.getInputBuffer(inputIndex)
                            ?: throw AudioMediaValidationException("Decoder returned no input buffer")
                        inputBuffer.clear()
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(
                                inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            inputEnded = true
                        } else {
                            val presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                            decoder.queueInputBuffer(inputIndex, 0, sampleSize, presentationTimeUs, 0)
                            extractor.advance()
                        }
                    }
                }

                when (val outputIndex = decoder.dequeueOutputBuffer(bufferInfo, DEQUEUE_TIMEOUT_US)) {
                    MediaCodec.INFO_TRY_AGAIN_LATER,
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED,
                    MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit

                    else -> if (outputIndex >= 0) {
                        try {
                            val isCodecConfig =
                                bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                            if (bufferInfo.size > 0 && !isCodecConfig) decodedOutput = true
                            if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                outputEnded = true
                            }
                        } finally {
                            decoder.releaseOutputBuffer(outputIndex, false)
                        }
                    }
                }
            }

            control.ensureActive()
            if (!inputEnded || !decodedOutput) {
                throw AudioMediaValidationException(
                    "Audio decoder reached an invalid end-of-stream state",
                )
            }

            val durationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION).takeIf { it >= 0L }?.div(1_000L)
            } else null
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).takeIf { it > 0 }
            } else null
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).takeIf { it > 0 }
            } else null
            return DecodedAudioMetadata(mimeType, durationMs, sampleRate, channelCount)
        } catch (error: java.util.concurrent.CancellationException) {
            throw error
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
        private const val DEFAULT_VALIDATION_TIMEOUT_MS = 5 * 60 * 1_000L
        private const val DEQUEUE_TIMEOUT_US = 10_000L
    }
}

class AudioMediaValidationException(message: String, cause: Throwable? = null) :
    IOException(message, cause)
