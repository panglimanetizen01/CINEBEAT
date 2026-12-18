package com.cinebeat.android.data.persistence

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface MediaAssetDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAsset(asset: MediaAssetEntity)

    @Query("SELECT * FROM media_assets WHERE mediaAssetId = :mediaAssetId LIMIT 1")
    suspend fun findAsset(mediaAssetId: String): MediaAssetEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM project_asset_links WHERE mediaAssetId = :mediaAssetId)")
    suspend fun isAssetReferenced(mediaAssetId: String): Boolean

    @Query("SELECT * FROM media_assets ORDER BY createdAtEpochMs ASC, mediaAssetId ASC")
    suspend fun listAssets(): List<MediaAssetEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProjectAssetLinks(links: List<ProjectAssetLinkEntity>)

    @Query("SELECT * FROM project_asset_links WHERE projectId = :projectId ORDER BY projectAssetId ASC")
    suspend fun listProjectAssetLinks(projectId: String): List<ProjectAssetLinkEntity>

    @Query("SELECT * FROM project_asset_links WHERE projectId = :projectId AND projectAssetId = :projectAssetId LIMIT 1")
    suspend fun findProjectAssetLink(projectId: String, projectAssetId: String): ProjectAssetLinkEntity?

    @Query("DELETE FROM project_asset_links WHERE projectId = :projectId")
    suspend fun deleteProjectAssetLinks(projectId: String)

    @Query(
        """
        UPDATE project_asset_links
        SET mediaAssetId = :mediaAssetId
        WHERE projectId = :projectId
          AND projectAssetId = :projectAssetId
          AND EXISTS (
              SELECT 1 FROM media_assets
              WHERE mediaAssetId = :mediaAssetId AND state = 'READY'
          )
        """,
    )
    suspend fun attachAssetToProjectReference(projectId: String, projectAssetId: String, mediaAssetId: String): Int

    @Query(
        """
        UPDATE media_assets
        SET displayName = :displayName,
            declaredMimeType = :declaredMimeType,
            detectedMimeType = :detectedMimeType,
            sizeBytes = :sizeBytes,
            durationMs = :durationMs,
            sampleRateHz = :sampleRateHz,
            channelCount = :channelCount,
            state = 'READY'
        WHERE mediaAssetId = :mediaAssetId AND state = 'IMPORTING'
        """,
    )
    suspend fun markAssetReady(
        mediaAssetId: String,
        displayName: String,
        declaredMimeType: String,
        detectedMimeType: String,
        sizeBytes: Long,
        durationMs: Long?,
        sampleRateHz: Int?,
        channelCount: Int?,
    ): Int

    @Query("UPDATE media_assets SET state = 'CLEANUP_PENDING' WHERE mediaAssetId = :mediaAssetId")
    suspend fun markCleanupPending(mediaAssetId: String): Int

    @Query(
        """
        UPDATE media_assets SET state = 'CLEANUP_PENDING'
        WHERE mediaAssetId IN (:mediaAssetIds)
          AND NOT EXISTS (
              SELECT 1 FROM project_asset_links
              WHERE project_asset_links.mediaAssetId = media_assets.mediaAssetId
          )
        """,
    )
    suspend fun markUnreferencedForCleanup(mediaAssetIds: List<String>): Int

    @Query(
        """
        DELETE FROM media_assets
        WHERE mediaAssetId = :mediaAssetId
          AND NOT EXISTS (
              SELECT 1 FROM project_asset_links
              WHERE project_asset_links.mediaAssetId = media_assets.mediaAssetId
          )
        """,
    )
    suspend fun deleteIfUnreferenced(mediaAssetId: String): Int

    @Query(
        """
        SELECT * FROM media_assets
        WHERE state != 'READY'
           OR NOT EXISTS (
               SELECT 1 FROM project_asset_links
               WHERE project_asset_links.mediaAssetId = media_assets.mediaAssetId
           )
        ORDER BY createdAtEpochMs ASC, mediaAssetId ASC
        """,
    )
    suspend fun listAssetsNeedingRecovery(): List<MediaAssetEntity>
}
