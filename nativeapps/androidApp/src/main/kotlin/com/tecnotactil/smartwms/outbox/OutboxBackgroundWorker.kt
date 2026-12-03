package com.tecnotactil.smartwms.outbox

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tecnotactil.smartwms.infrastructure.db.OutboxSyncWorker
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Android background drain of the durable outbox.
 * Resolves [OutboxSyncWorker] from the process Koin graph (started in MainActivity).
 *
 * Complements the in-process [com.tecnotactil.smartwms.infrastructure.db.OutboxSyncScheduler]
 * so pending mutations still sync when the UI process is not in the foreground.
 */
class OutboxBackgroundWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val syncWorker: OutboxSyncWorker by inject()

    override suspend fun doWork(): Result {
        return try {
            val result = syncWorker.syncOnce()
            // Keep retrying later if anything failed (transient network / 5xx).
            if (result.failed > 0) Result.retry() else Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "smartwms_outbox_sync"
    }
}
