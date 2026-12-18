package com.cinebeat.android.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaFormat
import android.media.MediaCodecInfo
import android.os.SystemClock
import android.media.MediaMuxer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.zip.ZipInputStream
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
    fun rejectsDeterministicMalformedMediaCorpus() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val validFixture = createAacFixture(context)
        val original = validFixture.readBytes()
        val invalidBoxSizes = listOf(0, 7, -1).map { size ->
            "invalid-box-size-$size" to original.copyOf().apply {
                this[0] = (size ushr 24).toByte()
                this[1] = (size ushr 16).toByte()
                this[2] = (size ushr 8).toByte()
                this[3] = size.toByte()
            }
        }
        val invalidBoxType = original.copyOf().apply {
            this[4] = 'z'.code.toByte()
            this[5] = 'z'.code.toByte()
            this[6] = 'z'.code.toByte()
            this[7] = 'z'.code.toByte()
        }
        val corpus = listOf(
            "empty-file" to byteArrayOf(),
            "one-byte-file" to byteArrayOf(0x43),
            "truncated-box-header" to original.copyOfRange(0, 7),
            "header-only-container" to original.copyOfRange(0, 8),
            "random-short-payload" to ByteArray(64) { (it * 37 + 11).toByte() },
            "random-large-payload" to ByteArray(4_096) { 0xFF.toByte() },
            "invalid-box-type" to invalidBoxType,
        ) + invalidBoxSizes

        val file = File.createTempFile("cinebeat-malformed-corpus-", ".bin", context.cacheDir)
        try {
            corpus.forEach { (_, payload) ->
                file.writeBytes(payload)
                assertThrows(AudioMediaValidationException::class.java) {
                    AndroidAudioDecoderValidator(validationTimeoutMs = 5_000L).validate(file)
                }
            }
        } finally {
            file.delete()
            validFixture.delete()
        }
    }

    @Test
    fun decodesAllDeclaredAudioMimeFixturesThroughEndOfStream() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val instrumentationContext = InstrumentationRegistry.getInstrumentation().context
        val mimeTypesByFixture = mapOf(
            "sample.aac" to listOf("audio/aac"),
            "sample.flac" to listOf("audio/flac"),
            "sample.m4a" to listOf("audio/mp4"),
            "sample.mp3" to listOf("audio/mpeg"),
            "sample.ogg" to listOf("audio/ogg"),
            "sample.wav" to listOf("audio/wav", "audio/x-wav"),
        )
        var decodedCount = 0

        ZipInputStream(instrumentationContext.assets.open("supported-audio-fixtures.zip")).use { archive ->
            var entry = archive.nextEntry
            while (entry != null) {
                val declaredMimeTypes = requireNotNull(mimeTypesByFixture[entry.name]) {
                    "Unexpected media fixture: ${entry.name}"
                }
                val extension = entry.name.substringAfterLast('.', "bin")
                val file = File.createTempFile("cinebeat-supported-", ".$extension", context.cacheDir)
                try {
                    file.outputStream().use { archive.copyTo(it) }
                    assertTrue("Fixture must not be empty: ${entry.name}", file.length() > 0L)
                    declaredMimeTypes.forEach { mimeType ->
                        val policy = MediaImportPolicy.validate(
                            contentUri = "content://test.provider/${entry.name}",
                            displayName = entry.name,
                            mimeType = mimeType,
                            sizeBytes = file.length(),
                            maximumSizeBytes = 1_048_576L,
                        )
                        assertTrue(
                            "Declared MIME $mimeType should be accepted for ${entry.name}",
                            policy is MediaImportPolicy.ValidationResult.Accepted,
                        )
                    }

                    val metadata = AndroidAudioDecoderValidator(validationTimeoutMs = 10_000L).validate(file)
                    assertTrue("Decoder MIME must be audio: ${metadata.mimeType}", metadata.mimeType.startsWith("audio/"))
                    assertEquals(22_050, metadata.sampleRateHz)
                    assertEquals(1, metadata.channelCount)
                    decodedCount += 1
                } finally {
                    file.delete()
                }
                archive.closeEntry()
                entry = archive.nextEntry
            }
        }

        assertEquals(mimeTypesByFixture.size, decodedCount)
    }

    @Test
    fun rejectsTruncatedAndZeroedFixturesAcrossSupportedFormats() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val instrumentationContext = InstrumentationRegistry.getInstrumentation().context
        val file = File.createTempFile("cinebeat-corrupt-format-", ".bin", context.cacheDir)
        var fixtureCount = 0
        try {
            ZipInputStream(instrumentationContext.assets.open("supported-audio-fixtures.zip")).use { archive ->
                var entry = archive.nextEntry
                while (entry != null) {
                    val original = archive.readBytes()
                    val corruptions = listOf(
                        original.copyOfRange(0, minOf(7, original.size)),
                        ByteArray(original.size),
                    )
                    corruptions.forEach { payload ->
                        file.writeBytes(payload)
                        assertThrows(AudioMediaValidationException::class.java) {
                            AndroidAudioDecoderValidator(validationTimeoutMs = 3_000L).validate(file)
                        }
                    }
                    fixtureCount += 1
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }
            assertEquals(6, fixtureCount)
        } finally {
            file.delete()
        }
    }

    @Test
    fun exercisesBoundedDeterministicMutationsAcrossSupportedFormats() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val instrumentationContext = InstrumentationRegistry.getInstrumentation().context
        val file = File.createTempFile("cinebeat-mutated-corpus-", ".bin", context.cacheDir)
        var fixtureCount = 0
        val random = java.util.Random(0xC1BEE7L)
        try {
            ZipInputStream(instrumentationContext.assets.open("supported-audio-fixtures.zip")).use { archive ->
                var entry = archive.nextEntry
                while (entry != null) {
                    val fixtureName = requireNotNull(entry).name
                    val original = archive.readBytes()
                    assertTrue("Fixture exceeds the 1 MiB mutation budget: ${fixtureName}", original.size in 1..1_048_576)
                    val prefixLength = minOf(32, original.size)
                    val signatureMutation = original.copyOf().apply {
                        for (index in 0 until minOf(8, size)) {
                            this[index] = (this[index].toInt() xor (1 shl (index % 7))).toByte()
                        }
                    }
                    val deterministic = listOf(
                        "half-truncated" to original.copyOf(maxOf(1, original.size / 2)),
                        "zeroed-prefix" to original.copyOf().apply {
                            java.util.Arrays.fill(this, 0, prefixLength, 0.toByte())
                        },
                        "mutated-container-header" to signatureMutation,
                    )
                    val seededMutations = (0 until 8).map { mutationIndex ->
                        val payload = original.copyOf()
                        val flipCount = 1 + random.nextInt(minOf(8, payload.size))
                        repeat(flipCount) {
                            val offset = random.nextInt(payload.size)
                            val bit = 1 shl random.nextInt(8)
                            payload[offset] = (payload[offset].toInt() xor bit).toByte()
                        }
                        "seeded-bitflip-$mutationIndex" to payload
                    }
                    val corpus = deterministic + seededMutations

                    corpus.forEach { (mutation, payload) ->
                        file.writeBytes(payload)
                        assertTrue("Mutated payload exceeds the 1 MiB budget: ${fixtureName}/$mutation", file.length() <= 1_048_576L)
                        val startedAt = SystemClock.elapsedRealtime()
                        try {
                            val decoded = AndroidAudioDecoderValidator(validationTimeoutMs = 2_000L).validate(file)
                            assertTrue("Unexpected non-audio decoder result for ${fixtureName}/$mutation", decoded.mimeType.startsWith("audio/"))
                        } catch (_: AudioMediaValidationException) {
                            // Rejection is expected for malformed variants; valid decodes are also acceptable
                            // because a bounded byte mutation does not guarantee semantic corruption.
                        }
                        val elapsedMs = SystemClock.elapsedRealtime() - startedAt
                        assertTrue("Decoder exceeded the 5-second per-case budget for ${fixtureName}/$mutation: ${elapsedMs}ms", elapsedMs <= 5_000L)
                    }

                    fixtureCount += 1
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }
            assertEquals(6, fixtureCount)
        } finally {
            assertTrue("Mutation corpus temporary file could not be removed", !file.exists() || file.delete())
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
