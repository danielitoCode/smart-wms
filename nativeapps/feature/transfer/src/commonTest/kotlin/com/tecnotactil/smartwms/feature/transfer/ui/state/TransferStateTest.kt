package com.tecnotactil.smartwms.feature.transfer.ui.state

import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemStockLocation
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
import com.tecnotactil.smartwms.feature.transfer.domain.FakeTransferRepository
import com.tecnotactil.smartwms.feature.transfer.domain.usecase.MoveInventoryUseCase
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

/**
 * Minimal inventory port for transfer UI tests (lookup only).
 */
private class LookupOnlyInventoryRepository : InventoryRepository {
    var lastLookupBarcode: String? = null
    var lookupResult: ItemBarcodeLookup = sampleLookup()
    var lookupError: Throwable? = null

    override suspend fun lookupBarcode(barcode: String): ItemBarcodeLookup {
        lastLookupBarcode = barcode
        lookupError?.let { throw it }
        return lookupResult
    }

    override suspend fun getOverview(params: com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryQuery) =
        error("not used")

    override suspend fun getItemInventory(
        itemId: Int,
        params: com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryQuery,
    ) = error("not used")

    override suspend fun createCycleCounts(warehouseId: Int, binIds: List<Int>) = error("not used")
    override suspend fun getCycleCount(countId: Int) = error("not used")
    override suspend fun submitCycleCount(
        countId: Int,
        lines: List<com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine>,
    ) = error("not used")

    override suspend fun createDirectAdjustment(
        input: com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentInput,
    ) = error("not used")

    override suspend fun listPendingAdjustments(warehouseId: Int?, page: Int, perPage: Int) =
        error("not used")

    override suspend fun reviewAdjustments(
        decisions: List<com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewDecision>,
    ) = error("not used")

    companion object {
        fun sampleLookup(
            locations: List<ItemStockLocation> = listOf(
                ItemStockLocation(
                    binId = 7,
                    binCode = "A-01",
                    quantityOnHand = 10.0,
                    quantityAllocated = 0.0,
                    quantityAvailable = 10.0,
                ),
            ),
        ): ItemBarcodeLookup = ItemBarcodeLookup(
            itemId = 42,
            sku = "SKU-42",
            itemName = "Widget",
            locations = locations,
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TransferStateTest {

    private val dispatcher = StandardTestDispatcher()
    private val testScope = TestScope(dispatcher)

    private val inventory = LookupOnlyInventoryRepository()
    private val transferRepo = FakeTransferRepository()
    private val lookupUc = LookupBarcodeUseCase(inventory)
    private val moveUc = MoveInventoryUseCase(transferRepo)
    private val preferences = InMemoryPreferencesStore()
    private val warehouseContext = WarehouseContext(preferences)
    private val outbox = InMemoryOutboxRepository()

    private fun createState(): TransferState =
        TransferState(
            lookupBarcode = lookupUc,
            moveInventory = moveUc,
            warehouseContext = warehouseContext,
            outbox = outbox,
            scope = testScope,
        )

    private suspend fun withWarehouse(id: Int = 1) {
        warehouseContext.syncFromUser(listOf(id))
    }

    private suspend fun resolveItem(state: TransferState, code: String = "SKU-42") {
        inventory.lookupResult = LookupOnlyInventoryRepository.sampleLookup()
        state.onScanInputChange(code)
        state.lookup()
        testScope.advanceUntilIdle()
        assertNotNull(state.state.value.lookup)
    }

    @Test
    fun lookup_blank_setsError_withoutCallingRepository() = runTest(dispatcher) {
        val state = createState()
        state.onScanInputChange("   ")

        state.lookup()
        advanceUntilIdle()

        assertEquals("Escanea o introduce SKU/UPC", state.state.value.error)
        assertFalse(state.state.value.lookingUp)
        assertNull(inventory.lastLookupBarcode)
    }

    @Test
    fun lookup_withoutWarehouse_failsClosed() = runTest(dispatcher) {
        val state = createState()
        state.onScanInputChange("SKU-42")

        state.lookup()
        assertTrue(state.state.value.lookingUp)
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.lookingUp)
        assertNull(ui.lookup)
        assertNotNull(ui.error)
        assertNull(inventory.lastLookupBarcode)
    }

    @Test
    fun lookup_success_autoSelectsSingleBin() = runTest(dispatcher) {
        withWarehouse(1)
        inventory.lookupResult = LookupOnlyInventoryRepository.sampleLookup()
        val state = createState()
        state.onScanInputChange("SKU-42")

        state.lookup()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.lookingUp)
        assertNull(ui.error)
        assertEquals(42, ui.lookup?.itemId)
        assertEquals(7, ui.fromBinId)
        assertEquals("A-01", ui.fromBinCode)
        assertEquals("SKU-42", inventory.lastLookupBarcode)
    }

    @Test
    fun lookup_multipleLocations_leavesFromBinUnselected() = runTest(dispatcher) {
        withWarehouse(1)
        inventory.lookupResult = LookupOnlyInventoryRepository.sampleLookup(
            locations = listOf(
                ItemStockLocation(7, "A", quantityOnHand = 1.0, quantityAllocated = 0.0, quantityAvailable = 1.0),
                ItemStockLocation(8, "B", quantityOnHand = 2.0, quantityAllocated = 0.0, quantityAvailable = 2.0),
            ),
        )
        val state = createState()
        state.onScanInputChange("SKU-42")
        state.lookup()
        advanceUntilIdle()

        assertNotNull(state.state.value.lookup)
        assertNull(state.state.value.fromBinId)
        assertEquals(2, state.state.value.lookup!!.locations.size)
    }

    @Test
    fun submit_withoutLookup_setsError() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        state.submit()
        advanceUntilIdle()

        assertEquals("Resuelve un item antes de mover", state.state.value.error)
        assertNull(transferRepo.lastInput)
    }

