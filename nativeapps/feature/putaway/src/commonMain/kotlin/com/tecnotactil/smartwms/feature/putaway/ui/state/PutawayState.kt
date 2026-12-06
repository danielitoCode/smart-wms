package com.tecnotactil.smartwms.feature.putaway.ui.state

import com.tecnotactil.smartwms.feature.putaway.data.dto.ConfirmPutawayRequestDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.UpdatePreferredRequestDto
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PendingPutawayItem
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PutawaySuggestion
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredInput
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ConfirmPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ListPendingPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.SuggestPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.UpdatePreferredBinUseCase
import com.tecnotactil.smartwms.infrastructure.api.ApiError
import com.tecnotactil.smartwms.infrastructure.api.toUserMessage
import com.tecnotactil.smartwms.infrastructure.db.OutboxFeature
import com.tecnotactil.smartwms.infrastructure.db.OutboxOperation
import com.tecnotactil.smartwms.infrastructure.db.OutboxRepository
import com.tecnotactil.smartwms.infrastructure.warehouse.WarehouseContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class PutawayUiState(
    val loading: Boolean = false,
    val confirming: Boolean = false,
    val updatingPreferred: Boolean = false,
    val items: List<PendingPutawayItem> = emptyList(),
    val selected: PendingPutawayItem? = null,
    val suggestion: PutawaySuggestion? = null,
    val toBinIdText: String = "",
    val qtyText: String = "",
    val error: String? = null,
    val successMessage: String? = null,
    val queuedOffline: Boolean = false,
)

class PutawayState(
    private val listPending: ListPendingPutawayUseCase,
    private val suggest: SuggestPutawayUseCase,
    private val confirm: ConfirmPutawayUseCase,
    private val updatePreferred: UpdatePreferredBinUseCase,
    private val warehouseContext: WarehouseContext,
    private val outbox: OutboxRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(PutawayUiState())
    val state: StateFlow<PutawayUiState> = _state.asStateFlow()

    fun load() {
        if (_state.value.loading) return
        scope.launch {
            _state.update {
                it.copy(loading = true, error = null, successMessage = null, queuedOffline = false)
            }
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
                queuedOffline = false,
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

    /** Sets the current to-bin as primary preferred for the selected item. */
    fun setPreferredFromDestination() {
        val s = _state.value
        val item = s.selected ?: return
        if (s.updatingPreferred || s.confirming) return
        val binId = s.toBinIdText.toIntOrNull()
        if (binId == null || binId <= 0) {
            _state.update { it.copy(error = "toBinId must be a positive integer") }
            return
        }
        val input = UpdatePreferredInput(
            itemId = item.itemId,
            binId = binId,
            setAsPrimary = true,
        )
        scope.launch {
            _state.update {
                it.copy(
                    updatingPreferred = true,
                    error = null,
                    successMessage = null,
                    queuedOffline = false,
                )
            }
            try {
                warehouseContext.requireWarehouseId()
                val result = updatePreferred.execute(input)
                _state.update {
                    it.copy(
                        updatingPreferred = false,
                        successMessage = result.message,
                    )
                }
                // Refresh suggestion so preferred reflects the new primary.
                try {
                    val suggestion = suggest.execute(item.itemId)
                    _state.update { it.copy(suggestion = suggestion) }
                } catch (_: Throwable) {
                }
            } catch (e: Throwable) {
                if (e is ApiError && e.isNetwork) {
                    val payload = json.encodeToString(
                        UpdatePreferredRequestDto(
                            itemId = input.itemId,
                            binId = input.binId,
                            setAsPrimary = input.setAsPrimary,
                        ),
                    )
                    outbox.enqueue(
                        feature = OutboxFeature.PUTAWAY,
                        operation = OutboxOperation.UPDATE_PREFERRED,
                        payloadJson = payload,
                        warehouseId = warehouseContext.activeWarehouseId,
                    )
                    _state.update {
                        it.copy(
                            updatingPreferred = false,
                            queuedOffline = true,
                            successMessage = "Sin red · preferred bin encolado para sync",
                            error = null,
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            updatingPreferred = false,
                            error = toUserMessage(e, "No se pudo actualizar preferred bin"),
                        )
                    }
                }
            }
        }
    }

    fun confirmSelected() {
        val s = _state.value
        val item = s.selected ?: return
        if (s.confirming || s.updatingPreferred) return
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
        val input = ConfirmPutawayInput(
            itemId = item.itemId,
            fromBinId = item.binId,
            toBinId = toBinId,
            quantity = qty,
            lotNumber = item.lotNumber,
        )
        scope.launch {
            _state.update {
                it.copy(confirming = true, error = null, successMessage = null, queuedOffline = false)
            }
            try {
                val result = confirm.execute(input)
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
                if (e is ApiError && e.isNetwork) {
                    val payload = json.encodeToString(
                        ConfirmPutawayRequestDto(
                            itemId = input.itemId,
                            fromBinId = input.fromBinId,
                            toBinId = input.toBinId,
                            quantity = input.quantity,
                            lotNumber = input.lotNumber,
                        ),
                    )
                    outbox.enqueue(
                        feature = OutboxFeature.PUTAWAY,
                        operation = OutboxOperation.CONFIRM_PUTAWAY,
                        payloadJson = payload,
                        warehouseId = warehouseContext.activeWarehouseId,
                    )
                    _state.update {
                        it.copy(
                            confirming = false,
                            queuedOffline = true,
                            successMessage = "Sin red · putaway encolado para sync",
                            error = null,
                            selected = null,
                            suggestion = null,
                        )
                    }
                } else {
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
}
