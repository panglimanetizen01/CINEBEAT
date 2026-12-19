package com.cinebeat.android.media

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle

/**
 * Test-only control endpoint kept separate from DocumentsProvider.
 *
 * Android requires DocumentsProvider itself to declare MANAGE_DOCUMENTS. The
 * signature-protected control endpoint lets instrumentation request URI grants
 * from the provider-owning app process without weakening the SAF provider.
 */
class TestAudioDocumentsGrantProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (method != METHOD_GRANT_READ && method != METHOD_REVOKE_READ) {
            return super.call(method, arg, extras)
        }
        val arguments = requireNotNull(extras)
        val uri = Uri.parse(requireNotNull(arguments.getString(EXTRA_URI)))
        require(uri.authority == TestAudioDocumentsProvider.AUTHORITY) {
            "Unexpected test DocumentsProvider authority"
        }
        val ownerContext = requireNotNull(context)
        return when (method) {
            METHOD_GRANT_READ -> {
                val targetPackage = requireNotNull(arguments.getString(EXTRA_TARGET_PACKAGE))
                require(targetPackage == TestAudioDocumentsProvider.TEST_CLIENT_PACKAGE) {
                    "URI grants are limited to the instrumentation client"
                }
                ownerContext.grantUriPermission(targetPackage, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                Bundle().apply { putBoolean(EXTRA_RESULT, true) }
            }
            METHOD_REVOKE_READ -> {
                ownerContext.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                Bundle().apply { putBoolean(EXTRA_RESULT, true) }
            }
            else -> super.call(method, arg, extras)
        }
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? =
        throw UnsupportedOperationException("Query is not supported")

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("Insert is not supported")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Delete is not supported")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Update is not supported")

    companion object {
        const val AUTHORITY = "com.cinebeat.android.test.audio.documents.grants"
        const val METHOD_GRANT_READ = "cinebeat.test.GRANT_READ"
        const val METHOD_REVOKE_READ = "cinebeat.test.REVOKE_READ"
        const val EXTRA_TARGET_PACKAGE = "target_package"
        const val EXTRA_URI = "uri"
        const val EXTRA_RESULT = "result"
    }
}