    @Test
    fun submit_sameBins_setsError() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        resolveItem(state)
        state.onToBinIdChange("7") // same as auto-selected from bin
        state.onQuantityChange("2")

        state.submit()
        advanceUntilIdle()

        assertEquals("Origen y destino deben ser distintos", state.state.value.error)
        assertNull(transferRepo.lastInput)
    }

    @Test
    fun submit_invalidQty_setsError() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        resolveItem(state)
        state.onToBinIdChange("9")
        state.onQuantityChange("0")

        state.submit()
        advanceUntilIdle()

        assertEquals("Cantidad debe ser mayor que 0", state.state.value.error)
        assertNull(transferRepo.lastInput)
    }

    @Test
    fun submit_success_setsResult_andClearsQty() = runTest(dispatcher) {
        withWarehouse(1)
        transferRepo.result = FakeTransferRepository.sampleResult(transferId = 77, quantityMoved = 3)
        val state = createState()
        resolveItem(state)
        state.onToBinIdChange("9")
        state.onQuantityChange("3")
        state.onReasonChange("Reorganize")

        state.submit()
        assertTrue(state.state.value.submitting)
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.submitting)
        assertNull(ui.error)
        assertFalse(ui.queuedOffline)
        assertEquals(77, ui.lastResult?.transferId)
        assertEquals("1", ui.quantityInput)
        assertEquals("", ui.reason)
        assertNotNull(ui.message)
        assertEquals(42, transferRepo.lastInput?.itemId)
        assertEquals(7, transferRepo.lastInput?.fromBinId)
        assertEquals(9, transferRepo.lastInput?.toBinId)
        assertEquals(3, transferRepo.lastInput?.quantity)
        assertEquals("Reorganize", transferRepo.lastInput?.reason)
    }

    @Test
    fun submit_networkError_enqueuesOutbox() = runTest(dispatcher) {
        withWarehouse(1)
        transferRepo.error = ApiError.network("offline")
        val state = createState()
        resolveItem(state)
        state.onToBinIdChange("9")
        state.onQuantityChange("2")

        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.submitting)
        assertTrue(ui.queuedOffline)
        assertNull(ui.error)
        assertNotNull(ui.message)
        val pending = outbox.listReady()
        assertTrue(pending.any { it.operation == OutboxOperation.MOVE_BIN })
        assertTrue(pending.any { it.feature == OutboxFeature.TRANSFER })
    }

    @Test
    fun submit_apiError_setsUserMessage_withoutOutbox() = runTest(dispatcher) {
        withWarehouse(1)
        transferRepo.error = ApiError(status = 400, message = "insufficient stock", code = "validation_error")
        val state = createState()
        resolveItem(state)
        state.onToBinIdChange("9")
        state.onQuantityChange("5")

        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.submitting)
        assertFalse(ui.queuedOffline)
        assertNotNull(ui.error)
        assertTrue(outbox.listReady().isEmpty())
    }

    @Test
    fun clear_resetsUiState() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        resolveItem(state)
        state.onToBinIdChange("9")
        state.onReasonChange("x")
        state.clear()

        val ui = state.state.value
        assertEquals("", ui.scanInput)
        assertNull(ui.lookup)
        assertNull(ui.fromBinId)
        assertEquals("", ui.toBinIdInput)
        assertEquals("1", ui.quantityInput)
        assertNull(ui.error)
        assertFalse(ui.queuedOffline)
    }
}
