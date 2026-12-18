package com.cinebeat.android.media

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * Stores imported media under app-private internal storage. Temporary and final
 * files are siblings so an atomic rename cannot cross filesystems. User-controlled
 * names and provider URIs are never used as filesystem path segments.
 */
class AppPrivateMediaStore(context: Context) {
    private val mediaDirectory = File(context.filesDir, MEDIA_DIRECTORY_NAME)

    /** Internal factory seam for deterministic destination-write failure tests. */
    internal var outputStreamFactory: (File) -> FileOutputStream = ::FileOutputStream

    init {
        // mkdirs() may return false when another caller creates the directory
        // after our exists() check. Verify the resulting state instead of
        // treating that benign initialization race as a failure.
        if (!mediaDirectory.exists()) {
            mediaDirectory.mkdirs()
        }
        check(mediaDirectory.isDirectory) { "App-private media directory is unavailable" }
    }

    fun copy(
        input: InputStream,
        maximumBytes: Long,
        mediaAssetId: String = UUID.randomUUID().toString(),
        copier: BoundedMediaCopier = BoundedMediaCopier(),
    ): StoredMediaFile {
        require(maximumBytes > 0L) { "maximumBytes must be positive" }
        val id = UUID.fromString(mediaAssetId).toString()
        val temporary = File(mediaDirectory, ".$id.part")
        val destination = File(mediaDirectory, "$id.media")
        var moved = false

        try {
            val byteCount = outputStreamFactory(temporary).use { output ->
                val count = copier.copy(input, output, maximumBytes)
                output.fd.sync()
                count
            }
            Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE)
            moved = true
            return StoredMediaFile(id, destination.name, byteCount)
        } finally {
            if (!moved) {
                temporary.delete()
                destination.delete()
            }
        }
    }

    fun resolve(fileName: String): File {
        require(FILE_NAME_PATTERN.matches(fileName)) { "Invalid media asset filename" }
        val file = File(mediaDirectory, fileName)
        check(file.canonicalFile.parentFile == mediaDirectory.canonicalFile) {
            "Media asset path escaped its private directory"
        }
        return file
    }

    fun delete(fileName: String): Boolean = resolve(fileName).delete()

    /**
     * Removes the sibling temporary file for a registered final filename.
     * The final filename is validated first so this operation cannot escape the
     * app-private media directory.
     */
    fun deleteTemporaryFor(fileName: String): Boolean {
        resolve(fileName)
        val assetId = fileName.removeSuffix(".media")
        val temporary = File(mediaDirectory, ".$assetId.part")
        check(temporary.canonicalFile.parentFile == mediaDirectory.canonicalFile) {
            "Temporary media path escaped its private directory"
        }
        return !temporary.exists() || temporary.delete()
    }

    companion object {
        const val MEDIA_DIRECTORY_NAME = "media-assets"
        private val FILE_NAME_PATTERN = Regex("[0-9a-fA-F-]{36}\\.media")
    }
}

data class StoredMediaFile(
    val mediaAssetId: String,
    val fileName: String,
    val sizeBytes: Long,
)
