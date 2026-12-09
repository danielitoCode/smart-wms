package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewAction
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.ListPendingAdjustmentsUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.ReviewAdjustmentsUseCase
import com.tecnotactil.smartwms.infrastructure.api.ApiError
import com.tecnotactil.smartwms.infrastructure.cache.InMemoryPreferencesStore
import com.tecnotactil.smartwms.infrastructure.warehouse.WarehouseContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CountApprovalsStateTest {

    private val dispatcher = StandardTestDispatcher()
    private val testScope = TestScope(dispatcher)

    private val repo = FakeInventoryRepository()
    private val listUc = ListPendingAdjustmentsUseCase(repo)
    private val reviewUc = ReviewAdjustmentsUseCase(repo)
    private val preferences = InMemoryPreferencesStore()
    private val warehouseContext = WarehouseContext(preferences)

    private fun createState(): CountApprovalsState =
        CountApprovalsState(
            listPending = listUc,
            review = reviewUc,
            warehouseContext = warehouseContext,
            scope = testScope,
        )

    private suspend fun withWarehouse(id: Int = 1) {
        warehouseContext.syncFromUser(listOf(id))
    }

    @Test
    fun load_withoutWarehouse_failsClosed() = runTest(dispatcher) {
        val state = createState()

        state.load()
        assertTrue(state.state.value.loading)
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertTrue(ui.items.isEmpty())
        assertNotNull(ui.error)
        assertNull(repo.lastPendingWarehouseId)
    }

    @Test
    fun load_success_populatesItems() = runTest(dispatcher) {
        withWarehouse(1)
        repo.pendingResult = FakeInventoryRepository.samplePendingPage()
        val state = createState()

        state.load()
        assertTrue(state.state.value.loading)
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertNull(ui.error)
        assertEquals(1, ui.items.size)
        assertEquals(501, ui.items[0].adjustmentId)
        assertEquals(1, ui.total)
        assertEquals(1, repo.lastPendingWarehouseId)
        assertEquals(1, repo.lastPendingPage)
        assertEquals(200, repo.lastPendingPerPage)
    }

    @Test
    fun load_whileLoading_isIgnored() = runTest(dispatcher) {
        withWarehouse(1)
        repo.pendingResult = FakeInventoryRepository.samplePendingPage()
        val state = createState()

        state.load()
        assertTrue(state.state.value.loading)
        state.load() // re-entrancy
        advanceUntilIdle()

        assertEquals(1, repo.lastPendingPage) // still one call path; second ignored while loading
        assertEquals(1, state.state.value.items.size)
    }

    @Test
    fun load_apiError_setsUserMessage() = runTest(dispatcher) {
        withWarehouse(1)
        repo.pendingError = ApiError(status = 403, message = "forbidden", code = "forbidden")
        val state = createState()

        state.load()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertTrue(ui.items.isEmpty())
        assertNotNull(ui.error)
    }

    @Test
    fun approve_success_recordsDecision_andReloads() = runTest(dispatcher) {
        withWarehouse(1)
        repo.pendingResult = FakeInventoryRepository.samplePendingPage()
        repo.reviewResult = com.tecnotactil.smartwms.feature.inventory.domain.entity.ReviewAdjustmentsResult(
            approved = 1,
            rejected = 0,
        )
        val state = createState()
        state.load()
        advanceUntilIdle()

        // After approve, queue empty
        repo.pendingResult = FakeInventoryRepository.samplePendingPage(adjustments = emptyList())

        state.approve(501)
        assertTrue(state.state.value.reviewing)
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.reviewing)
        assertNull(ui.error)
        assertNotNull(ui.message)
        assertTrue(ui.message!!.contains("Aprobados 1"))
        assertEquals(1, repo.lastReviewDecisions?.size)
        assertEquals(501, repo.lastReviewDecisions?.first()?.adjustmentId)
        assertEquals(AdjustmentReviewAction.APPROVE, repo.lastReviewDecisions?.first()?.action)
        assertTrue(ui.items.isEmpty())
        assertEquals(0, ui.total)
    }

    @Test
    fun confirmReject_blankReason_setsError_withoutCallingRepo() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        state.beginReject(501)
        state.onRejectReasonChange("   ")

        state.confirmReject()
        advanceUntilIdle()

        assertEquals("Motivo de rechazo obligatorio", state.state.value.error)
        assertNull(repo.lastReviewDecisions)
    }

    @Test
    fun confirmReject_success_recordsReject_andClearsTarget() = runTest(dispatcher) {
        withWarehouse(1)
        repo.pendingResult = FakeInventoryRepository.samplePendingPage()
        repo.reviewResult = com.tecnotactil.smartwms.feature.inventory.domain.entity.ReviewAdjustmentsResult(
            approved = 0,
            rejected = 1,
        )
        val state = createState()
        state.load()
        advanceUntilIdle()

        repo.pendingResult = FakeInventoryRepository.samplePendingPage(adjustments = emptyList())

        state.beginReject(501)
        state.onRejectReasonChange("Conteo incorrecto")
        state.confirmReject()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.reviewing)
        assertNull(ui.rejectTargetId)
        assertEquals("", ui.rejectReason)
        assertNotNull(ui.message)
        assertTrue(ui.message!!.contains("Rechazados 1"))
        val decision = repo.lastReviewDecisions?.single()
        assertEquals(501, decision?.adjustmentId)
        assertEquals(AdjustmentReviewAction.REJECT, decision?.action)
        assertEquals("Conteo incorrecto", decision?.rejectionReason)
    }

    @Test
    fun approve_apiError_setsUserMessage() = runTest(dispatcher) {
        withWarehouse(1)
        repo.pendingResult = FakeInventoryRepository.samplePendingPage()
        repo.reviewError = ApiError(status = 409, message = "already reviewed", code = "conflict")
        val state = createState()
        state.load()
        advanceUntilIdle()

        state.approve(501)
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.reviewing)
        assertNotNull(ui.error)
        assertEquals(1, ui.items.size) // queue not cleared on failure
    }

    @Test
    fun cancelReject_clearsTarget() = runTest(dispatcher) {
        val state = createState()
        state.beginReject(501)
        state.onRejectReasonChange("x")
        state.cancelReject()

        assertNull(state.state.value.rejectTargetId)
        assertEquals("", state.state.value.rejectReason)
    }
}
