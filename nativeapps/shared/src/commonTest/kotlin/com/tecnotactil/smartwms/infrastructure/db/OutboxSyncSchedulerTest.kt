package com.tecnotactil.smartwms.infrastructure.db

import kotlin.test.Test
import kotlin.test.assertEquals

class OutboxSyncSchedulerTest {

    private val base = 30_000L
    private val max = 300_000L

    @Test
    fun computeNext_idle_staysAtBase() {
        val next = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = base,
            result = OutboxSyncWorker.SyncResult(),
            threw = false,
        )
        assertEquals(base, next)
    }

    @Test
    fun computeNext_allSucceeded_resetsToBase() {
        val next = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = 120_000L,
            result = OutboxSyncWorker.SyncResult(processed = 3, succeeded = 3),
            threw = false,
        )
        assertEquals(base, next)
    }

    @Test
    fun computeNext_failures_doubleUpToMax() {
        val step1 = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = base,
            result = OutboxSyncWorker.SyncResult(processed = 2, failed = 2),
            threw = false,
        )
        assertEquals(60_000L, step1)

        val step2 = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = step1,
            result = OutboxSyncWorker.SyncResult(processed = 1, failed = 1),
            threw = false,
        )
        assertEquals(120_000L, step2)

        val step3 = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = step2,
            result = OutboxSyncWorker.SyncResult(processed = 1, failed = 1),
            threw = false,
        )
        assertEquals(240_000L, step3)

        val step4 = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = step3,
            result = OutboxSyncWorker.SyncResult(processed = 1, failed = 1),
            threw = false,
        )
        assertEquals(max, step4)
    }

    @Test
    fun computeNext_exception_backsOff() {
        val next = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = base,
            result = null,
            threw = true,
        )
        assertEquals(60_000L, next)
    }

    @Test
    fun computeNext_partialSuccess_stillBacksOff() {
        val next = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = base,
            result = OutboxSyncWorker.SyncResult(processed = 4, succeeded = 2, failed = 2),
            threw = false,
        )
        assertEquals(60_000L, next)
    }

    @Test
    fun computeNext_skippedOnly_resetsToBase() {
        val next = OutboxSyncScheduler.computeNextIntervalMs(
            baseMs = base,
            maxMs = max,
            currentMs = 120_000L,
            result = OutboxSyncWorker.SyncResult(processed = 1, skipped = 1),
            threw = false,
        )
        assertEquals(base, next)
    }
}
