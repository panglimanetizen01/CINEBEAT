package com.cinebeat.android.media

import androidx.room.withTransaction
import com.cinebeat.android.data.persistence.CinebeatDatabase

/** Retries cleanup for interrupted imports and assets whose last project reference was removed. */
class MediaAssetRecovery(
    private val database: CinebeatDatabase,
    private val mediaStore: AppPrivateMediaStore,
) {
    suspend fun recover(
        abandonedImportBeforeEpochMs: Long = Long.MAX_VALUE,
    ): MediaAssetRecoveryReport {
        val dao = database.mediaAssetDao()
        var removed = 0
        var retainedForRetry = 0
        for (asset in dao.listAssetsNeedingRecovery()) {
            // Startup recovery runs asynchronously. Skip rows created after the
            // process-start boundary so a new import cannot lose its active .part file.
            if (
                asset.state == com.cinebeat.android.data.persistence.MediaAssetEntity.STATE_IMPORTING &&
                asset.createdAtEpochMs >= abandonedImportBeforeEpochMs
            ) {
                retainedForRetry += 1
                continue
            }
            if (dao.isAssetReferenced(asset.mediaAssetId)) {
                dao.markCleanupPending(asset.mediaAssetId)
                retainedForRetry += 1
                continue
            }
            val finalFileRemoved = try {
                val file = mediaStore.resolve(asset.fileName)
                !file.exists() || mediaStore.delete(asset.fileName)
            } catch (_: Exception) {
                false
            }
            val temporaryFileRemoved = if (
                asset.state == com.cinebeat.android.data.persistence.MediaAssetEntity.STATE_IMPORTING
            ) {
                try {
                    mediaStore.deleteTemporaryFor(asset.fileName)
                } catch (_: Exception) {
                    false
                }
            } else {
                true
            }
            val fileRemoved = finalFileRemoved && temporaryFileRemoved
            if (fileRemoved) {
                val rowDeleted = database.withTransaction { dao.deleteIfUnreferenced(asset.mediaAssetId) > 0 }
                if (rowDeleted) removed += 1 else retainedForRetry += 1
            } else {
                dao.markCleanupPending(asset.mediaAssetId)
                retainedForRetry += 1
            }
        }
        return MediaAssetRecoveryReport(removed, retainedForRetry)
    }
}

data class MediaAssetRecoveryReport(val removedAssets: Int, val retainedForRetry: Int)
