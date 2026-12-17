package com.cinebeat.android.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaImportPolicyTest {
    private val validUri = "content://com.example.provider/document/track-1"
    private val maximumSize = 10_000L

    @Test
    fun acceptsSupportedAudioMetadataAtMaximumBoundary() {
        val result = MediaImportPolicy.validate(
            contentUri = validUri,
            displayName = "  song.mp3  ",
            mimeType = " Audio/MPEG; charset=binary ",
            sizeBytes = maximumSize,
            maximumSizeBytes = maximumSize,
        )

        assertEquals(
            MediaImportPolicy.ValidationResult.Accepted(
                contentUri = validUri,
                displayName = "song.mp3",
                mimeType = "audio/mpeg",
                sizeBytes = maximumSize,
            ),
            result,
        )
    }

    @Test
    fun rejectsFileLargerThanConfiguredMaximum() {
        assertRejected(
            MediaImportPolicy.RejectionReason.FILE_TOO_LARGE,
            sizeBytes = maximumSize + 1,
        )
    }

    @Test
    fun acceptsUnknownProviderSizeBecauseCopyEnforcesTheActualLimit() {
        val result = MediaImportPolicy.validate(
            contentUri = validUri,
            displayName = "song.mp3",
            mimeType = "audio/mpeg",
            sizeBytes = null,
            maximumSizeBytes = maximumSize,
        )
        assertEquals(
            MediaImportPolicy.ValidationResult.Accepted(
                contentUri = validUri,
                displayName = "song.mp3",
                mimeType = "audio/mpeg",
                sizeBytes = null,
            ),
            result,
        )
    }

    @Test
    fun rejectsNonPositiveDeclaredSize() {
        assertRejected(MediaImportPolicy.RejectionReason.UNKNOWN_OR_EMPTY_SIZE, sizeBytes = 0)
        assertRejected(MediaImportPolicy.RejectionReason.UNKNOWN_OR_EMPTY_SIZE, sizeBytes = -1)
    }

    @Test
    fun rejectsNonContentUrisAndUrisWithoutAuthority() {
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_CONTENT_URI,
            contentUri = "file:///sdcard/song.mp3",
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_CONTENT_URI,
            contentUri = "content:///document/track-1",
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_CONTENT_URI,
            contentUri = "https://example.com/song.mp3",
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_CONTENT_URI,
            contentUri = "relative/path/song.mp3",
        )
    }

    @Test
    fun rejectsUriWithEmbeddedUserInformation() {
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_CONTENT_URI,
            contentUri = "content://user:password@provider/document/1",
        )
    }

    @Test
    fun rejectsUnsupportedAndMissingMimeTypes() {
        assertRejected(
            MediaImportPolicy.RejectionReason.UNSUPPORTED_MIME_TYPE,
            mimeType = "video/mp4",
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.UNSUPPORTED_MIME_TYPE,
            mimeType = null,
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.UNSUPPORTED_MIME_TYPE,
            mimeType = "application/octet-stream",
        )
    }

    @Test
    fun rejectsInvalidDisplayNames() {
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_DISPLAY_NAME,
            displayName = " ",
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_DISPLAY_NAME,
            displayName = "../song.mp3",
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_DISPLAY_NAME,
            displayName = "nested\\\\song.mp3",
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_DISPLAY_NAME,
            displayName = "bad\u0000name.mp3",
        )
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_DISPLAY_NAME,
            displayName = "a".repeat(256),
        )
    }

    @Test
    fun rejectsInvalidConfiguredMaximum() {
        assertRejected(
            MediaImportPolicy.RejectionReason.INVALID_MAXIMUM_SIZE,
            maximumSizeBytes = 0,
        )
    }

    private fun assertRejected(
        reason: MediaImportPolicy.RejectionReason,
        contentUri: String = validUri,
        displayName: String = "song.mp3",
        mimeType: String? = "audio/mpeg",
        sizeBytes: Long? = 1L,
        maximumSizeBytes: Long = maximumSize,
    ) {
        val result = MediaImportPolicy.validate(
            contentUri = contentUri,
            displayName = displayName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            maximumSizeBytes = maximumSizeBytes,
        )

        assertTrue(
            "Expected rejection $reason but received $result",
            result is MediaImportPolicy.ValidationResult.Rejected,
        )
        assertEquals(
            reason,
            (result as MediaImportPolicy.ValidationResult.Rejected).reason,
        )
    }
}
