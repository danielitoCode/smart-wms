package com.tecnotactil.smartwms.outbox

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Registers a unique periodic WorkManager job that drains the outbox
 * only when the device has network connectivity.
 *
 * Minimum interval enforced by WorkManager is 15 minutes.
 * Foreground floor shell still uses the faster [OutboxSyncScheduler] loop.
 */
object OutboxWorkScheduler {

    const val REPEAT_INTERVAL_MINUTES = 15L

    fun ensurePeriodic(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<OutboxBackgroundWorker>(
            REPEAT_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        )
            .setConstraints(constraints)
            .addTag(OutboxBackgroundWorker.UNIQUE_WORK_NAME)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            OutboxBackgroundWorker.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    /** One-shot drain when connectivity returns (optional manual trigger). */
    fun enqueueOnce(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = androidx.work.OneTimeWorkRequestBuilder<OutboxBackgroundWorker>()
            .setConstraints(constraints)
            .addTag("${OutboxBackgroundWorker.UNIQUE_WORK_NAME}_once")
            .build()

        WorkManager.getInstance(context.applicationContext).enqueue(request)
    }
}
