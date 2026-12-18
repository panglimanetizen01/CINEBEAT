package com.cinebeat.android

import android.app.Application
import android.util.Log
import com.cinebeat.android.data.persistence.CinebeatDatabase
import com.cinebeat.android.media.AppPrivateMediaStore
import com.cinebeat.android.media.MediaAssetRecovery
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CinebeatApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Rows left in IMPORTING before this process started are abandoned. Imports
        // created after this boundary must not be cleaned by asynchronous startup recovery.
        val startupEpochMs = System.currentTimeMillis()
        applicationScope.launch {
            runCatching {
                val database = CinebeatDatabase.getInstance(applicationContext)
                val mediaStore = AppPrivateMediaStore(applicationContext)
                MediaAssetRecovery(database, mediaStore).recover(abandonedImportBeforeEpochMs = startupEpochMs)
            }.onFailure { error ->
                Log.e(
                    TAG,
                    "Media asset recovery failed; pending cleanup will be retried on next startup",
                    error,
                )
            }
        }
    }

    private companion object {
        const val TAG = "CINEBEAT"
    }
}
