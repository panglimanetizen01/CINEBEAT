package com.cinebeat.android.media

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import android.os.SystemClock
import android.util.Log
import com.cinebeat.android.data.persistence.CinebeatDatabase
import com.cinebeat.android.data.persistence.MediaAssetEntity
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * Debug-only worker used by instrumentation to prove recovery after an actual
 * operating-system process termination. It deliberately dies after persisting
 * an IMPORTING row and a partial .part file.
 */
class AbruptImportWorkerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val assetId = intent?.getStringExtra(EXTRA_ASSET_ID)
            ?: return START_NOT_STICKY

        Thread {
            try {
                val id = java.util.UUID.fromString(assetId).toString()
                val fileName = "$id.media"
                val store = AppPrivateMediaStore(applicationContext)

                runBlocking(Dispatchers.IO) {
                    CinebeatDatabase.getInstance(applicationContext)
                        .mediaAssetDao()
                        .insertAsset(
                            MediaAssetEntity(
                                mediaAssetId = id,
                                fileName = fileName,
                                displayName = null,
                                declaredMimeType = "audio/mpeg",
                                detectedMimeType = null,
                                sizeBytes = 0L,
                                durationMs = null,
                                sampleRateHz = null,
                                channelCount = null,
                                state = MediaAssetEntity.STATE_IMPORTING,
                                createdAtEpochMs = System.currentTimeMillis(),
                            ),
                        )
                }

                val temporaryFile = File(
                    applicationContext.filesDir,
                    "${AppPrivateMediaStore.MEDIA_DIRECTORY_NAME}/.$id.part",
                )
                check(temporaryFile.parentFile?.isDirectory == true)
                temporaryFile.writeBytes(byteArrayOf(0x43, 0x49, 0x4E, 0x45))

                File(applicationContext.filesDir, "$MARKER_PREFIX$id")
                    .writeText(Process.myPid().toString())

                // Give the instrumentation controller time to observe the marker.
                SystemClock.sleep(300L)

                // killProcess sends an OS process-termination signal. No service
                // cleanup callback or graceful application shutdown is executed.
                Process.killProcess(Process.myPid())
            } catch (error: Throwable) {
                Log.e(TAG, "Abrupt import worker failed before termination", error)
                runCatching {
                    File(applicationContext.filesDir, "$MARKER_PREFIX$assetId")
                        .writeText("ERROR: ${error.javaClass.simpleName}: ${error.message}")
                }
                stopSelf(startId)
            }
        }.start()

        return START_NOT_STICKY
    }

    companion object {
        const val EXTRA_ASSET_ID = "com.cinebeat.android.media.extra.ASSET_ID"
        const val MARKER_PREFIX = "media-process-kill-ready-"
        private const val TAG = "CINEBEAT_TEST_KILL"
    }
}
