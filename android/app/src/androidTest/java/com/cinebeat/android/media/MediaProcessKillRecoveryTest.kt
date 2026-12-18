package com.cinebeat.android.media

import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cinebeat.android.data.persistence.CinebeatDatabase
import java.io.File
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaProcessKillRecoveryTest {
    @Test
    fun recoveryRemovesImportInterruptedByActualWorkerProcessKill() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val assetId = UUID.randomUUID().toString()
        val marker = File(
            context.filesDir,
            "${AbruptImportWorkerService.MARKER_PREFIX}$assetId",
        )
        val temporaryFile = File(
            context.filesDir,
            "${AppPrivateMediaStore.MEDIA_DIRECTORY_NAME}/.$assetId.part",
        )
        val database = CinebeatDatabase.getInstance(context)
        val intent = Intent(context, AbruptImportWorkerService::class.java)
            .putExtra(AbruptImportWorkerService.EXTRA_ASSET_ID, assetId)

        try {
            context.startService(intent)

            val markerDeadline = SystemClock.elapsedRealtime() + PROCESS_TIMEOUT_MS
            while (!marker.exists() && SystemClock.elapsedRealtime() < markerDeadline) {
                delay(POLL_INTERVAL_MS)
            }
            assertTrue("Worker did not persist its crash marker: ${marker.takeIf { it.exists() }?.readText()}", marker.exists())

            val pid = marker.readText().trim().toIntOrNull()
            assertNotNull("Worker marker must contain its OS PID", pid)
            assertTrue("Worker PID must be positive", pid!! > 0)
            assertTrue("Partial import file must exist before process termination", temporaryFile.exists())
            assertNotNull("IMPORTING row must be durable before process termination", database.mediaAssetDao().findAsset(assetId))

            val processName = "${context.packageName}:media_recovery_worker"
            val killDeadline = SystemClock.elapsedRealtime() + PROCESS_TIMEOUT_MS
            var processStillAlive = true
            while (processStillAlive && SystemClock.elapsedRealtime() < killDeadline) {
                processStillAlive = shell("pidof -s $processName").isNotBlank()
                if (processStillAlive) delay(POLL_INTERVAL_MS)
            }
            assertFalse("Worker process $pid was not terminated by the OS", processStillAlive)

            // This runs in the surviving instrumentation process, after the worker
            // process has died. It exercises the same recovery routine used at startup.
            val report = MediaAssetRecovery(database, AppPrivateMediaStore(context))
                .recover(abandonedImportBeforeEpochMs = Long.MAX_VALUE)

            assertEquals(1, report.removedAssets)
            assertEquals(0, report.retainedForRetry)
            assertFalse("Abandoned partial file must be removed", temporaryFile.exists())
            assertEquals(null, database.mediaAssetDao().findAsset(assetId))
        } finally {
            context.stopService(intent)
            marker.delete()
            temporaryFile.delete()
            database.mediaAssetDao().deleteIfUnreferenced(assetId)
        }
    }

    private fun shell(command: String): String {
        val descriptor = InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor)
            .bufferedReader()
            .use { it.readText() }
            .trim()
    }

    private companion object {
        const val PROCESS_TIMEOUT_MS = 15_000L
        const val POLL_INTERVAL_MS = 50L
    }
}
