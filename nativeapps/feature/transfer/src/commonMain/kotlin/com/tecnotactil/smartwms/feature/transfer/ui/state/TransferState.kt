package com.tecnotactil.smartwms.feature.transfer.ui.state

import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemStockLocation
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBinUseCase
import com.tecnotactil.smartwms.feature.transfer.data.dto.MoveRequestDto
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferInput
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferResult
import com.tecnotactil.smartwms.feature.transfer.domain.usecase.MoveInventoryUseCase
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

data class TransferUiState(
    val scanInput: String = "",
    val lookingUp: Boolean = false,
    val lookup: ItemBarcodeLookup? = null,
    val fromBinId: Int? = null,
    val fromBinCode: String? = null,
    /** Free text: bin code, barcode, or numeric id. */
    val toBinScan: String = "",
    val lookingUpDest: Boolean = false,
    val toBinId: Int? = null,
    val toBinCode: String? = null,
    val quantityInput: String = "1",
    val reason: String = "",
    val lotNumber: String = "",
    val submitting: Boolean = false,
    val lastResult: BinTransferResult? = null,
    val message: String? = null,
    val error: String? = null,
    val queuedOffline: Boolean = false,
)

/**
 * Floor bin-to-bin move: scan item → source location → dest bin (code/barcode) → qty → move.
 * Network failure enqueues [OutboxOperation.MOVE_BIN].
 */
class TransferState(
    private val lookupBarcode: LookupBarcodeUseCase,
    private val lookupBin: LookupBinUseCase,
    private val moveInventory: MoveInventoryUseCase,
    private val warehouseContext: WarehouseContext,
    private val outbox: OutboxRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(TransferUiState())
    val state: StateFlow<TransferUiState> = _state.asStateFlow()

    fun onScanInputChange(value: String) {
        _state.update { it.copy(scanInput = value, error = null) }
    }

    fun onToBinScanChange(value: String) {
        _state.update {
            it.copy(
                toBinScan = value,
                toBinId = null,
                toBinCode = null,
                error = null,
            )
        }
    }

    fun onQuantityChange(value: String) {
        _state.update { it.copy(quantityInput = value.filter { ch -> ch.isDigit() }, error = null) }
    }

    fun onReasonChange(value: String) {
        _state.update { it.copy(reason = value, error = null) }
    }

    fun onLotNumberChange(value: String) {
        _state.update { it.copy(lotNumber = value, error = null) }
    }

    fun selectFromLocation(location: ItemStockLocation) {
        _state.update {
            it.copy(
                fromBinId = location.binId,
                fromBinCode = location.binCode,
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
        if (_state.value.lookingUp || _state.value.lookingUpDest || _state.value.submitting) return

        _state.update {
            it.copy(
                lookingUp = true,
                error = null,
                message = null,
                lookup = null,
                fromBinId = null,
                fromBinCode = null,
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
                        fromBinId = auto?.binId,
                        fromBinCode = auto?.binCode,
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

    fun lookupDestBin() {
        val code = _state.value.toBinScan.trim()
        if (code.isEmpty()) {
            _state.update { it.copy(error = "Escanea o introduce bin destino") }
            return
        }
        if (_state.value.lookingUpDest || _state.value.lookingUp || _state.value.submitting) return

        // Pure numeric input: treat as bin id without network (offline / known id).
        code.toIntOrNull()?.takeIf { it > 0 }?.let { id ->
            _state.update {
                it.copy(
                    toBinId = id,
                    toBinCode = "#$id",
                    error = null,
                    message = null,
                )
            }
            return
        }

        _state.update {
            it.copy(
                lookingUpDest = true,
                error = null,
                message = null,
                toBinId = null,
                toBinCode = null,
            )
        }
        scope.launch {
            try {
                warehouseContext.requireWarehouseId()
                val bin = lookupBin.execute(code)
                _state.update {
                    it.copy(
                        lookingUpDest = false,
                        toBinId = bin.binId,
                        toBinCode = bin.binCode,
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        lookingUpDest = false,
                        error = toUserMessage(e, "No se pudo resolver el bin destino"),
                    )
                }
            }
        }
    }

    fun submit() {
        val ui = _state.value
        if (ui.submitting || ui.lookingUp || ui.lookingUpDest) return
        val lookup = ui.lookup
        val fromBinId = ui.fromBinId
        if (lookup == null) {
            _state.update { it.copy(error = "Resuelve un item antes de mover") }
            return
        }
        if (fromBinId == null || fromBinId <= 0) {
            _state.update { it.copy(error = "Selecciona bin origen") }
            return
        }
        val toBinId = ui.toBinId
        if (toBinId == null || toBinId <= 0) {
            _state.update { it.copy(error = "Resuelve bin destino (código o id)") }
            return
        }
        if (toBinId == fromBinId) {
            _state.update { it.copy(error = "Origen y destino deben ser distintos") }
            return
        }
        val qty = ui.quantityInput.toIntOrNull() ?: 0
        if (qty <= 0) {
            _state.update { it.copy(error = "Cantidad debe ser mayor que 0") }
            return
        }

        val reason = ui.reason.trim().takeIf { it.isNotEmpty() }
        val lot = ui.lotNumber.trim().takeIf { it.isNotEmpty() }

        _state.update {
            it.copy(submitting = true, error = null, message = null, queuedOffline = false)
        }
        scope.launch {
            try {
                warehouseContext.requireWarehouseId()
                val input = BinTransferInput(
                    itemId = lookup.itemId,
                    fromBinId = fromBinId,
                    toBinId = toBinId,
                    quantity = qty,
                    reason = reason,
                    lotNumber = lot,
                )
                val result = moveInventory.execute(input)
                _state.update {
                    it.copy(
                        submitting = false,
                        lastResult = result,
                        message = "Transfer #${result.transferId} · ${result.quantityMoved} u · " +
                            "${result.fromBin.binCode} → ${result.toBin.binCode}",
                        quantityInput = "1",
                        reason = "",
                        lotNumber = "",
                    )
                }
            } catch (e: Throwable) {
                if (e is ApiError && e.isNetwork) {
                    val warehouseId = warehouseContext.activeWarehouseId
                    val payload = json.encodeToString(
                        MoveRequestDto(
                            itemId = lookup.itemId,
                            fromBinId = fromBinId,
                            toBinId = toBinId,
                            quantity = qty,
                            reason = reason,
                            lotNumber = lot,
                        ),
                    )
                    outbox.enqueue(
                        feature = OutboxFeature.TRANSFER,
                        operation = OutboxOperation.MOVE_BIN,
                        payloadJson = payload,
                        warehouseId = warehouseId,
                    )
                    _state.update {
                        it.copy(
                            submitting = false,
                            queuedOffline = true,
                            message = "Sin red · movimiento encolado para sync",
                            error = null,
                            quantityInput = "1",
                            reason = "",
                            lotNumber = "",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            submitting = false,
                            error = toUserMessage(e, "No se pudo completar el movimiento"),
                        )
                    }
                }
            }
        }
    }

    fun clear() {
        _state.update { TransferUiState() }
    }
}
