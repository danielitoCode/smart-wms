package com.tecnotactil.smartwms.infrastructure.db

import com.tecnotactil.smartwms.infrastructure.api.ApiError
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OutboxSyncWorkerTest {

    private class FakeTransport(
        private val onPost: (path: String, body: JsonElement) -> Unit = { _, _ -> },
    ) : OutboxHttpTransport {
        val paths = mutableListOf<String>()
        var failWith: Throwable? = null

        override suspend fun postJson(path: String, body: JsonElement) {
            paths += path
            failWith?.let { throw it }
            onPost(path, body)
        }
    }

    @Test
    fun resolvePath_mapsKnownOperations() {
        assertEquals("/api/picking/confirm", OutboxSyncWorker.resolvePath(OutboxOperation.CONFIRM_PICK))
        assertEquals("/api/picking/short", OutboxSyncWorker.resolvePath(OutboxOperation.SHORT_PICK))
        assertEquals("/api/picking/complete-batch", OutboxSyncWorker.resolvePath(OutboxOperation.COMPLETE_BATCH))
        assertEquals("/api/receiving/receive", OutboxSyncWorker.resolvePath(OutboxOperation.RECEIVE))
        assertEquals("/api/putaway/confirm", OutboxSyncWorker.resolvePath(OutboxOperation.CONFIRM_PUTAWAY))
        assertEquals(
            "/api/putaway/update-preferred",
            OutboxSyncWorker.resolvePath(OutboxOperation.UPDATE_PREFERRED),
        )
        assertEquals("/api/packing/verify", OutboxSyncWorker.resolvePath(OutboxOperation.VERIFY_PACK))
        assertEquals("/api/packing/complete", OutboxSyncWorker.resolvePath(OutboxOperation.COMPLETE_PACK))
        assertEquals("/api/shipping/fulfill", OutboxSyncWorker.resolvePath(OutboxOperation.FULFILL_SHIPMENT))
        assertEquals(
            "/api/inventory/cycle-count/submit",
            OutboxSyncWorker.resolvePath(OutboxOperation.SUBMIT_CYCLE_COUNT),
        )
        assertEquals(
            "/api/admin/adjustments/direct",
            OutboxSyncWorker.resolvePath(OutboxOperation.CREATE_DIRECT_ADJUSTMENT),
        )
        assertNull(OutboxSyncWorker.resolvePath("unknown_op"))
    }

    @Test
    fun syncOnce_emptyOutbox_returnsZeros() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        val transport = FakeTransport()
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(0, result.processed)
        assertEquals(0, result.succeeded)
        assertTrue(transport.paths.isEmpty())
    }

    @Test
    fun syncOnce_success_marksDoneAndPostsCorrectPath() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        val id = outbox.enqueue(
            feature = OutboxFeature.PICKING,
            operation = OutboxOperation.CONFIRM_PICK,
            payloadJson = """{"pick_task_id":1,"scanned_barcode":"ABC","quantity_picked":2.0}""",
            warehouseId = 10,
        )
        val transport = FakeTransport()
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(1, result.processed)
        assertEquals(1, result.succeeded)
        assertEquals(0, result.failed)
        assertEquals(listOf("/api/picking/confirm"), transport.paths)

        val remaining = outbox.listReady()
        assertTrue(remaining.none { it.id == id }, "DONE rows must not appear in listReady")
    }

    @Test
    fun syncOnce_updatePreferred_postsPutawayPathAndMarksDone() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        val payload = """{"item_id":9,"bin_id":12,"set_as_primary":true}"""
        val id = outbox.enqueue(
            feature = OutboxFeature.PUTAWAY,
            operation = OutboxOperation.UPDATE_PREFERRED,
            payloadJson = payload,
            warehouseId = 1,
        )
        val transport = FakeTransport()
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(1, result.processed)
        assertEquals(1, result.succeeded)
        assertEquals(0, result.failed)
        assertEquals(listOf("/api/putaway/update-preferred"), transport.paths)
        assertTrue(outbox.listReady().none { it.id == id })
    }

    @Test
    fun syncOnce_submitCycleCount_postsInventoryPathAndMarksDone() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        val payload =
            """{"count_id":10,"lines":[{"count_line_id":100,"counted_quantity":8}]}"""
        val id = outbox.enqueue(
            feature = OutboxFeature.INVENTORY,
            operation = OutboxOperation.SUBMIT_CYCLE_COUNT,
            payloadJson = payload,
            warehouseId = 1,
        )
        val transport = FakeTransport()
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(1, result.processed)
        assertEquals(1, result.succeeded)
        assertEquals(0, result.failed)
        assertEquals(listOf("/api/inventory/cycle-count/submit"), transport.paths)
        assertTrue(outbox.listReady().none { it.id == id })
    }

    @Test
    fun syncOnce_createDirectAdjustment_postsAdminPathAndMarksDone() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        val payload =
            """{"item_id":42,"bin_id":7,"warehouse_id":1,"adjustment_type":"ADD","quantity":3,"reason":"Found stock"}"""
        val id = outbox.enqueue(
            feature = OutboxFeature.INVENTORY,
            operation = OutboxOperation.CREATE_DIRECT_ADJUSTMENT,
            payloadJson = payload,
            warehouseId = 1,
        )
        val transport = FakeTransport()
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(1, result.processed)
        assertEquals(1, result.succeeded)
        assertEquals(0, result.failed)
        assertEquals(listOf("/api/admin/adjustments/direct"), transport.paths)
        assertTrue(outbox.listReady().none { it.id == id })
    }

    @Test
    fun syncOnce_createDirectAdjustment_httpError_marksFailed() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        outbox.enqueue(
            feature = OutboxFeature.INVENTORY,
            operation = OutboxOperation.CREATE_DIRECT_ADJUSTMENT,
            payloadJson =
                """{"item_id":42,"bin_id":7,"warehouse_id":1,"adjustment_type":"REMOVE","quantity":1,"reason":"Damaged"}""",
            warehouseId = 1,
        )
        val transport = FakeTransport().apply {
            failWith = ApiError(status = 400, message = "insufficient stock", code = "validation_error")
        }
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(1, result.processed)
        assertEquals(0, result.succeeded)
        assertEquals(1, result.failed)
        assertEquals(listOf("/api/admin/adjustments/direct"), transport.paths)
        val ready = outbox.listReady()
        assertEquals(1, ready.size)
        assertEquals(OutboxStatus.FAILED, ready[0].status)
        assertTrue(ready[0].lastError?.contains("insufficient stock") == true)
        assertEquals(1, ready[0].attempts)
    }

    @Test
    fun syncOnce_submitCycleCount_httpConflict_marksFailed() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        outbox.enqueue(
            feature = OutboxFeature.INVENTORY,
            operation = OutboxOperation.SUBMIT_CYCLE_COUNT,
            payloadJson = """{"count_id":10,"lines":[{"count_line_id":100,"counted_quantity":1}]}""",
            warehouseId = 1,
        )
        val transport = FakeTransport().apply {
            failWith = ApiError(status = 409, message = "Already submitted", code = "conflict")
        }
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(1, result.processed)
        assertEquals(0, result.succeeded)
        assertEquals(1, result.failed)
        val ready = outbox.listReady()
        assertEquals(1, ready.size)
        assertEquals(OutboxStatus.FAILED, ready[0].status)
        assertTrue(ready[0].lastError?.contains("Already submitted") == true)
        assertEquals(1, ready[0].attempts)
    }

    @Test
    fun syncOnce_networkError_marksFailedAndCountsFail() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        outbox.enqueue(
            feature = OutboxFeature.RECEIVING,
            operation = OutboxOperation.RECEIVE,
            payloadJson = """{"po_id":5,"items":[]}""",
            warehouseId = 1,
        )
        val transport = FakeTransport().apply {
            failWith = ApiError.network("offline")
        }
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(1, result.processed)
        assertEquals(0, result.succeeded)
        assertEquals(1, result.failed)

        val ready = outbox.listReady()
        assertEquals(1, ready.size)
        assertEquals(OutboxStatus.FAILED, ready[0].status)
        assertTrue(ready[0].lastError?.contains("offline") == true)
        assertEquals(1, ready[0].attempts)
    }

    @Test
    fun syncOnce_unknownOperation_marksFailedWithoutHttp() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        outbox.enqueue(
            feature = "misc",
            operation = "not_a_real_op",
            payloadJson = "{}",
            warehouseId = null,
        )
        val transport = FakeTransport()
        val worker = OutboxSyncWorker(outbox, transport)

        val result = worker.syncOnce()

        assertEquals(1, result.failed)
        assertTrue(transport.paths.isEmpty())
        val ready = outbox.listReady()
        assertEquals(1, ready.size)
        assertTrue(ready[0].lastError?.contains("Unknown") == true)
    }

    @Test
    fun syncOnce_maxAttempts_skipsRow() = runBlocking {
        val outbox = InMemoryOutboxRepository()
        outbox.enqueue(
            feature = OutboxFeature.PACKING,
            operation = OutboxOperation.COMPLETE_PACK,
            payloadJson = """{"so_id":9}""",
            warehouseId = null,
        )
        val transport = FakeTransport().apply {
            failWith = ApiError.network("still offline")
        }
        val worker = OutboxSyncWorker(outbox, transport, maxAttempts = 2)

        // attempt 1 and 2 fail → attempts becomes 2
        worker.syncOnce()
        worker.syncOnce()
        // attempt already at max → skip
        val result = worker.syncOnce()

        assertEquals(1, result.skipped)
        assertEquals(0, result.succeeded)
        // only two HTTP calls from the first two passes
        assertEquals(2, transport.paths.size)
    }

    @Test
    fun syncOnce_postsParsedJsonBody() = runBlocking {
        var captured: JsonElement? = null
        val transport = FakeTransport { _, body -> captured = body }
        val outbox = InMemoryOutboxRepository()
        outbox.enqueue(
            feature = OutboxFeature.SHIPPING,
            operation = OutboxOperation.FULFILL_SHIPMENT,
            payloadJson = """{"so_id":3,"tracking_number":"T1","carrier":"UPS"}""",
            warehouseId = null,
        )
        val worker = OutboxSyncWorker(outbox, transport)

        worker.syncOnce()

        assertTrue(captured is JsonObject)
        val obj = captured as JsonObject
        assertEquals("3", obj["so_id"]?.toString())
        assertEquals(listOf("/api/shipping/fulfill"), transport.paths)
    }
}
