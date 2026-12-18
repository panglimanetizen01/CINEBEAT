package com.cinebeat.android.media

import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicBoolean

enum class MediaImportStage {
    PREPARING,
    COPYING,
    VALIDATING,
    COMMITTING,
    COMPLETED,
}

data class MediaImportProgress(
    val stage: MediaImportStage,
    val bytesCopied: Long = 0L,
    val totalBytes: Long? = null,
) {
    init {
        require(bytesCopied >= 0L) { "bytesCopied must not be negative" }
        require(totalBytes == null || totalBytes >= 0L) { "totalBytes must not be negative" }
    }

    val percent: Int?
        get() = totalBytes
            ?.takeIf { it > 0L }
            ?.let { (bytesCopied.toDouble() * 100.0 / it.toDouble()).toInt().coerceIn(0, 100) }
}

/** Thread-safe user cancellation signal. It does not cancel the owning UI coroutine. */
class MediaImportCancellation {
    private val cancelled = AtomicBoolean(false)

    val isCancelled: Boolean
        get() = cancelled.get()

    fun cancel() {
        cancelled.set(true)
    }
}

/**
 * Cooperative cancellation and progress boundary for media import.
 *
 * Cancellation is checked between blocking stream/decoder operations. A provider
 * whose read() call itself blocks cannot be interrupted by this token until read()
 * returns. Progress observers must be fast and must not perform blocking work.
 */
class MediaImportControl(
    private val isCancelled: () -> Boolean = { false },
    private val onProgress: (MediaImportProgress) -> Unit = {},
) {
    fun ensureActive() {
        if (Thread.currentThread().isInterrupted || isCancelled()) {
            throw CancellationException("Media import was cancelled")
        }
    }

    fun report(progress: MediaImportProgress) {
        // Observers are presentation-only and must never change import correctness.
        try {
            onProgress(progress)
        } catch (_: Exception) {
            // UI/reporting failures do not invalidate the imported media.
        }
    }

    companion object {
        val NONE = MediaImportControl()
    }
}
