package com.cinebeat.android.data.persistence

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE projectId = :projectId LIMIT 1")
    suspend fun findById(projectId: String): ProjectEntity?

    @Query("SELECT * FROM projects ORDER BY updatedAtEpochMs DESC, projectId ASC")
    suspend fun listAll(): List<ProjectEntity>

    @Upsert
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE projectId = :projectId")
    suspend fun deleteById(projectId: String): Int
}
