package com.cinebeat.android.data.persistence

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "projects",
    indices = [Index(value = ["updatedAtEpochMs"])],
)
data class ProjectEntity(
    @PrimaryKey
    val projectId: String,
    val name: String,
    val schemaVersion: Int,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    @ColumnInfo(typeAffinity = ColumnInfo.TEXT)
    val documentJson: String,
)
