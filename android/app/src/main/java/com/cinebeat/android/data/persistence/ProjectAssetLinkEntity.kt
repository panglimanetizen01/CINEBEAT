package com.cinebeat.android.data.persistence

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "project_asset_links",
    primaryKeys = ["projectId", "projectAssetId"],
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["projectId"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MediaAssetEntity::class,
            parentColumns = ["mediaAssetId"],
            childColumns = ["mediaAssetId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["mediaAssetId"])],
)
data class ProjectAssetLinkEntity(
    val projectId: String,
    val projectAssetId: String,
    val mediaAssetId: String?,
)
