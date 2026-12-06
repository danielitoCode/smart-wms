package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.data.dto.DirectAdjustmentRequestDto
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentInput
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentType
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemStockLocation
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateDirectAdjustmentUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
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

data class DirectAdjustmentUiState(
    val scanInput: String = "",
    val lookingUp: Boolean = false,
    val lookup: ItemBarcodeLookup? = null,
    val selectedBinId: Int? = null,
    val selectedBinCode: String? = null,
    val type: InventoryAdjustmentType = InventoryAdjustmentType.ADD,
    val quantityInput: String = "1",
    val reason: String = "",
    val submitting: Boolean = false,
    val lastResult: DirectAdjustmentResult? = null,
    val message: String? = null,
    val error: String? = null,
    val queuedOffline: Boolean = false,
)

/**
 * Floor direct stock correction: scan item → pick bin → ADD/REMOVE + qty + reason → submit.
 * On network failure enqueues [OutboxOperation.CREATE_DIRECT_ADJUSTMENT].
 */
class DirectAdjustmentState(
    private val lookupBarcode: LookupBarcodeUseCase,
    private val createDirectAdjustment: CreateDirectAdjustmentUseCase,
    private val warehouseContext: WarehouseContext,
    private val outbox: OutboxRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(DirectAdjustmentUiState())
    val state: StateFlow<DirectAdjustmentUiState> = _state.asStateFlow()

    fun onScanInputChange(value: String) {
        _state.update { it.copy(scanInput = value, error = null) }
    }

    fun onQuantityChange(value: String) {
        _state.update { it.copy(quantityInput = value.filter { ch -> ch.isDigit() }, error = null) }
    }

    fun onReasonChange(value: String) {
        _state.update { it.copy(reason = value, error = null) }
    }

    fun setType(type: InventoryAdjustmentType) {
        _state.update { it.copy(type = type, error = null) }
    }

    fun selectLocation(location: ItemStockLocation) {
        _state.update {
            it.copy(
                selectedBinId = location.binId,
                selectedBinCode = location.binCode,
                error = null,
            )
        }
    }

    fun lookup() {
        val code = _state.value.scanInput.trim()
        if (code.isEmpty()) {
            _state.update { it.copy(error = "Escanea o introduce SKU/UPC") }
            return
        }
        if (_state.value.lookingUp || _state.value.submitting) return

        // Synchronous flag so re-entrancy is ignored and tests observe lookingUp immediately.
        _state.update {
            it.copy(
                lookingUp = true,
                error = null,
                message = null,
                lookup = null,
                selectedBinId = null,
                selectedBinCode = null,
                lastResult = null,
                queuedOffline = false,
            )
        }
        scope.launch {
            try {
                warehouseContext.requireWarehouseId()
                val result = lookupBarcode.execute(code)
                val auto = result.locations.singleOrNull()
                _state.update {
                    it.copy(
                        lookingUp = false,
                        lookup = result,
                        selectedBinId = auto?.binId,
                        selectedBinCode = auto?.binCode,
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        lookingUp = false,
                        error = toUserMessage(e, "No se pudo resolver el código"),
                    )
                }
            }
        }
    }

    fun submit() {
        val ui = _state.value
        if (ui.submitting || ui.lookingUp) return
        val lookup = ui.lookup
        val binId = ui.selectedBinId
        if (lookup == null) {
            _state.update { it.copy(error = "Resuelve un item antes de ajustar") }
            return
        }
        if (binId == null || binId <= 0) {
            _state.update { it.copy(error = "Selecciona un bin") }
            return
        }
        val qty = ui.quantityInput.toIntOrNull() ?: 0
        if (qty <= 0) {
            _state.update { it.copy(error = "Cantidad debe ser mayor que 0") }
            return
        }
        val reason = ui.reason.trim()
        if (reason.isEmpty()) {
            _state.update { it.copy(error = "Motivo obligatorio") }
            return
        }

        // Synchronous flag for re-entrancy + immediate UI feedback.
        _state.update {
            it.copy(submitting = true, error = null, message = null, queuedOffline = false)
        }
        scope.launch {
            try {
                val warehouseId = warehouseContext.requireWarehouseId()
                val input = DirectAdjustmentInput(
                    itemId = lookup.itemId,
                    binId = binId,
                    warehouseId = warehouseId,
                    type = ui.type,
                    quantity = qty,
                    reason = reason,
                )
                val result = createDirectAdjustment.execute(input)
                _state.update {
                    it.copy(
                        submitting = false,
                        lastResult = result,
                        message = "Ajuste #${result.adjustmentId} · Δ ${result.quantityChange} · ${result.status}",
                        quantityInput = "1",
                        reason = "",
                    )
                }
            } catch (e: Throwable) {
                if (e is ApiError && e.isNetwork) {
                    val warehouseId = warehouseContext.activeWarehouseId
                    val payload = json.encodeToString(
                        DirectAdjustmentRequestDto(
                            itemId = lookup.itemId,
                            binId = binId,
                            warehouseId = warehouseId ?: 0,
                            adjustmentType = when (ui.type) {
                                InventoryAdjustmentType.ADD -> "ADD"
                                InventoryAdjustmentType.REMOVE -> "REMOVE"
                            },
                            quantity = qty,
                            reason = reason,
                        ),
                    )
                    outbox.enqueue(
                        feature = OutboxFeature.INVENTORY,
                        operation = OutboxOperation.CREATE_DIRECT_ADJUSTMENT,
                        payloadJson = payload,
                        warehouseId = warehouseId,
                    )
                    _state.update {
                        it.copy(
                            submitting = false,
                            queuedOffline = true,
                            message = "Sin red · ajuste encolado para sync",
                            error = null,
                            quantityInput = "1",
                            reason = "",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            submitting = false,
                            error = toUserMessage(e, "No se pudo aplicar el ajuste"),
                        )
                    }
                }
            }
        }
    }

    fun clear() {
        _state.update { DirectAdjustmentUiState() }
    }
}
