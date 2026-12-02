package com.tecnotactil.smartwms.infrastructure.db

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Infrastructure port for durable offline mutation queue.
 * Features enqueue work; a future sync worker drains it against ApiClient.
 */
interface OutboxRepository {
    suspend fun enqueue(
        feature: String,
        operation: String,
        payloadJson: String,
        warehouseId: Int?,
    ): Long

    suspend fun listReady(limit: Int = 50): List<OutboxEntry>
    suspend fun markInFlight(id: Long)
    suspend fun markDone(id: Long)
    suspend fun markFailed(id: Long, error: String)
    fun observePendingCount(): Flow<Int>
}

data class OutboxEntry(
    val id: Long,
    val feature: String,
    val operation: String,
    val payloadJson: String,
    val warehouseId: Int?,
    val status: String,
    val attempts: Int,
    val lastError: String?,
    val createdAtMs: Long,
)

class RoomOutboxRepository(
    private val dao: OutboxDao,
) : OutboxRepository {

    override suspend fun enqueue(
        feature: String,
        operation: String,
        payloadJson: String,
        warehouseId: Int?,
    ): Long {
        val now = currentTimeMs()
        return dao.insert(
            OutboxEntity(
                feature = feature,
                operation = operation,
                payloadJson = payloadJson,
                warehouseId = warehouseId,
                status = OutboxStatus.PENDING,
                attempts = 0,
                lastError = null,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
    }

    override suspend fun listReady(limit: Int): List<OutboxEntry> =
        dao.listReady(limit).map { it.toEntry() }

    override suspend fun markInFlight(id: Long) {
        val row = dao.getById(id) ?: return
        dao.update(
            row.copy(
                status = OutboxStatus.IN_FLIGHT,
                attempts = row.attempts + 1,
                updatedAtMs = currentTimeMs(),
            ),
        )
    }

    override suspend fun markDone(id: Long) {
        val row = dao.getById(id) ?: return
        dao.update(
            row.copy(
                status = OutboxStatus.DONE,
                lastError = null,
                updatedAtMs = currentTimeMs(),
            ),
        )
    }

    override suspend fun markFailed(id: Long, error: String) {
        val row = dao.getById(id) ?: return
        dao.update(
            row.copy(
                status = OutboxStatus.FAILED,
                lastError = error.take(500),
                updatedAtMs = currentTimeMs(),
            ),
        )
    }

    override fun observePendingCount(): Flow<Int> = dao.observePendingCount()

    private fun OutboxEntity.toEntry() = OutboxEntry(
        id = id,
        feature = feature,
        operation = operation,
        payloadJson = payloadJson,
        warehouseId = warehouseId,
        status = status,
        attempts = attempts,
        lastError = lastError,
        createdAtMs = createdAtMs,
    )
}

/** Epoch millis — avoids platform clock APIs in common. */
internal expect fun currentTimeMs(): Long

/** No-op outbox for unit tests without a real database file. */
class InMemoryOutboxRepository : OutboxRepository {
    private val rows = mutableListOf<OutboxEntity>()
    private var seq = 1L

    override suspend fun enqueue(
        feature: String,
        operation: String,
        payloadJson: String,
        warehouseId: Int?,
    ): Long {
        val id = seq++
        val now = currentTimeMs()
        rows += OutboxEntity(
            id = id,
            feature = feature,
            operation = operation,
            payloadJson = payloadJson,
            warehouseId = warehouseId,
            status = OutboxStatus.PENDING,
            attempts = 0,
            lastError = null,
            createdAtMs = now,
            updatedAtMs = now,
        )
        return id
    }

    override suspend fun listReady(limit: Int): List<OutboxEntry> =
        rows.filter { it.status == OutboxStatus.PENDING || it.status == OutboxStatus.FAILED }
            .sortedBy { it.createdAtMs }
            .take(limit)
            .map {
                OutboxEntry(
                    id = it.id,
                    feature = it.feature,
                    operation = it.operation,
                    payloadJson = it.payloadJson,
                    warehouseId = it.warehouseId,
                    status = it.status,
                    attempts = it.attempts,
                    lastError = it.lastError,
                    createdAtMs = it.createdAtMs,
                )
            }

    override suspend fun markInFlight(id: Long) {
        val i = rows.indexOfFirst { it.id == id }
        if (i < 0) return
        val row = rows[i]
        rows[i] = row.copy(
            status = OutboxStatus.IN_FLIGHT,
            attempts = row.attempts + 1,
            updatedAtMs = currentTimeMs(),
        )
    }

    override suspend fun markDone(id: Long) {
        val i = rows.indexOfFirst { it.id == id }
        if (i < 0) return
        rows[i] = rows[i].copy(status = OutboxStatus.DONE, lastError = null, updatedAtMs = currentTimeMs())
    }

    override suspend fun markFailed(id: Long, error: String) {
        val i = rows.indexOfFirst { it.id == id }
        if (i < 0) return
        rows[i] = rows[i].copy(
            status = OutboxStatus.FAILED,
            lastError = error.take(500),
            updatedAtMs = currentTimeMs(),
        )
    }

    override fun observePendingCount(): Flow<Int> =
        kotlinx.coroutines.flow.flow {
            emit(rows.count { it.status != OutboxStatus.DONE })
        }
}
