package com.cinebeat.android.media

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import java.io.File

/** Test-only real DocumentsProvider used to exercise the ContentResolver/SAF boundary. */
class TestAudioDocumentsProvider : DocumentsProvider() {
    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val columns = projection?.let { requested -> Array(requested.size) { index -> requested[index] } } ?: ROOT_COLUMNS
        return MatrixCursor(columns).apply {
            addRow(Array<Any?>(columns.size) { index ->
                when (columns[index]) {
                    DocumentsContract.Root.COLUMN_ROOT_ID -> ROOT_ID
                    DocumentsContract.Root.COLUMN_FLAGS -> DocumentsContract.Root.FLAG_LOCAL_ONLY
                    DocumentsContract.Root.COLUMN_ICON -> 0
                    DocumentsContract.Root.COLUMN_SUMMARY -> "Local test fixture"
                    DocumentsContract.Root.COLUMN_TITLE -> "CINEBEAT Test Audio Provider"
                    DocumentsContract.Root.COLUMN_DOCUMENT_ID -> ROOT_DOCUMENT_ID
                    DocumentsContract.Root.COLUMN_MIME_TYPES -> "audio/*"
                    DocumentsContract.Root.COLUMN_AVAILABLE_BYTES -> null
                    else -> null
                }
            })
        }
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        require(documentId == AUDIO_DOCUMENT_ID) { "Unknown test document: $documentId" }
        val columns = projection?.let { requested -> Array(requested.size) { index -> requested[index] } } ?: DOCUMENT_COLUMNS
        return MatrixCursor(columns).apply { addRow(documentRow(columns)) }
    }

    override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor {
        require(parentDocumentId == ROOT_DOCUMENT_ID) { "Unknown test root: $parentDocumentId" }
        val columns = projection?.let { requested -> Array(requested.size) { index -> requested[index] } } ?: DOCUMENT_COLUMNS
        return MatrixCursor(columns).apply { addRow(documentRow(columns)) }
    }

    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        require(documentId == AUDIO_DOCUMENT_ID) { "Unknown test document: $documentId" }
        return ParcelFileDescriptor.open(requireNotNull(documentFile), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun documentRow(columns: Array<String>): Array<Any?> {
        val file = requireNotNull(documentFile)
        return Array<Any?>(columns.size) { index ->
            when (columns[index]) {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID -> AUDIO_DOCUMENT_ID
                DocumentsContract.Document.COLUMN_DISPLAY_NAME -> displayName
                DocumentsContract.Document.COLUMN_MIME_TYPE -> mimeType
                DocumentsContract.Document.COLUMN_SIZE -> declaredSize
                DocumentsContract.Document.COLUMN_FLAGS -> 0
                DocumentsContract.Document.COLUMN_LAST_MODIFIED -> file.lastModified()
                else -> null
            }
        }
    }

    companion object {
        const val AUTHORITY = "com.cinebeat.android.test.audio.documents"
        const val ROOT_ID = "test-root"
        const val ROOT_DOCUMENT_ID = "root"
        const val AUDIO_DOCUMENT_ID = "track-1"
        private val ROOT_COLUMNS = arrayOf(
            DocumentsContract.Root.COLUMN_ROOT_ID,
            DocumentsContract.Root.COLUMN_FLAGS,
            DocumentsContract.Root.COLUMN_ICON,
            DocumentsContract.Root.COLUMN_TITLE,
            DocumentsContract.Root.COLUMN_SUMMARY,
            DocumentsContract.Root.COLUMN_DOCUMENT_ID,
            DocumentsContract.Root.COLUMN_MIME_TYPES,
            DocumentsContract.Root.COLUMN_AVAILABLE_BYTES,
        )
        private val DOCUMENT_COLUMNS = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_FLAGS,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        @Volatile var documentFile: File? = null
        @Volatile var displayName: String = "fixture.wav"
        @Volatile var mimeType: String = "audio/wav"
        @Volatile var declaredSize: Long? = null
    }
}
