package com.cinebeat.android.media

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.FileNotFoundException
import java.io.IOException

/**
 * SAF content-URI boundary for copying a selected document into private storage.
 * This slice does not register or expose the copied file as a playable project asset:
 * decoder validation and the durable Room registry are required for that.
 */
fun interface SelectedMediaDocumentImporter {
    fun import(uri: Uri, maximumBytes: Long, mediaAssetId: String): ImportedMediaFile

    fun import(
        uri: Uri,
        maximumBytes: Long,
        mediaAssetId: String,
        control: MediaImportControl,
    ): ImportedMediaFile {
        control.ensureActive()
        return import(uri, maximumBytes, mediaAssetId)
    }
}

/** Importer implementation that cooperatively observes progress/cancellation while copying. */
interface CancellableSelectedMediaDocumentImporter : SelectedMediaDocumentImporter {
    override fun import(
        uri: Uri,
        maximumBytes: Long,
        mediaAssetId: String,
        control: MediaImportControl,
    ): ImportedMediaFile
}

class AndroidMediaAssetImporter(
    private val contentResolver: ContentResolver,
    private val mediaStore: AppPrivateMediaStore,
) : CancellableSelectedMediaDocumentImporter {
    override fun import(
        uri: Uri,
        maximumBytes: Long,
        mediaAssetId: String,
    ): ImportedMediaFile = import(uri, maximumBytes, mediaAssetId, MediaImportControl.NONE)

    override fun import(
        uri: Uri,
        maximumBytes: Long,
        mediaAssetId: String,
        control: MediaImportControl,
    ): ImportedMediaFile {
        control.ensureActive()
        if (maximumBytes <= 0L) {
            throw InvalidMediaMetadataException(MediaImportPolicy.RejectionReason.INVALID_MAXIMUM_SIZE)
        }
        if (!MediaImportPolicy.isSupportedContentUri(uri.toString())) {
            throw InvalidMediaMetadataException(MediaImportPolicy.RejectionReason.INVALID_CONTENT_URI)
        }
        val metadata = readMetadata(uri)
        control.ensureActive()
        val validation = MediaImportPolicy.validate(
            contentUri = uri.toString(),
            displayName = metadata.displayName,
            mimeType = contentResolver.getType(uri),
            sizeBytes = metadata.sizeBytes,
            maximumSizeBytes = maximumBytes,
        )
        if (validation is MediaImportPolicy.ValidationResult.Rejected) {
            throw InvalidMediaMetadataException(validation.reason)
        }
        validation as MediaImportPolicy.ValidationResult.Accepted

        val input = contentResolver.openInputStream(uri)
            ?: throw FileNotFoundException("Document provider returned no input stream")
        val stored = input.use {
            mediaStore.copy(
                input = it,
                maximumBytes = maximumBytes,
                mediaAssetId = mediaAssetId,
                control = control,
                totalBytes = validation.sizeBytes,
            )
        }
        control.ensureActive()
        return ImportedMediaFile(
            mediaAssetId = stored.mediaAssetId,
            fileName = stored.fileName,
            displayName = validation.displayName,
            declaredMimeType = validation.mimeType,
            providerSizeBytes = validation.sizeBytes,
            copiedSizeBytes = stored.sizeBytes,
        )
    }

    private fun readMetadata(uri: Uri): DocumentMetadata {
        val projection = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val cursor = contentResolver.query(uri, projection, null, null, null)
            ?: throw IOException("Document provider returned no metadata cursor")
        cursor.use {
            if (!it.moveToFirst()) throw IOException("Document provider returned no metadata row")
            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)
            if (nameIndex < 0) throw IOException("Document provider omitted the display name column")
            val name = it.getString(nameIndex)
                ?: throw IOException("Document provider returned no display name")
            val size = if (sizeIndex < 0 || it.isNull(sizeIndex)) null else it.getLong(sizeIndex)
            return DocumentMetadata(name, size)
        }
    }

    private data class DocumentMetadata(val displayName: String, val sizeBytes: Long?)
}

data class ImportedMediaFile(
    val mediaAssetId: String,
    val fileName: String,
    val displayName: String,
    val declaredMimeType: String,
    val providerSizeBytes: Long?,
    val copiedSizeBytes: Long,
)

class InvalidMediaMetadataException(val reason: MediaImportPolicy.RejectionReason) :
    IllegalArgumentException("Media metadata rejected: $reason")
