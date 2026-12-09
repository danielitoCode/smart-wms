package com.tecnotactil.smartwms.infrastructure.db

import com.tecnotactil.smartwms.infrastructure.api.ApiError
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/**
 * Drains the durable outbox against the backend.
 * Infrastructure-only — does not live inside features.
 *
 * Mapping is by [OutboxOperation] keys stored at enqueue time.
 * Payload JSON is the same request body the feature would have posted live.
 */
class OutboxSyncWorker(
    private val outbox: OutboxRepository,
    private val http: OutboxHttpTransport,
    private val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    data class SyncResult(
        val processed: Int = 0,
        val succeeded: Int = 0,
        val failed: Int = 0,
        val skipped: Int = 0,
    )

    /**
     * Process up to [limit] ready rows once.
     * Safe to call from UI (manual Sync) or [OutboxSyncScheduler].
     */
    suspend fun syncOnce(limit: Int = 25): SyncResult = mutex.withLock {
        val ready = outbox.listReady(limit)
        if (ready.isEmpty()) return SyncResult()

        var succeeded = 0
        var failed = 0
        var skipped = 0

        for (entry in ready) {
            if (entry.attempts >= maxAttempts) {
                skipped++
                continue
            }

            val path = resolvePath(entry.operation)
            if (path == null) {
                outbox.markFailed(entry.id, "Unknown outbox operation: ${entry.operation}")
                failed++
                continue
            }

            outbox.markInFlight(entry.id)
            try {
                val body = json.parseToJsonElement(entry.payloadJson)
                http.postJson(path, body)
                outbox.markDone(entry.id)
                succeeded++
            } catch (e: ApiError) {
                val msg = e.message ?: "HTTP ${e.status}"
                outbox.markFailed(entry.id, msg)
                failed++
            } catch (e: Throwable) {
                outbox.markFailed(entry.id, e.message ?: "Sync error")
                failed++
            }
        }

        SyncResult(
            processed = ready.size,
            succeeded = succeeded,
            failed = failed,
            skipped = skipped,
        )
    }

    companion object {
        const val DEFAULT_MAX_ATTEMPTS = 12

        fun resolvePath(operation: String): String? = when (operation) {
            OutboxOperation.CONFIRM_PICK -> "/api/picking/confirm"
            OutboxOperation.SHORT_PICK -> "/api/picking/short"
            OutboxOperation.COMPLETE_BATCH -> "/api/picking/complete-batch"
            OutboxOperation.RECEIVE -> "/api/receiving/receive"
            OutboxOperation.CONFIRM_PUTAWAY -> "/api/putaway/confirm"
            OutboxOperation.UPDATE_PREFERRED -> "/api/putaway/update-preferred"
            OutboxOperation.VERIFY_PACK -> "/api/packing/verify"
            OutboxOperation.COMPLETE_PACK -> "/api/packing/complete"
            OutboxOperation.FULFILL_SHIPMENT -> "/api/shipping/fulfill"
            OutboxOperation.SUBMIT_CYCLE_COUNT -> "/api/inventory/cycle-count/submit"
            OutboxOperation.CREATE_DIRECT_ADJUSTMENT -> "/api/admin/adjustments/direct"
            OutboxOperation.MOVE_BIN -> "/api/transfers/move"
            else -> null
        }
    }
}
