package com.tecnotactil.smartwms.feature.putaway.ui.state

import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PendingPutawayItem
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PutawaySuggestion
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ConfirmPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ListPendingPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.SuggestPutawayUseCase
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

data class PutawayUiState(
    val loading: Boolean = false,
    val confirming: Boolean = false,
    val items: List<PendingPutawayItem> = emptyList(),
    val selected: PendingPutawayItem? = null,
    val suggestion: PutawaySuggestion? = null,
    val toBinIdText: String = "",
    val qtyText: String = "",
    val error: String? = null,
    val successMessage: String? = null,
)

class PutawayState(
    private val listPending: ListPendingPutawayUseCase,
    private val suggest: SuggestPutawayUseCase,
    private val confirm: ConfirmPutawayUseCase,
    private val warehouseContext: WarehouseContext,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(PutawayUiState())
    val state: StateFlow<PutawayUiState> = _state.asStateFlow()

    fun load() {
        if (_state.value.loading) return
        scope.launch {
            _state.update { it.copy(loading = true, error = null, successMessage = null) }
            try {
                val warehouseId = warehouseContext.requireWarehouseId()
                val items = listPending.execute(warehouseId)
                _state.update {
                    it.copy(loading = false, items = items, selected = null, suggestion = null)
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudo cargar putaway pendiente"),
                    )
                }
            }
        }
    }

    fun select(item: PendingPutawayItem) {
        _state.update {
            it.copy(
                selected = item,
                qtyText = item.quantity.toString().trimEnd('0').trimEnd('.'),
                toBinIdText = "",
                suggestion = null,
                error = null,
                successMessage = null,
            )
        }
        scope.launch {
            try {
                val s = suggest.execute(item.itemId)
                val preferred = s.preferredBin?.binId ?: s.suggestedBin?.binId
                _state.update {
                    it.copy(
                        suggestion = s,
                        toBinIdText = preferred?.toString() ?: it.toBinIdText,
                    )
                }
            } catch (_: Throwable) {
                // suggestion is optional for floor flow
            }
        }
    }

    fun onToBinChange(value: String) {
        _state.update { it.copy(toBinIdText = value.filter { ch -> ch.isDigit() }, error = null) }
    }

    fun onQtyChange(value: String) {
        _state.update {
            it.copy(qtyText = value.filter { ch -> ch.isDigit() || ch == '.' }, error = null)
        }
    }

    fun confirmSelected() {
        val s = _state.value
        val item = s.selected ?: return
        if (s.confirming) return
        val toBinId = s.toBinIdText.toIntOrNull()
        val qty = s.qtyText.toDoubleOrNull()
        if (toBinId == null || toBinId <= 0) {
            _state.update { it.copy(error = "toBinId must be a positive integer") }
            return
        }
        if (qty == null || qty <= 0) {
            _state.update { it.copy(error = "quantity must be greater than 0") }
            return
        }
        scope.launch {
            _state.update { it.copy(confirming = true, error = null, successMessage = null) }
            try {
                val result = confirm.execute(
                    ConfirmPutawayInput(
                        itemId = item.itemId,
                        fromBinId = item.binId,
                        toBinId = toBinId,
                        quantity = qty,
                        lotNumber = item.lotNumber,
                    ),
                )
                _state.update {
                    it.copy(
                        confirming = false,
                        successMessage = "${result.message}: ${result.item} " +
                            "${result.fromBin} → ${result.toBin} qty ${result.quantity}",
                        selected = null,
                        suggestion = null,
                    )
                }
                load()
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        confirming = false,
                        error = toUserMessage(e, "No se pudo confirmar putaway"),
                    )
                }
            }
        }
    }
}
