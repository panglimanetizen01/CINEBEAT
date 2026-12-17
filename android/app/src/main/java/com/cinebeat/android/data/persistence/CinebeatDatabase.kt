package com.cinebeat.android.data.persistence

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProjectEntity::class, MediaAssetEntity::class, ProjectAssetLinkEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class CinebeatDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun mediaAssetDao(): MediaAssetDao

    companion object {
        private const val DATABASE_NAME = "cinebeat-projects.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS media_assets (
                        mediaAssetId TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        displayName TEXT,
                        declaredMimeType TEXT,
                        detectedMimeType TEXT,
                        sizeBytes INTEGER NOT NULL,
                        durationMs INTEGER,
                        sampleRateHz INTEGER,
                        channelCount INTEGER,
                        state TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        PRIMARY KEY(mediaAssetId)
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_media_assets_fileName ON media_assets(fileName)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_media_assets_state ON media_assets(state)")
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS project_asset_links (
                        projectId TEXT NOT NULL,
                        projectAssetId TEXT NOT NULL,
                        mediaAssetId TEXT,
                        PRIMARY KEY(projectId, projectAssetId),
                        FOREIGN KEY(projectId) REFERENCES projects(projectId)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(mediaAssetId) REFERENCES media_assets(mediaAssetId)
                            ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_project_asset_links_mediaAssetId ON project_asset_links(mediaAssetId)")
            }
        }

        @Volatile
        private var instance: CinebeatDatabase? = null

        fun getInstance(context: Context): CinebeatDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CinebeatDatabase::class.java,
                    DATABASE_NAME,
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
