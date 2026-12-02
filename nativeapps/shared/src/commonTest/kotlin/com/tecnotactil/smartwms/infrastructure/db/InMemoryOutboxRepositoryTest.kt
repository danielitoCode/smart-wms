package com.tecnotactil.smartwms.infrastructure.db

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InMemoryOutboxRepositoryTest {

    @Test
    fun enqueue_and_listReady_fifo() = runBlocking {
        val repo = InMemoryOutboxRepository()
        val a = repo.enqueue(OutboxFeature.PICKING, OutboxOperation.CONFIRM_PICK, "{}", 1)
        val b = repo.enqueue(OutboxFeature.RECEIVING, OutboxOperation.RECEIVE, "{}", 1)

        val ready = repo.listReady()
        assertEquals(listOf(a, b), ready.map { it.id })
        assertEquals(OutboxStatus.PENDING, ready[0].status)
    }

    @Test
    fun markDone_removesFromReady() = runBlocking {
        val repo = InMemoryOutboxRepository()
        val id = repo.enqueue(OutboxFeature.PUTAWAY, OutboxOperation.CONFIRM_PUTAWAY, "{}", 2)
        repo.markInFlight(id)
        repo.markDone(id)

        assertTrue(repo.listReady().isEmpty())
    }

    @Test
    fun markFailed_staysReadyWithError() = runBlocking {
        val repo = InMemoryOutboxRepository()
        val id = repo.enqueue(OutboxFeature.PACKING, OutboxOperation.VERIFY_PACK, "{}", null)
        repo.markInFlight(id)
        repo.markFailed(id, "timeout")

        val ready = repo.listReady()
        assertEquals(1, ready.size)
        assertEquals(OutboxStatus.FAILED, ready[0].status)
        assertEquals("timeout", ready[0].lastError)
        assertEquals(1, ready[0].attempts)
    }
}
