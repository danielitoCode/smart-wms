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
 * Uses exponential backoff when [OutboxSyncWorker.syncOnce] reports failures
 * or throws (typical offline / network), and resets to the base interval after
 * a clean pass (successes only, or empty queue).
 *
 * Infrastructure-only; apps start/stop from FloorNavHost lifecycle.
 */
class OutboxSyncScheduler(
    private val worker: OutboxSyncWorker,
    private val baseIntervalMs: Long = DEFAULT_INTERVAL_MS,
    private val maxIntervalMs: Long = DEFAULT_MAX_INTERVAL_MS,
) {
    private val mutex = Mutex()
    private var job: Job? = null

    /** Start looping if not already running. Idempotent. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            mutex.withLock {
                if (job?.isActive == true) return@withLock
                job = scope.launch {
                    var delayMs = baseIntervalMs
                    while (isActive) {
                        val outcome = runCatching { worker.syncOnce() }
                        delayMs = computeNextIntervalMs(
                            baseMs = baseIntervalMs,
                            maxMs = maxIntervalMs,
                            currentMs = delayMs,
                            result = outcome.getOrNull(),
                            threw = outcome.isFailure,
                        )
                        delay(delayMs)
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
        const val DEFAULT_MAX_INTERVAL_MS = 300_000L // 5 min

        /**
         * Pure backoff policy (unit-testable).
         *
         * - Exception or any failed rows → double (capped).
         * - Empty queue or all succeeded → reset to base.
         * - Mix of success + fail still backs off (partial drain under stress).
         */
        fun computeNextIntervalMs(
            baseMs: Long,
            maxMs: Long,
            currentMs: Long,
            result: OutboxSyncWorker.SyncResult?,
            threw: Boolean,
        ): Long {
            if (threw) {
                return (currentMs * 2).coerceAtMost(maxMs).coerceAtLeast(baseMs)
            }
            if (result == null) return baseMs
            if (result.failed > 0) {
                return (currentMs * 2).coerceAtMost(maxMs).coerceAtLeast(baseMs)
            }
            // processed == 0 (idle) or all succeeded / skipped only → healthy cadence
            return baseMs
        }
    }
}
