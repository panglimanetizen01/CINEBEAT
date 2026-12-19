package com.cinebeat.android.media

import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import java.io.IOException

/** Test-only real DocumentsProvider used to exercise the ContentResolver/SAF boundary. */
class TestAudioDocumentsProvider : DocumentsProvider() {
    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (method != METHOD_GRANT_READ && method != METHOD_REVOKE_READ) {
            return super.call(method, arg, extras)
        }
        val uri = Uri.parse(requireNotNull(extras?.getString(EXTRA_URI)))
        val ownerContext = requireNotNull(context)
        require(uri.authority == AUTHORITY) { "Unexpected test provider authority" }
        return when (method) {
            METHOD_GRANT_READ -> {
                val targetPackage = requireNotNull(extras.getString(EXTRA_TARGET_PACKAGE))
                require(targetPackage == TEST_CLIENT_PACKAGE) { "URI grants are limited to the instrumentation client" }
                ownerContext.grantUriPermission(
                    targetPackage,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                Bundle().apply { putBoolean(EXTRA_RESULT, true) }
            }
            METHOD_REVOKE_READ -> {
                ownerContext.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                Bundle().apply { putBoolean(EXTRA_RESULT, true) }
            }
            else -> super.call(method, arg, extras)
        }
    }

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
        val columns = projection?.let { requested -> Array(requested.size) { index -> requested[index] } } ?: DOCUMENT_COLUMNS
        return MatrixCursor(columns).apply { addRow(documentRow(documentId, columns)) }
    }

    override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor {
        require(parentDocumentId == ROOT_DOCUMENT_ID) { "Unknown test root: $parentDocumentId" }
        val columns = projection?.let { requested -> Array(requested.size) { index -> requested[index] } } ?: DOCUMENT_COLUMNS
        return MatrixCursor(columns)
    }

    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        require(mode == "r") { "Test provider only supports read access" }
        val document = testDocument(documentId)
        val payload = ByteArray(document.sizeBytes) { index -> (index % document.patternModulus).toByte() }
        val pipe = ParcelFileDescriptor.createPipe()
        Thread({
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                    output.write(payload)
                }
            } catch (_: IOException) {
                // The importer may close the read side early after enforcing its streaming limit.
                try { pipe[1].close() } catch (_: IOException) { }
            }
        }, "cinebeat-test-documents-provider-writer").apply {
            isDaemon = true
            start()
        }
        return pipe[0]
    }

    private fun documentRow(documentId: String, columns: Array<String>): Array<Any?> {
        val document = testDocument(documentId)
        return Array<Any?>(columns.size) { index ->
            when (columns[index]) {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID -> documentId
                DocumentsContract.Document.COLUMN_DISPLAY_NAME -> document.displayName
                DocumentsContract.Document.COLUMN_MIME_TYPE -> "audio/wav"
                DocumentsContract.Document.COLUMN_SIZE -> if (document.reportSize) document.sizeBytes.toLong() else null
                DocumentsContract.Document.COLUMN_FLAGS -> 0
                DocumentsContract.Document.COLUMN_LAST_MODIFIED -> 0L
                else -> null
            }
        }
    }

    private fun testDocument(documentId: String): TestDocument = when (documentId) {
        "fixture-16384" -> TestDocument("provider-fixture.wav", 16_384, reportSize = true, patternModulus = 251)
        "unknown-size-8192" -> TestDocument("unknown-size.wav", 8_192, reportSize = false, patternModulus = 239)
        "over-limit-16384" -> TestDocument("over-limit.wav", 16_384, reportSize = false, patternModulus = 223)
        else -> throw IllegalArgumentException("Unknown test document ID: $documentId")
    }

    private data class TestDocument(
        val displayName: String,
        val sizeBytes: Int,
        val reportSize: Boolean,
        val patternModulus: Int,
    )

    companion object {
        const val AUTHORITY = "com.cinebeat.android.test.audio.documents"
        const val METHOD_GRANT_READ = "cinebeat.test.GRANT_READ"
        const val METHOD_REVOKE_READ = "cinebeat.test.REVOKE_READ"
        const val EXTRA_TARGET_PACKAGE = "target_package"
        const val EXTRA_URI = "uri"
        const val EXTRA_RESULT = "result"
        const val TEST_CLIENT_PACKAGE = "com.cinebeat.android.test"
        const val ROOT_ID = "test-root"
        const val ROOT_DOCUMENT_ID = "root"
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
    }
}
