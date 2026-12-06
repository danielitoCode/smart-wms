package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
import com.tecnotactil.smartwms.infrastructure.api.toUserMessage
import com.tecnotactil.smartwms.infrastructure.warehouse.WarehouseContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InventoryLookupUiState(
    val query: String = "",
    val loading: Boolean = false,
    val result: ItemBarcodeLookup? = null,
    val error: String? = null,
)

/**
 * Floor inventory lookup: barcode → item + locations.
 * Read-only; no outbox.
 */
class InventoryLookupState(
    private val lookupBarcode: LookupBarcodeUseCase,
    private val warehouseContext: WarehouseContext,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(InventoryLookupUiState())
    val state: StateFlow<InventoryLookupUiState> = _state.asStateFlow()

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value, error = null) }
    }

    fun lookup() {
        val q = _state.value.query
        if (q.isBlank()) {
            _state.update { it.copy(error = "barcode is required") }
            return
        }
        if (_state.value.loading) return

        // Set loading synchronously so re-entrancy is ignored and UI/tests observe it
        // before the coroutine is scheduled on the test dispatcher.
        _state.update { it.copy(loading = true, error = null, result = null) }
        scope.launch {
            try {
                // Touch warehouse context so callers fail closed if no WH selected.
                warehouseContext.requireWarehouseId()
                val result = lookupBarcode.execute(q)
                _state.update { it.copy(loading = false, result = result) }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudo consultar el item"),
                    )
                }
            }
        }
    }

    fun clear() {
        _state.update { InventoryLookupUiState() }
    }
}
