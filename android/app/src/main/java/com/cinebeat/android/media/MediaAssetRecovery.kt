package com.cinebeat.android.media

import androidx.room.withTransaction
import com.cinebeat.android.data.persistence.CinebeatDatabase

/** Retries cleanup for interrupted imports and assets whose last project reference was removed. */
class MediaAssetRecovery(
    private val database: CinebeatDatabase,
    private val mediaStore: AppPrivateMediaStore,
) {
    suspend fun recover(): MediaAssetRecoveryReport {
        val dao = database.mediaAssetDao()
        var removed = 0
        var retainedForRetry = 0
        for (asset in dao.listAssetsNeedingRecovery()) {
            if (dao.isAssetReferenced(asset.mediaAssetId)) {
                dao.markCleanupPending(asset.mediaAssetId)
                retainedForRetry += 1
                continue
            }
            val fileRemoved = try {
                val file = mediaStore.resolve(asset.fileName)
                !file.exists() || mediaStore.delete(asset.fileName)
            } catch (_: Exception) {
                false
            }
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
