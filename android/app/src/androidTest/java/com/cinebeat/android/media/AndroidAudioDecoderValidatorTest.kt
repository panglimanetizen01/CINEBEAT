package com.cinebeat.android.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaFormat
import android.media.MediaCodecInfo
import android.os.SystemClock
import android.media.MediaMuxer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidAudioDecoderValidatorTest {
    @Test
    fun rejectsNonMediaBytesWithoutAudioTrack() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("cinebeat-invalid-media-", ".bin", context.cacheDir)
        try {
            file.writeBytes(byteArrayOf(0x43, 0x49, 0x4E, 0x45, 0x42, 0x45, 0x41, 0x54))
            assertThrows(AudioMediaValidationException::class.java) {
                AndroidAudioDecoderValidator().validate(file)
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun decodesValidAudioTrackThroughEndOfStream() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = createAacFixture(context)
        try {
            val metadata = AndroidAudioDecoderValidator().validate(file)
            assertEquals("audio/mp4a-latm", metadata.mimeType)
            assertNotNull(metadata.sampleRateHz)
            assertNotNull(metadata.channelCount)
            assertNotNull(metadata.durationMs)
        } finally {
            file.delete()
        }
    }

    @Test
    fun rejectsTruncatedAudioContainer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = createAacFixture(context)
        try {
            val originalLength = file.length()
            assertTrue(originalLength > 1L)
            // A half-length MP4 can remain decodable when its metadata and
            // complete sample tables are stored near the beginning of the file.
            // Retain only one byte so the fixture is unambiguously truncated.
            java.io.RandomAccessFile(file, "rw").use { it.setLength(1L) }
            assertThrows(AudioMediaValidationException::class.java) {
                AndroidAudioDecoderValidator().validate(file)
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun rejectsMp4WithOversizedFirstBoxLength() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = createAacFixture(context)
        try {
            java.io.RandomAccessFile(file, "rw").use {
                it.seek(0L)
                it.writeInt(Int.MAX_VALUE)
            }
            assertThrows(AudioMediaValidationException::class.java) {
                AndroidAudioDecoderValidator().validate(file)
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun rejectsMp4WithUndersizedFirstBoxLength() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = createAacFixture(context)
        try {
            java.io.RandomAccessFile(file, "rw").use {
                it.seek(0L)
                it.writeInt(1)
            }
            assertThrows(AudioMediaValidationException::class.java) {
                AndroidAudioDecoderValidator().validate(file)
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun failsClosedWhenDecodeDeadlineIsExceeded() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = createAacFixture(context)
        try {
            assertThrows(AudioMediaValidationException::class.java) {
                AndroidAudioDecoderValidator(validationTimeoutMs = 1L).validate(file)
            }
        } finally {
            file.delete()
        }
    }

    private fun createAacFixture(context: Context): File {
        val output = File.createTempFile("cinebeat-audio-fixture-", ".m4a", context.cacheDir)
        val format = MediaFormat.createAudioFormat(AAC_MIME, SAMPLE_RATE_HZ, CHANNEL_COUNT)
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        format.setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, PCM_FRAME_BYTES)

        val encoder = MediaCodec.createEncoderByType(AAC_MIME)
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        var trackIndex = -1
        var inputEnded = false
        var outputEnded = false
        var frameIndex = 0
        val bufferInfo = MediaCodec.BufferInfo()
        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            val deadline = SystemClock.elapsedRealtime() + FIXTURE_ENCODER_TIMEOUT_MS
            while (!outputEnded) {
                check(SystemClock.elapsedRealtime() < deadline) { "AAC fixture encoder timed out" }
                if (!inputEnded) {
                    val inputIndex = encoder.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val input = requireNotNull(encoder.getInputBuffer(inputIndex))
                        input.clear()
                        if (frameIndex >= FRAME_COUNT) {
                            val presentationTimeUs =
                                frameIndex.toLong() * SAMPLES_PER_FRAME * 1_000_000L / SAMPLE_RATE_HZ
                            encoder.queueInputBuffer(
                                inputIndex, 0, 0, presentationTimeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            inputEnded = true
                        } else {
                            repeat(SAMPLES_PER_FRAME) { input.putShort(0) }
                            val presentationTimeUs =
                                frameIndex.toLong() * SAMPLES_PER_FRAME * 1_000_000L / SAMPLE_RATE_HZ
                            encoder.queueInputBuffer(
                                inputIndex, 0, PCM_FRAME_BYTES, presentationTimeUs, 0,
                            )
                            frameIndex += 1
                        }
                    }
                }

                when (val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)) {
                    MediaCodec.INFO_TRY_AGAIN_LATER, MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        check(trackIndex < 0) { "Encoder output format changed more than once" }
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    else -> if (outputIndex >= 0) {
                        try {
                            val encoded = requireNotNull(encoder.getOutputBuffer(outputIndex))
                            if (bufferInfo.size > 0 &&
                                bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0
                            ) {
                                check(muxerStarted && trackIndex >= 0) { "Muxer was not started" }
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                            }
                            if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                outputEnded = true
                            }
                        } finally {
                            encoder.releaseOutputBuffer(outputIndex, false)
                        }
                    }
                }
            }
            check(muxerStarted) { "AAC encoder produced no output format" }
            return output
        } catch (error: Exception) {
            output.delete()
            throw error
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private companion object {
        const val AAC_MIME = "audio/mp4a-latm"
        const val SAMPLE_RATE_HZ = 44_100
        const val CHANNEL_COUNT = 1
        const val BIT_RATE = 96_000
        const val SAMPLES_PER_FRAME = 1_024
        const val FRAME_COUNT = 32
        const val PCM_FRAME_BYTES = SAMPLES_PER_FRAME * CHANNEL_COUNT * 2
        const val CODEC_TIMEOUT_US = 10_000L
        const val FIXTURE_ENCODER_TIMEOUT_MS = 30_000L
    }
}
