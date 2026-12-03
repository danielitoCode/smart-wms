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
        advanceUntilIdle()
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
        assertFalse(ui.loading)
        assertTrue(ui.created.isEmpty())
        assertNotNull(ui.error)
        assertNull(repo.lastCreateWarehouseId)
    }

    @Test
    fun create_success_setsCreated_andLoadsDetail() = runTest(dispatcher) {
        withWarehouse(1)
        repo.createResult = listOf(FakeInventoryRepository.sampleSummary(countId = 55, binId = 7))
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 55)

        val state = createState()
        state.onBinIdChange("7")

        state.create()
        assertTrue(state.state.value.loading)

        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertNull(ui.error)
        assertEquals(1, ui.created.size)
        assertEquals(55, ui.created.first().countId)
        assertEquals("55", ui.countIdInput)
        assertNotNull(ui.detail)
        assertEquals(55, ui.detail!!.countId)
        assertEquals(1, repo.lastCreateWarehouseId)
        assertEquals(listOf(7), repo.lastCreateBinIds)
        assertEquals(55, repo.lastGetCycleCountId)
    }

    @Test
    fun load_invalidCountId_setsError() = runTest(dispatcher) {
        val state = createState()
        state.onCountIdChange("abc")

        state.load()
        advanceUntilIdle()

        assertEquals("countId must be a positive integer", state.state.value.error)
        assertNull(repo.lastGetCycleCountId)
    }

    @Test
    fun load_success_prefillsCounts() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(
            countId = 10,
            lines = listOf(
                FakeInventoryRepository.sampleDetail().lines.first().copy(
                    countLineId = 100,
                    countedQuantity = 3.0,
                ),
            ),
        )

        val state = createState()
        state.onCountIdChange("10")

        state.load()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertNull(ui.error)
        assertNotNull(ui.detail)
        assertEquals("3", ui.countsByLineId[100])
    }

    @Test
    fun applyScan_withoutDetail_setsError() = runTest(dispatcher) {
        val state = createState()
        state.onScanInputChange("SKU-42")
        state.applyScan()

        assertEquals("Load a cycle count first", state.state.value.error)
    }

    @Test
    fun applyScan_blank_setsError() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)

        state.onScanInputChange("   ")
        state.applyScan()

        assertEquals("Scan a SKU or UPC", state.state.value.error)
    }

    @Test
    fun applyScan_lookupFailure_setsError() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        repo.lookupError = ApiError(status = 404, message = "not found", code = "not_found")

        state.onScanInputChange("UNKNOWN")
        state.applyScan()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.scanning)
        assertNotNull(ui.error)
        assertTrue(ui.unexpectedByItemId.isEmpty())
        assertEquals("UNKNOWN", repo.lastLookupBarcode)
    }

    @Test
    fun applyScan_skuMatch_incrementsAndClearsBuffer() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)

        state.onScanInputChange("sku-42")
        state.applyScan()

        val ui = state.state.value
        assertEquals("1", ui.countsByLineId[100])
        assertEquals("", ui.scanInput)
        assertEquals(100, ui.lastScannedLineId)
        assertNull(ui.error)
        assertTrue(ui.message!!.contains("+1"))

        state.onScanInputChange("SKU-42")
        state.applyScan()
        assertEquals("2", state.state.value.countsByLineId[100])
    }

    @Test
    fun applyScan_upcMatch_increments() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)

        state.onScanInputChange("012345678905")
        state.applyScan()

        val ui = state.state.value
        assertEquals("1", ui.countsByLineId[100])
        assertEquals(100, ui.lastScannedLineId)
    }

    @Test
    fun applyScan_missResolvesToUnexpected_andIncrements() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        repo.lookupResult = FakeInventoryRepository.sampleLookup(
            itemId = 99,
            sku = "NEW-99",
            itemName = "Extra",
        )

        state.onScanInputChange("NEW-99")
        state.applyScan()
        advanceUntilIdle()

        var ui = state.state.value
        assertFalse(ui.scanning)
        assertNull(ui.error)
        assertEquals(1, ui.unexpectedByItemId.size)
        assertEquals(1, ui.unexpectedByItemId[99]?.countedQuantity)
        assertEquals(99, ui.lastScannedUnexpectedItemId)
        assertEquals("NEW-99", repo.lastLookupBarcode)

        // Second scan of same unexpected SKU increments offline without another lookup preference
        state.onScanInputChange("NEW-99")
        state.applyScan()
        advanceUntilIdle()

        ui = state.state.value
        assertEquals(2, ui.unexpectedByItemId[99]?.countedQuantity)
    }

    @Test
    fun submit_includesUnexpectedLines() = runTest(dispatcher) {
        val state = createState()
        loadSampleDetail(state)
        repo.lookupResult = FakeInventoryRepository.sampleLookup(itemId = 77, sku = "U-77")

        state.onCountedQuantityChange(100, "10")
        state.onScanInputChange("U-77")
        state.applyScan()
        advanceUntilIdle()

        state.submit()
        advanceUntilIdle()

        val lines = repo.lastSubmitLines
        assertNotNull(lines)
        assertEquals(2, lines!!.size)
        assertIs<CycleCountSubmitLine.Expected>(lines[0])
        val unexpected = lines[1] as CycleCountSubmitLine.Unexpected
        assertEquals(77, unexpected.itemId)
        assertEquals(1, unexpected.countedQuantity)
    }

    @Test
    fun findLineByScan_matchesSkuAndUpc_caseInsensitive() {
        val lines = listOf(
            CycleCountLine(
                countLineId = 1,
                itemId = 1,
                sku = "ABC",
                itemName = "A",
                upc = "111",
                expectedQuantity = 1.0,
            ),
        )
        assertEquals(1, CycleCountState.findLineByScan(lines, "abc")?.countLineId)
        assertEquals(1, CycleCountState.findLineByScan(lines, "111")?.countLineId)
        assertNull(CycleCountState.findLineByScan(lines, "zzz"))
    }

    @Test
    fun submit_withoutDetail_setsError() = runTest(dispatcher) {
        val state = createState()

        state.submit()
        advanceUntilIdle()

        assertEquals("Load a cycle count first", state.state.value.error)
        assertNull(repo.lastSubmitCountId)
    }

    @Test
    fun submit_invalidCountedQty_setsError_withoutCallingRepository() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 10)

        val state = createState()
        state.onCountIdChange("10")
        state.load()
        advanceUntilIdle()

        state.onCountedQuantityChange(100, "-1")
        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertNotNull(ui.error)
        assertTrue(ui.error!!.contains("Invalid counted qty"))
        assertNull(repo.lastSubmitCountId)
        assertFalse(ui.submitting)
    }

    @Test
    fun submit_success_setsResult_andClearsDetail() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 10)
        repo.submitResult = FakeInventoryRepository.sampleSubmitResult(
            countId = 10,
            status = CycleCountStatus.COMPLETED,
        )

        val state = createState()
        state.onCountIdChange("10")
        state.load()
        advanceUntilIdle()

        state.onCountedQuantityChange(100, "10")
        state.submit()
        assertTrue(state.state.value.submitting)

        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.submitting)
        assertNull(ui.error)
        assertNull(ui.detail)
        assertNotNull(ui.submitResult)
        assertEquals(10, ui.submitResult!!.countId)
        assertEquals(10, repo.lastSubmitCountId)
        val lines = repo.lastSubmitLines
        assertNotNull(lines)
        assertEquals(1, lines!!.size)
        val expected = lines.first() as CycleCountSubmitLine.Expected
        assertEquals(100, expected.countLineId)
        assertEquals(10, expected.countedQuantity)
        assertFalse(ui.queuedOffline)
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
        assertFalse(ui.submitting)
        assertNull(ui.error)
        assertTrue(ui.queuedOffline)
        assertNotNull(ui.message)
        assertTrue(ui.message!!.contains("encolado", ignoreCase = true))
        assertNull(ui.detail)

        val pending = outbox.listReady()
        assertEquals(1, pending.size)
        val entry = pending.first()
        assertEquals(OutboxFeature.INVENTORY, entry.feature)
        assertEquals(OutboxOperation.SUBMIT_CYCLE_COUNT, entry.operation)
        assertEquals(1, entry.warehouseId)
        assertTrue(entry.payloadJson.contains("\"count_id\":10") || entry.payloadJson.contains("\"count_id\": 10"))
        assertTrue(entry.payloadJson.contains("100"))
        assertTrue(entry.payloadJson.contains("8"))
    }

    @Test
    fun submit_nonNetworkError_setsError_withoutEnqueue() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 10)
        repo.submitError = ApiError(status = 409, message = "Already submitted", code = "conflict")

        val state = createState()
        state.onCountIdChange("10")
        state.load()
        advanceUntilIdle()

        state.onCountedQuantityChange(100, "5")
        state.submit()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.submitting)
        assertFalse(ui.queuedOffline)
        assertNotNull(ui.error)
        assertTrue(
            ui.error!!.contains("Already submitted", ignoreCase = true) ||
                ui.error!!.contains("No se pudo enviar", ignoreCase = true),
        )
        assertTrue(outbox.listReady().isEmpty())
    }

    @Test
    fun submit_whileSubmitting_isIgnored() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 10)

        val state = createState()
        state.onCountIdChange("10")
        state.load()
        advanceUntilIdle()

        state.onCountedQuantityChange(100, "1")
        state.submit()
        assertTrue(state.state.value.submitting)

        state.onCountedQuantityChange(100, "99")
        state.submit()

        advanceUntilIdle()

        val lines = repo.lastSubmitLines
        assertNotNull(lines)
        val expected = lines!!.first() as CycleCountSubmitLine.Expected
        assertEquals(1, expected.countedQuantity)
    }

    @Test
    fun clear_resetsUiState() = runTest(dispatcher) {
        withWarehouse(1)
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(countId = 10)

        val state = createState()
        state.onBinIdChange("7")
        state.onCountIdChange("10")
        state.load()
        advanceUntilIdle()
        assertNotNull(state.state.value.detail)
        state.onScanInputChange("SKU-42")
        state.applyScan()

        state.clear()

        val ui = state.state.value
        assertEquals("", ui.binIdInput)
        assertEquals("", ui.countIdInput)
        assertEquals("", ui.scanInput)
        assertTrue(ui.countsByLineId.isEmpty())
        assertTrue(ui.unexpectedByItemId.isEmpty())
        assertNull(ui.lastScannedLineId)
        assertNull(ui.lastScannedUnexpectedItemId)
        assertFalse(ui.loading)
        assertFalse(ui.submitting)
        assertTrue(ui.created.isEmpty())
        assertNull(ui.detail)
        assertNull(ui.submitResult)
        assertNull(ui.error)
        assertNull(ui.message)
        assertFalse(ui.queuedOffline)
    }
}
