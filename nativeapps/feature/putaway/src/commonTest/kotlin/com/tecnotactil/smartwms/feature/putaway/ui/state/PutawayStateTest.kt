package com.tecnotactil.smartwms.feature.putaway.ui.state

import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayResult
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PendingPutawayItem
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PutawaySuggestion
import com.tecnotactil.smartwms.feature.putaway.domain.entity.SuggestedBin
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredResult
import com.tecnotactil.smartwms.feature.putaway.domain.repository.PutawayRepository
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ConfirmPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ListPendingPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.SuggestPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.UpdatePreferredBinUseCase
import com.tecnotactil.smartwms.infrastructure.api.ApiError
import com.tecnotactil.smartwms.infrastructure.cache.InMemoryPreferencesStore
import com.tecnotactil.smartwms.infrastructure.db.InMemoryOutboxRepository
import com.tecnotactil.smartwms.infrastructure.db.OutboxFeature
import com.tecnotactil.smartwms.infrastructure.db.OutboxOperation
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
class PutawayStateTest {

    private val dispatcher = StandardTestDispatcher()
    private val testScope = TestScope(dispatcher)

    private val repo = FakePutawayRepository()
    private val listPending = ListPendingPutawayUseCase(repo)
    private val suggest = SuggestPutawayUseCase(repo)
    private val confirm = ConfirmPutawayUseCase(repo)
    private val updatePreferred = UpdatePreferredBinUseCase(repo)
    private val preferences = InMemoryPreferencesStore()
    private val warehouseContext = WarehouseContext(preferences)
    private val outbox = InMemoryOutboxRepository()

    private fun createState(): PutawayState =
        PutawayState(
            listPending = listPending,
            suggest = suggest,
            confirm = confirm,
            updatePreferred = updatePreferred,
            warehouseContext = warehouseContext,
            outbox = outbox,
            scope = testScope,
        )

    private suspend fun withWarehouse(id: Int = 1) {
        warehouseContext.syncFromUser(listOf(id))
    }

    private fun sampleItem(
        itemId: Int = 9,
        binId: Int = 3,
    ) = PendingPutawayItem(
        inventoryId = 100,
        itemId = itemId,
        sku = "SKU-$itemId",
        itemName = "Widget $itemId",
        quantity = 5.0,
        binId = binId,
        binCode = "STG-$binId",
        lotNumber = null,
    )

    private suspend fun loadAndSelect(
        state: PutawayState,
        item: PendingPutawayItem = sampleItem(),
    ) {
        withWarehouse(1)
        repo.pending = listOf(item)
        state.load()
        advanceUntilIdle()
        state.select(item)
        advanceUntilIdle()
    }

    @Test
    fun load_withoutWarehouse_setsError() = runTest(dispatcher) {
        val state = createState()
        state.load()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertNotNull(ui.error)
        assertTrue(ui.items.isEmpty())
    }

    @Test
    fun load_withWarehouse_populatesItems() = runTest(dispatcher) {
        withWarehouse(1)
        repo.pending = listOf(sampleItem())
        val state = createState()

        state.load()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertNull(ui.error)
        assertEquals(1, ui.items.size)
        assertEquals(9, ui.items.first().itemId)
        assertEquals(1, repo.lastListWarehouseId)
    }

    @Test
    fun setPreferred_invalidBin_setsError_withoutCall() = runTest(dispatcher) {
        val state = createState()
        loadAndSelect(state)
        state.onToBinChange("0")

        state.setPreferredFromDestination()
        advanceUntilIdle()

        assertEquals("toBinId must be a positive integer", state.state.value.error)
        assertNull(repo.lastPreferredInput)
        assertTrue(outbox.listReady().isEmpty())
    }

