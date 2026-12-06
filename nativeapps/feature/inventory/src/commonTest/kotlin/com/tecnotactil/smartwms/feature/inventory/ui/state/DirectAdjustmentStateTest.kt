package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentType
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemStockLocation
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateDirectAdjustmentUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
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
class DirectAdjustmentStateTest {

    private val dispatcher = StandardTestDispatcher()
    private val testScope = TestScope(dispatcher)

    private val repo = FakeInventoryRepository()
    private val lookupUc = LookupBarcodeUseCase(repo)
    private val createUc = CreateDirectAdjustmentUseCase(repo)
    private val preferences = InMemoryPreferencesStore()
    private val warehouseContext = WarehouseContext(preferences)
    private val outbox = InMemoryOutboxRepository()

    private fun createState(): DirectAdjustmentState =
        DirectAdjustmentState(
            lookupBarcode = lookupUc,
            createDirectAdjustment = createUc,
            warehouseContext = warehouseContext,
            outbox = outbox,
            scope = testScope,
        )

    private suspend fun withWarehouse(id: Int = 1) {
        warehouseContext.syncFromUser(listOf(id))
    }

    private suspend fun resolveItem(
        state: DirectAdjustmentState,
        code: String = "SKU-42",
    ) {
        repo.lookupResult = FakeInventoryRepository.sampleLookup()
        state.onScanInputChange(code)
        state.lookup()
        // Helper is not a TestScope receiver; drive the shared test dispatcher explicitly.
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
        assertNull(repo.lastLookupBarcode)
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
        assertNull(repo.lastLookupBarcode)
    }

