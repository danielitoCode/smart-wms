package com.tecnotactil.smartwms.infrastructure.db

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Periodic drain of the outbox while the floor shell is active.
 * Infrastructure-only; apps start/stop from FloorNavHost lifecycle.
 */
class OutboxSyncScheduler(
    private val worker: OutboxSyncWorker,
    private val intervalMs: Long = DEFAULT_INTERVAL_MS,
) {
    private val mutex = Mutex()
    private var job: Job? = null

    /** Start looping if not already running. Idempotent. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            mutex.withLock {
                if (job?.isActive == true) return@withLock
                job = scope.launch {
                    // First pass soon after entering floor, then on interval.
                    while (isActive) {
                        runCatching { worker.syncOnce() }
                        delay(intervalMs)
                    }
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    companion object {
        const val DEFAULT_INTERVAL_MS = 30_000L
    }
}
