package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountStatus
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.GetCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.SubmitCycleCountUseCase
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CycleCountStateTest {

    private val dispatcher = StandardTestDispatcher()
    private val testScope = TestScope(dispatcher)

    private val repo = FakeInventoryRepository()
    private val createUc = CreateCycleCountUseCase(repo)
    private val getUc = GetCycleCountUseCase(repo)
    private val submitUc = SubmitCycleCountUseCase(repo)
    private val lookupUc = LookupBarcodeUseCase(repo)
    private val preferences = InMemoryPreferencesStore()
    private val warehouseContext = WarehouseContext(preferences)
    private val outbox = InMemoryOutboxRepository()

    private fun createState(): CycleCountState =
        CycleCountState(
            createCycleCount = createUc,
            getCycleCount = getUc,
            submitCycleCount = submitUc,
            lookupBarcode = lookupUc,
            warehouseContext = warehouseContext,
            outbox = outbox,
            scope = testScope,
        )

    private suspend fun withWarehouse(id: Int = 1) {
        warehouseContext.syncFromUser(listOf(id))
    }

    private suspend fun loadSampleDetail(
        state: CycleCountState,
        lines: List<CycleCountLine> = listOf(
            CycleCountLine(
                countLineId = 100,
                itemId = 42,
                sku = "SKU-42",
                itemName = "Widget",
                upc = "012345678905",
                expectedQuantity = 10.0,
            ),
        ),
    ) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 10, lines = lines)
        state.onCountIdChange("10")
        state.load()
        // Helper is not a TestScope receiver; drive the shared test dispatcher explicitly.
        testScope.advanceUntilIdle()
    }

    @Test
    fun create_invalidBinId_setsError_withoutCallingRepository() = runTest(dispatcher) {
        val state = createState()
        state.onBinIdChange("0")

        state.create()
        advanceUntilIdle()

        val ui = state.state.value
        assertEquals("binId must be a positive integer", ui.error)
        assertFalse(ui.loading)
        assertNull(repo.lastCreateWarehouseId)
    }

    @Test
    fun create_withoutWarehouse_failsClosed() = runTest(dispatcher) {
        val state = createState()
        state.onBinIdChange("7")

        state.create()
        advanceUntilIdle()

        val ui = state.state.value
        assertNotNull(ui.error)
        assertFalse(ui.loading)
        assertNull(repo.lastCreateWarehouseId)
    }

    @Test
    fun create_success_setsCreated_andLoadsDetail() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        state.onBinIdChange("7")

        state.create()
        advanceUntilIdle()

        val ui = state.state.value
        assertNull(ui.error)
        assertFalse(ui.loading)
        assertTrue(ui.created.isNotEmpty())
        assertEquals(1, repo.lastCreateWarehouseId)
    }

    @Test
    fun load_invalidCountId_setsError() = runTest(dispatcher) {
        withWarehouse(1)
        val state = createState()
        state.onCountIdChange("0")

        state.load()
        advanceUntilIdle()

        assertNotNull(state.state.value.error)
        assertFalse(state.state.value.loading)
    }

    @Test
    fun load_success_prefillsCounts() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(
            countId = 10,
            lines = listOf(
                CycleCountLine(
                    countLineId = 100,
                    itemId = 42,
                    sku = "SKU-42",
                    itemName = "Widget",
                    expectedQuantity = 10.0,
                    countedQuantity = 3.0,
                ),
            ),
        )
        val state = createState()
        state.onCountIdChange("10")

        state.load()
        advanceUntilIdle()

        val ui = state.state.value
        assertNull(ui.error)
        assertNotNull(ui.detail)
        assertEquals("3", ui.countsByLineId[100])
    }

    @Test
    fun applyScan_withoutDetail_setsError() = runTest(dispatcher) {
        val state = createState()
        state.onScanInputChange("SKU-42")
        state.applyScan()
        assertNotNull(state.state.value.error)
    }

    @Test
    fun applyScan_blank_setsError() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        state.onScanInputChange("   ")
        state.applyScan()
        assertNotNull(state.state.value.error)
    }

    @Test
    fun applyScan_lookupFailure_setsError() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        repo.lookupError = ApiError(status = 404, message = "not found", code = "not_found")

        state.onScanInputChange("UNKNOWN")
        state.applyScan()
        advanceUntilIdle()

        assertNotNull(state.state.value.error)
        assertFalse(state.state.value.scanning)
    }

    @Test
    fun applyScan_skuMatch_incrementsAndClearsBuffer() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)

        state.onScanInputChange("sku-42")
        state.applyScan()

        val ui = state.state.value
        assertEquals("1", ui.countsByLineId[100])
        assertEquals(100, ui.lastScannedLineId)
        assertEquals("", ui.scanInput)
        assertNull(ui.error)
    }

    @Test
    fun applyScan_upcMatch_increments() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)

        state.onScanInputChange("012345678905")
        state.applyScan()

        assertEquals("1", state.state.value.countsByLineId[100])
    }

    @Test
    fun applyScan_missResolvesToUnexpected_andIncrements() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        repo.lookupResult = FakeInventoryRepository.sampleLookup(itemId = 99, sku = "OTHER")

        state.onScanInputChange("UNKNOWN")
        state.applyScan()
        advanceUntilIdle()

        val ui = state.state.value
        assertTrue(ui.unexpectedByItemId.containsKey(99))
        assertEquals(1, ui.unexpectedByItemId[99]!!.countedQuantity)
        assertNull(ui.error)

        state.onScanInputChange("UNKNOWN")
        state.applyScan()
        advanceUntilIdle()

        assertEquals(2, state.state.value.unexpectedByItemId[99]!!.countedQuantity)
    }

    @Test
    fun submit_includesUnexpectedLines() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        state.onCountedQuantityChange(100, "10")
        repo.lookupResult = FakeInventoryRepository.sampleLookup(itemId = 99, sku = "OTHER")
        state.onScanInputChange("OTHER")
        state.applyScan()
        advanceUntilIdle()

        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertNotNull(ui.submitResult)
        assertNull(ui.error)
    }

    @Test
    fun findLineByScan_matchesSkuAndUpc_caseInsensitive() {
        val lines = listOf(
            CycleCountLine(
                countLineId = 1,
                itemId = 1,
                sku = "AbC",
                itemName = "n",
                upc = "999",
                expectedQuantity = 1.0,
            ),
        )
        assertNotNull(CycleCountState.findLineByScan(lines, "abc"))
        assertNotNull(CycleCountState.findLineByScan(lines, "999"))
        assertNull(CycleCountState.findLineByScan(lines, "nope"))
    }

    @Test
    fun submit_withoutDetail_setsError() = runTest(dispatcher) {
        val state = createState()
        state.submit()
        advanceUntilIdle()
        assertNotNull(state.state.value.error)
    }

    @Test
    fun submit_invalidCountedQty_setsError_withoutCallingRepository() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        state.onCountedQuantityChange(100, "-1")

        state.submit()
        advanceUntilIdle()

        assertNotNull(state.state.value.error)
        assertFalse(state.state.value.submitting)
    }

    @Test
    fun submit_success_setsResult_andClearsDetail() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        state.onCountedQuantityChange(100, "10")

        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertNull(ui.error)
        assertFalse(ui.submitting)
        assertNotNull(ui.submitResult)
        assertNull(ui.detail)
    }

    @Test
    fun submit_networkError_enqueuesOutbox_andSetsQueuedOffline() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 10)
        repo.submitError = ApiError.network("offline")
        val state = createState()
        state.onCountIdChange("10")
        state.load()
        advanceUntilIdle()
        state.onCountedQuantityChange(100, "8")

        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertTrue(ui.queuedOffline)
        assertNull(ui.error)
        val pending = outbox.listReady()
        assertTrue(pending.any { it.operation == OutboxOperation.SUBMIT_CYCLE_COUNT })
        assertTrue(pending.any { it.feature == OutboxFeature.INVENTORY })
    }

    @Test
    fun submit_apiError_setsUserMessage() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 10)
        repo.submitError = ApiError(status = 400, message = "bad request", code = "validation_error")
        val state = createState()
        state.onCountIdChange("10")
        state.load()
        advanceUntilIdle()
        state.onCountedQuantityChange(100, "5")

        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.queuedOffline)
        assertNotNull(ui.error)
        assertFalse(ui.submitting)
    }

    @Test
    fun clear_resetsState() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        state.onCountedQuantityChange(100, "1")

        state.clear()

        val ui = state.state.value
        assertNull(ui.detail)
        assertTrue(ui.countsByLineId.isEmpty())
        assertEquals("", ui.scanInput)
    }

    @Test
    fun onCountedQuantityChange_updatesMap() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        state.onCountedQuantityChange(100, "99")
        assertEquals("99", state.state.value.countsByLineId[100])
    }
}