    @Test
    fun lookup_success_autoSelectsSingleBin() = runTest(dispatcher) {
        withWarehouse(1)
        repo.lookupResult = FakeInventoryRepository.sampleLookup()
        val state = createState()
        state.onScanInputChange("SKU-42")

        state.lookup()
        assertTrue(state.state.value.lookingUp)
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.lookingUp)
        assertNull(ui.error)
        assertEquals(42, ui.lookup?.itemId)
        assertEquals(7, ui.selectedBinId)
        assertEquals("A-01-01", ui.selectedBinCode)
        assertEquals("SKU-42", repo.lastLookupBarcode)
    }

    @Test
    fun lookup_multipleLocations_leavesBinUnselected() = runTest(dispatcher) {
        withWarehouse(1)
        repo.lookupResult = FakeInventoryRepository.sampleLookup(
            locations = listOf(
                ItemStockLocation(
                    binId = 7,
                    binCode = "A-01",
                    quantityOnHand = 1.0,
                    quantityAllocated = 0.0,
                    quantityAvailable = 1.0,
                ),
                ItemStockLocation(
                    binId = 8,
                    binCode = "B-02",
                    quantityOnHand = 2.0,
                    quantityAllocated = 0.0,
                    quantityAvailable = 2.0,
                ),
            ),
        )
        val state = createState()
        state.onScanInputChange("SKU-42")
        state.lookup()
        advanceUntilIdle()

        val ui = state.state.value
        assertNotNull(ui.lookup)
        assertNull(ui.selectedBinId)
        assertEquals(2, ui.lookup!!.locations.size)
    }

    @Test
    fun lookup_whileLookingUp_isIgnored() = runTest(dispatcher) {
        withWarehouse(1)
        repo.lookupResult = FakeInventoryRepository.sampleLookup()
        val state = createState()
        state.onScanInputChange("FIRST")
        state.lookup()
        assertTrue(state.state.value.lookingUp)

        state.onScanInputChange("SECOND")
        state.lookup()
        advanceUntilIdle()

        assertEquals("FIRST", repo.lastLookupBarcode)
    }

    @Test
    fun submit_withoutLookup_setsError() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        state.onReasonChange("Found")
        state.submit()
        advanceUntilIdle()

        assertEquals("Resuelve un item antes de ajustar", state.state.value.error)
        assertNull(repo.lastDirectAdjustment)
    }

    @Test
    fun submit_withoutBin_setsError() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        resolveItem(state)
        // Force multi-bin path already selected null
        state.clear()
        repo.lookupResult = FakeInventoryRepository.sampleLookup(
            locations = listOf(
                ItemStockLocation(7, "A", quantityOnHand = 1.0, quantityAllocated = 0.0, quantityAvailable = 1.0),
                ItemStockLocation(8, "B", quantityOnHand = 1.0, quantityAllocated = 0.0, quantityAvailable = 1.0),
            ),
        )
        state.onScanInputChange("SKU-42")
        state.lookup()
        advanceUntilIdle()
        state.onReasonChange("Found")
        state.onQuantityChange("2")

        state.submit()
        advanceUntilIdle()

        assertEquals("Selecciona un bin", state.state.value.error)
        assertNull(repo.lastDirectAdjustment)
    }

    @Test
    fun submit_invalidQty_setsError() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        resolveItem(state)
        state.onQuantityChange("0")
        state.onReasonChange("Found")

        state.submit()
        advanceUntilIdle()

        assertEquals("Cantidad debe ser mayor que 0", state.state.value.error)
        assertNull(repo.lastDirectAdjustment)
    }

    @Test
    fun submit_blankReason_setsError() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        resolveItem(state)
        state.onQuantityChange("3")
        state.onReasonChange("   ")

        state.submit()
        advanceUntilIdle()

        assertEquals("Motivo obligatorio", state.state.value.error)
        assertNull(repo.lastDirectAdjustment)
    }

    @Test
    fun submit_success_setsResult_andClearsQtyReason() = runTest(dispatcher) {
        withWarehouse(1)
        repo.directAdjustmentResult = FakeInventoryRepository.sampleDirectAdjustmentResult(
            adjustmentId = 99,
            quantityChange = 5,
        )
        val state = createState()
        resolveItem(state)
        state.setType(InventoryAdjustmentType.ADD)
        state.onQuantityChange("5")
        state.onReasonChange("Found stock")

        state.submit()
        assertTrue(state.state.value.submitting)
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.submitting)
        assertNull(ui.error)
        assertFalse(ui.queuedOffline)
        assertEquals(99, ui.lastResult?.adjustmentId)
        assertEquals("1", ui.quantityInput)
        assertEquals("", ui.reason)
        assertNotNull(ui.message)
        assertEquals(42, repo.lastDirectAdjustment?.itemId)
        assertEquals(7, repo.lastDirectAdjustment?.binId)
        assertEquals(1, repo.lastDirectAdjustment?.warehouseId)
        assertEquals(5, repo.lastDirectAdjustment?.quantity)
        assertEquals(InventoryAdjustmentType.ADD, repo.lastDirectAdjustment?.type)
    }

    @Test
    fun submit_networkError_enqueuesOutbox() = runTest(dispatcher) {
        withWarehouse(1)
        repo.directAdjustmentError = ApiError.network("offline")
        val state = createState()
        resolveItem(state)
        state.setType(InventoryAdjustmentType.REMOVE)
        state.onQuantityChange("2")
        state.onReasonChange("Damaged")

        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.submitting)
        assertTrue(ui.queuedOffline)
        assertNull(ui.error)
        assertNotNull(ui.message)
        val pending = outbox.listReady()
        assertTrue(pending.any { it.operation == OutboxOperation.CREATE_DIRECT_ADJUSTMENT })
        assertTrue(pending.any { it.feature == OutboxFeature.INVENTORY })
    }

    @Test
    fun submit_apiError_setsUserMessage_withoutOutbox() = runTest(dispatcher) {
        withWarehouse(1)
        repo.directAdjustmentError = ApiError(status = 400, message = "insufficient stock", code = "validation_error")
        val state = createState()
        resolveItem(state)
        state.onQuantityChange("9")
        state.onReasonChange("Remove")

        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.submitting)
        assertFalse(ui.queuedOffline)
        assertNotNull(ui.error)
        assertTrue(outbox.listReady().isEmpty())
    }

    @Test
    fun selectLocation_updatesBin() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        resolveItem(state)
        val loc = ItemStockLocation(
            binId = 99,
            binCode = "Z-99",
            quantityOnHand = 1.0,
            quantityAllocated = 0.0,
            quantityAvailable = 1.0,
        )
        state.selectLocation(loc)
        assertEquals(99, state.state.value.selectedBinId)
        assertEquals("Z-99", state.state.value.selectedBinCode)
    }

    @Test
    fun clear_resetsUiState() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        resolveItem(state)
        state.onReasonChange("x")
        state.clear()

        val ui = state.state.value
        assertEquals("", ui.scanInput)
        assertNull(ui.lookup)
        assertNull(ui.selectedBinId)
        assertEquals("1", ui.quantityInput)
        assertEquals("", ui.reason)
        assertNull(ui.error)
        assertFalse(ui.queuedOffline)
    }
}
