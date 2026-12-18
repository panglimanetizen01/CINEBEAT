package com.cinebeat.android.media

import java.net.URI
import java.util.Locale

/**
 * Validates untrusted metadata returned by a document provider before CINEBEAT
 * registers or opens an imported audio asset.
 *
 * This policy does not inspect file bytes or prove that a provider's MIME type
 * matches the encoded media. A decoder-level validation step is still required.
 */
object MediaImportPolicy {
    private const val MAX_DISPLAY_NAME_LENGTH = 255

    private val supportedMimeTypes = setOf(
        "audio/aac",
        "audio/flac",
        "audio/mp4",
        "audio/mpeg",
        "audio/ogg",
        "audio/wav",
        "audio/x-wav",
    )

    sealed interface ValidationResult {
        data class Accepted(
            val contentUri: String,
            val displayName: String,
            val mimeType: String,
            val sizeBytes: Long?,
        ) : ValidationResult

        data class Rejected(val reason: RejectionReason) : ValidationResult
    }

    enum class RejectionReason {
        INVALID_MAXIMUM_SIZE,
        INVALID_CONTENT_URI,
        INVALID_DISPLAY_NAME,
        UNSUPPORTED_MIME_TYPE,
        UNKNOWN_OR_EMPTY_SIZE,
        FILE_TOO_LARGE,
    }

    /**
     * [maximumSizeBytes] is supplied by the caller so product policy can be
     * configured explicitly rather than hidden in this metadata validator.
     */
    fun validate(
        contentUri: String,
        displayName: String,
        mimeType: String?,
        sizeBytes: Long?,
        maximumSizeBytes: Long,
    ): ValidationResult {
        if (maximumSizeBytes <= 0L) {
            return ValidationResult.Rejected(RejectionReason.INVALID_MAXIMUM_SIZE)
        }

        if (!isSupportedContentUri(contentUri)) {
            return ValidationResult.Rejected(RejectionReason.INVALID_CONTENT_URI)
        }

        val normalizedName = displayName.trim()
        if (
            normalizedName.isEmpty() ||
            normalizedName.length > MAX_DISPLAY_NAME_LENGTH ||
            normalizedName == "." ||
            normalizedName == ".." ||
            normalizedName.any { (it.code in 0..31 || it.code in 127..159) || it == '/' || it.code == 92 }
        ) {
            return ValidationResult.Rejected(RejectionReason.INVALID_DISPLAY_NAME)
        }

        val normalizedMimeType = mimeType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase(Locale.ROOT)
        if (normalizedMimeType == null || normalizedMimeType !in supportedMimeTypes) {
            return ValidationResult.Rejected(RejectionReason.UNSUPPORTED_MIME_TYPE)
        }

        val size = sizeBytes
        if (size != null && size <= 0L) {
            return ValidationResult.Rejected(RejectionReason.UNKNOWN_OR_EMPTY_SIZE)
        }
        if (size != null && size > maximumSizeBytes) {
            return ValidationResult.Rejected(RejectionReason.FILE_TOO_LARGE)
        }

        return ValidationResult.Accepted(
            contentUri = contentUri,
            displayName = normalizedName,
            mimeType = normalizedMimeType,
            sizeBytes = size,
        )
    }

    internal fun isSupportedContentUri(value: String): Boolean = try {
        val uri = URI(value)
        uri.scheme?.equals("content", ignoreCase = true) == true &&
            !uri.rawAuthority.isNullOrBlank() &&
            uri.rawUserInfo == null
    } catch (_: java.net.URISyntaxException) {
        false
    }
}
