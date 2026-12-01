package com.tecnotactil.smartwms.feature.warehouses.ui.state

import com.tecnotactil.smartwms.feature.warehouses.domain.entity.Warehouse
import com.tecnotactil.smartwms.feature.warehouses.domain.usecase.ListWarehousesUseCase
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

data class WarehousePickerUiState(
    val loading: Boolean = false,
    val warehouses: List<Warehouse> = emptyList(),
    val selectedId: Int? = null,
    val error: String? = null,
    val confirmed: Boolean = false,
)

class WarehousePickerState(
    private val listWarehouses: ListWarehousesUseCase,
    private val warehouseContext: WarehouseContext,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(
        WarehousePickerUiState(selectedId = warehouseContext.activeWarehouseId),
    )
    val state: StateFlow<WarehousePickerUiState> = _state.asStateFlow()

    fun load() {
        if (_state.value.loading) return
        scope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val all = listWarehouses.execute()
                val authorized = warehouseContext.state.value.authorizedIds
                val filtered =
                    if (authorized.isEmpty()) all
                    else all.filter { it.id in authorized }
                val selected =
                    WarehouseContext.resolveActiveWarehouseId(
                        authorizedIds = filtered.map { it.id },
                        preferredId = warehouseContext.activeWarehouseId,
                    )
                _state.update {
                    it.copy(
                        loading = false,
                        warehouses = filtered,
                        selectedId = selected,
                        // Auto-confirm when only one warehouse
                        confirmed = selected != null && filtered.size == 1,
                    )
                }
                if (selected != null && filtered.size == 1) {
                    warehouseContext.setActiveWarehouseId(selected)
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudieron cargar almacenes"),
                    )
                }
            }
        }
    }

    fun select(warehouseId: Int) {
        _state.update { it.copy(selectedId = warehouseId, error = null) }
    }

    fun confirm() {
        val id = _state.value.selectedId
        if (id == null || id <= 0) {
            _state.update { it.copy(error = "Selecciona un almacén") }
            return
        }
        scope.launch {
            try {
                warehouseContext.setActiveWarehouseId(id)
                _state.update { it.copy(confirmed = true, error = null) }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(error = toUserMessage(e, "Almacén no autorizado"))
                }
            }
        }
    }
}
