package com.cinebeat.android.data.persistence

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProjectEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class CinebeatDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        private const val DATABASE_NAME = "cinebeat-projects.db"

        @Volatile
        private var instance: CinebeatDatabase? = null

        fun getInstance(context: Context): CinebeatDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CinebeatDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
    }
}
