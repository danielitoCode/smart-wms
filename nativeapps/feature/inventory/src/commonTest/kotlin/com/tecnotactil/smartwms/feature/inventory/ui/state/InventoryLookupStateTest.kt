package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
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
class InventoryLookupStateTest {

    private val dispatcher = StandardTestDispatcher()
    private val testScope = TestScope(dispatcher)

    private val repo = FakeInventoryRepository()
    private val lookupUseCase = LookupBarcodeUseCase(repo)
    private val preferences = InMemoryPreferencesStore()
    private val warehouseContext = WarehouseContext(preferences)

    private fun createState(): InventoryLookupState =
        InventoryLookupState(
            lookupBarcode = lookupUseCase,
            warehouseContext = warehouseContext,
            scope = testScope,
        )

    private suspend fun withWarehouse(id: Int = 1) {
        warehouseContext.syncFromUser(listOf(id))
    }

    @Test
    fun onQueryChange_updatesQuery_andClearsError() = runTest(dispatcher) {
        val state = createState()
        state.onQueryChange("SKU-1")
        state.lookup()
        advanceUntilIdle()

        state.onQueryChange("SKU-2")

        val ui = state.state.value
        assertEquals("SKU-2", ui.query)
        assertNull(ui.error)
    }

    @Test
    fun lookup_blankQuery_setsError_withoutCallingRepository() = runTest(dispatcher) {
        val state = createState()
        state.onQueryChange("   ")

        state.lookup()
        advanceUntilIdle()

        val ui = state.state.value
        assertEquals("barcode is required", ui.error)
        assertFalse(ui.loading)
        assertNull(ui.result)
        assertNull(repo.lastLookupBarcode)
    }

    @Test
    fun lookup_withoutWarehouse_failsClosed() = runTest(dispatcher) {
        val state = createState()
        state.onQueryChange("ABC")

        state.lookup()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertNull(ui.result)
        assertNotNull(ui.error)
        assertTrue(
            ui.error!!.contains("warehouse", ignoreCase = true) ||
                ui.error!!.contains("No se pudo consultar", ignoreCase = true),
        )
        assertNull(repo.lastLookupBarcode)
    }

    @Test
    fun lookup_success_setsResult_andClearsLoading() = runTest(dispatcher) {
        withWarehouse(1)
        val expected = FakeInventoryRepository.sampleLookup(itemId = 77, sku = "OK-77")
        repo.lookupResult = expected

        val state = createState()
        state.onQueryChange("OK-77")

        state.lookup()
        assertTrue(state.state.value.loading)

        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertNull(ui.error)
        assertEquals(expected, ui.result)
        assertEquals("OK-77", repo.lastLookupBarcode)
    }

    @Test
    fun lookup_useCaseFailure_mapsToUserMessage() = runTest(dispatcher) {
        withWarehouse(1)
        repo.lookupError = ApiError.network("offline")

        val state = createState()
        state.onQueryChange("SKU-X")

        state.lookup()
        advanceUntilIdle()

        val ui = state.state.value
        assertFalse(ui.loading)
        assertNull(ui.result)
        assertNotNull(ui.error)
        assertTrue(
            ui.error!!.contains("red", ignoreCase = true) ||
                ui.error!!.contains("conexi", ignoreCase = true) ||
                ui.error!!.contains("offline", ignoreCase = true),
        )
        assertEquals("SKU-X", repo.lastLookupBarcode)
    }

    @Test
    fun lookup_whileLoading_isIgnored() = runTest(dispatcher) {
        withWarehouse(1)
        repo.lookupResult = FakeInventoryRepository.sampleLookup()

        val state = createState()
        state.onQueryChange("FIRST")

        state.lookup()
        assertTrue(state.state.value.loading)

        state.onQueryChange("SECOND")
        state.lookup()

        advanceUntilIdle()

        assertEquals("FIRST", repo.lastLookupBarcode)
        assertNotNull(state.state.value.result)
        assertFalse(state.state.value.loading)
    }

    @Test
    fun clear_resetsUiState() = runTest(dispatcher) {
        withWarehouse(1)
        repo.lookupResult = FakeInventoryRepository.sampleLookup()

        val state = createState()
        state.onQueryChange("KEEP")
        state.lookup()
        advanceUntilIdle()
        assertNotNull(state.state.value.result)

        state.clear()

        val ui = state.state.value
        assertEquals("", ui.query)
        assertFalse(ui.loading)
        assertNull(ui.result)
        assertNull(ui.error)
    }
}