    @Test
    fun setPreferred_success_showsMessage_andRefreshesSuggestion() = runTest(dispatcher) {
        val state = createState()
        loadAndSelect(state)
        state.onToBinChange("12")

        state.setPreferredFromDestination()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.updatingPreferred)
        assertNull(ui.error)
        assertFalse(ui.queuedOffline)
        assertNotNull(ui.successMessage)
        assertEquals(9, repo.lastPreferredInput?.itemId)
        assertEquals(12, repo.lastPreferredInput?.binId)
        assertTrue(repo.lastPreferredInput?.setAsPrimary == true)
        assertEquals(9, repo.lastSuggestItemId)
    }

    @Test
    fun setPreferred_networkError_enqueuesOutbox_andSetsQueuedOffline() = runTest(dispatcher) {
        repo.updatePreferredError = ApiError.network("offline")
        val state = createState()
        loadAndSelect(state)
        state.onToBinChange("12")

        state.setPreferredFromDestination()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.updatingPreferred)
        assertNull(ui.error)
        assertTrue(ui.queuedOffline)
        assertNotNull(ui.successMessage)
        assertTrue(ui.successMessage!!.contains("encolado", ignoreCase = true))

        val pending = outbox.listReady()
        assertEquals(1, pending.size)
        val entry = pending.first()
        assertEquals(OutboxFeature.PUTAWAY, entry.feature)
        assertEquals(OutboxOperation.UPDATE_PREFERRED, entry.operation)
        assertEquals(1, entry.warehouseId)
        assertTrue(
            entry.payloadJson.contains("\"item_id\":9") ||
                entry.payloadJson.contains("\"item_id\": 9"),
        )
        assertTrue(
            entry.payloadJson.contains("\"bin_id\":12") ||
                entry.payloadJson.contains("\"bin_id\": 12"),
        )
        assertTrue(entry.payloadJson.contains("set_as_primary"))
    }

    @Test
    fun setPreferred_nonNetworkError_setsError_withoutEnqueue() = runTest(dispatcher) {
        repo.updatePreferredError = ApiError(status = 403, message = "Forbidden", code = "forbidden")
        val state = createState()
        loadAndSelect(state)
        state.onToBinChange("12")

        state.setPreferredFromDestination()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.updatingPreferred)
        assertFalse(ui.queuedOffline)
        assertNotNull(ui.error)
        assertTrue(outbox.listReady().isEmpty())
    }

    @Test
    fun confirm_networkError_enqueuesConfirmPutaway() = runTest(dispatcher) {
        repo.confirmError = ApiError.network("offline")
        val state = createState()
        loadAndSelect(state)
        state.onToBinChange("20")
        state.onQtyChange("2")

        state.confirmSelected()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.confirming)
        assertNull(ui.error)
        assertTrue(ui.queuedOffline)
        assertNull(ui.selected)

        val pending = outbox.listReady()
        assertEquals(1, pending.size)
        val entry = pending.first()
        assertEquals(OutboxFeature.PUTAWAY, entry.feature)
        assertEquals(OutboxOperation.CONFIRM_PUTAWAY, entry.operation)
        assertEquals(1, entry.warehouseId)
        assertTrue(entry.payloadJson.contains("item_id"))
        assertTrue(entry.payloadJson.contains("to_bin_id"))
    }

    @Test
    fun confirm_success_clearsSelection_andReloads() = runTest(dispatcher) {
        val state = createState()
        loadAndSelect(state)
        state.onToBinChange("20")
        state.onQtyChange("2")

        // After confirm, load() is called — leave one remaining item so list is not empty
        repo.pending = emptyList()

        state.confirmSelected()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.confirming)
        assertNull(ui.error)
        assertFalse(ui.queuedOffline)
        assertNull(ui.selected)
        assertNotNull(ui.successMessage)
        assertNotNull(repo.lastConfirmInput)
        assertEquals(20, repo.lastConfirmInput!!.toBinId)
        assertEquals(2.0, repo.lastConfirmInput!!.quantity)
    }

    private class FakePutawayRepository : PutawayRepository {
        var pending: List<PendingPutawayItem> = emptyList()
        var lastListWarehouseId: Int? = null
        var lastSuggestItemId: Int? = null
        var lastPreferredInput: UpdatePreferredInput? = null
        var lastConfirmInput: ConfirmPutawayInput? = null
        var updatePreferredError: Throwable? = null
        var confirmError: Throwable? = null

        override suspend fun listPending(warehouseId: Int): List<PendingPutawayItem> {
            lastListWarehouseId = warehouseId
            return pending
        }

        override suspend fun suggest(itemId: Int): PutawaySuggestion {
            lastSuggestItemId = itemId
            return PutawaySuggestion(
                itemId = itemId,
                sku = "SKU-$itemId",
                itemName = "Widget",
                preferredBin = SuggestedBin(
                    binId = 12,
                    binCode = "A-12",
                    binBarcode = null,
                    zoneName = "A",
                    priority = 1,
                ),
                suggestedBin = null,
            )
        }

        override suspend fun confirm(input: ConfirmPutawayInput): ConfirmPutawayResult {
            confirmError?.let { throw it }
            lastConfirmInput = input
            return ConfirmPutawayResult(
                message = "Putaway confirmed",
                transferId = 1,
                item = "SKU-${input.itemId}",
                fromBin = "STG-${input.fromBinId}",
                toBin = "A-${input.toBinId}",
                quantity = input.quantity,
            )
        }

        override suspend fun updatePreferred(input: UpdatePreferredInput): UpdatePreferredResult {
            updatePreferredError?.let { throw it }
            lastPreferredInput = input
            return UpdatePreferredResult(
                message = "Preferred bin updated",
                itemId = input.itemId,
                binId = input.binId,
                binCode = "A-${input.binId}",
            )
        }
    }
}
