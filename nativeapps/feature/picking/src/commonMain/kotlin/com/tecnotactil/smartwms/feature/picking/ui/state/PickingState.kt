package com.tecnotactil.smartwms.feature.picking.ui.state

import com.tecnotactil.smartwms.feature.picking.data.dto.BatchIdRequestDto
import com.tecnotactil.smartwms.feature.picking.data.dto.ConfirmPickRequestDto
import com.tecnotactil.smartwms.feature.picking.data.dto.ShortPickRequestDto
import com.tecnotactil.smartwms.feature.picking.domain.entity.ActiveBatch
import com.tecnotactil.smartwms.feature.picking.domain.entity.ConfirmPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.PickTask
import com.tecnotactil.smartwms.feature.picking.domain.entity.ShortPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveValidateResult
import com.tecnotactil.smartwms.feature.picking.domain.usecase.CompleteBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.ConfirmPickUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.CreateBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.GetActiveBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.GetNextPickTaskUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.ShortPickUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.WaveCreateUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.WaveValidateUseCase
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

data class PickingUiState(
    val loading: Boolean = false,
    val acting: Boolean = false,
    val batch: ActiveBatch? = null,
    val task: PickTask? = null,
    val barcode: String = "",
    val qtyText: String = "",
    /** SO / wave scan field when no active batch. */
    val soBarcode: String = "",
    val wavePreview: WaveValidateResult? = null,
    val pendingSoIds: List<Int> = emptyList(),
    val error: String? = null,
    val successMessage: String? = null,
    val done: Boolean = false,
    /** True when last action was queued offline instead of applied live. */
    val queuedOffline: Boolean = false,
)

class PickingState(
    private val getActiveBatch: GetActiveBatchUseCase,
    private val getNextTask: GetNextPickTaskUseCase,
    private val confirmPick: ConfirmPickUseCase,
    private val shortPick: ShortPickUseCase,
    private val completeBatch: CompleteBatchUseCase,
    private val waveValidate: WaveValidateUseCase,
    private val waveCreate: WaveCreateUseCase,
    private val createBatch: CreateBatchUseCase,
    private val warehouseContext: WarehouseContext,
    private val outbox: OutboxRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(PickingUiState())
    val state: StateFlow<PickingUiState> = _state.asStateFlow()

    fun onBarcodeChange(value: String) {
        _state.update { it.copy(barcode = value, error = null) }
    }

    fun onQtyChange(value: String) {
        _state.update {
            it.copy(qtyText = value.filter { ch -> ch.isDigit() || ch == '.' }, error = null)
        }
    }

    fun onSoBarcodeChange(value: String) {
        _state.update { it.copy(soBarcode = value, error = null, wavePreview = null) }
    }

    fun load() {
        if (_state.value.loading) return
        scope.launch {
            _state.update {
                it.copy(
                    loading = true,
                    error = null,
                    successMessage = null,
                    done = false,
                    task = null,
                    queuedOffline = false,
                )
            }
            try {
                val batch = getActiveBatch.execute()
                if (!batch.active || batch.batchId == null) {
                    _state.update {
                        it.copy(
                            loading = false,
                            batch = batch,
                            task = null,
                            done = false,
                        )
                    }
                    return@launch
                }
                val task = getNextTask.execute(batch.batchId)
                _state.update {
                    it.copy(
                        loading = false,
                        batch = batch,
                        task = task,
                        qtyText = task?.quantityToPick?.toString()?.trimEnd('0')?.trimEnd('.') ?: "",
                        barcode = task?.upc.orEmpty().ifBlank { task?.sku.orEmpty() },
                        done = task == null,
                        successMessage = if (task == null) "No quedan tareas en el batch" else null,
                        wavePreview = null,
                        pendingSoIds = emptyList(),
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudo cargar picking"),
                    )
                }
            }
        }
    }

    fun validateWave() {
        val code = _state.value.soBarcode.trim()
        if (code.isEmpty()) {
            _state.update { it.copy(error = "Escanea o escribe el barcode / SO") }
            return
        }
        if (_state.value.acting) return
        scope.launch {
            _state.update { it.copy(acting = true, error = null, wavePreview = null) }
            try {
                val warehouseId = warehouseContext.requireWarehouseId()
                val result = waveValidate.execute(code, warehouseId)
                if (!result.valid) {
                    _state.update {
                        it.copy(
                            acting = false,
                            wavePreview = result,
                            error = result.error ?: result.message ?: "SO no válida para wave",
                        )
                    }
                    return@launch
                }
                val soId = result.soId
                val pending = if (soId != null && soId > 0) {
                    (_state.value.pendingSoIds + soId).distinct()
                } else {
                    _state.value.pendingSoIds
                }
                _state.update {
                    it.copy(
                        acting = false,
                        wavePreview = result,
                        pendingSoIds = pending,
                        successMessage = buildString {
                            append(result.soNumber ?: code)
                            result.lineCount?.let { c -> append(" · $c líneas") }
                            result.totalUnits?.let { u -> append(" · $u uds") }
                            if (pending.isNotEmpty()) append(" · ${pending.size} SO en cola")
                        },
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(acting = false, error = toUserMessage(e, "No se pudo validar wave"))
                }
            }
        }
    }

    fun createWaveFromPending() {
        val ids = _state.value.pendingSoIds
        if (ids.isEmpty()) {
            _state.update { it.copy(error = "Valida al menos una SO antes de crear el wave") }
            return
        }
        if (_state.value.acting) return
        scope.launch {
            _state.update { it.copy(acting = true, error = null) }
            try {
                val warehouseId = warehouseContext.requireWarehouseId()
                val result = waveCreate.execute(ids, warehouseId)
                _state.update {
                    it.copy(
                        acting = false,
                        successMessage = "Wave ${result.batchNumber} · ${result.totalOrders} SO · " +
                            "${result.totalPicks} picks",
                        pendingSoIds = emptyList(),
                        wavePreview = null,
                        soBarcode = "",
                    )
                }
                load()
            } catch (e: Throwable) {
                _state.update {
                    it.copy(acting = false, error = toUserMessage(e, "No se pudo crear wave"))
                }
            }
        }
    }

    fun createBatchFromBarcode() {
        val code = _state.value.soBarcode.trim()
        if (code.isEmpty()) {
            _state.update { it.copy(error = "Escanea o escribe el barcode / SO") }
            return
        }
        if (_state.value.acting) return
        scope.launch {
            _state.update { it.copy(acting = true, error = null) }
            try {
                val warehouseId = warehouseContext.requireWarehouseId()
                val result = createBatch.execute(listOf(code), warehouseId)
                _state.update {
                    it.copy(
                        acting = false,
                        successMessage = "Batch ${result.batchNumber} · " +
                            "${result.totalOrders} SO · ${result.totalItems} items",
                        soBarcode = "",
                        wavePreview = null,
                        pendingSoIds = emptyList(),
                    )
                }
                load()
            } catch (e: Throwable) {
                _state.update {
                    it.copy(acting = false, error = toUserMessage(e, "No se pudo crear batch"))
                }
            }
        }
    }

    fun confirm() {
        val s = _state.value
        val task = s.task ?: return
        if (s.acting) return
        val qty = s.qtyText.toDoubleOrNull()
        if (qty == null || qty <= 0) {
            _state.update { it.copy(error = "quantityPicked must be greater than 0") }
            return
        }
        val input = ConfirmPickInput(
            pickTaskId = task.pickTaskId,
            scannedBarcode = s.barcode,
            quantityPicked = qty,
        )
        scope.launch {
            _state.update { it.copy(acting = true, error = null, successMessage = null, queuedOffline = false) }
            try {
                val result = confirmPick.execute(input)
                _state.update { it.copy(acting = false, successMessage = result.message) }
                loadNextAfterAction(task.batchId)
            } catch (e: Throwable) {
                if (e is ApiError && e.isNetwork) {
                    enqueueConfirm(input)
                } else {
                    _state.update {
                        it.copy(acting = false, error = toUserMessage(e, "No se pudo confirmar pick"))
                    }
                }
            }
        }
    }

    fun short() {
        val s = _state.value
        val task = s.task ?: return
        if (s.acting) return
        val qty = s.qtyText.toDoubleOrNull() ?: 0.0
        if (qty < 0) {
            _state.update { it.copy(error = "quantityAvailable must be non-negative") }
            return
        }
        val input = ShortPickInput(pickTaskId = task.pickTaskId, quantityAvailable = qty)
        scope.launch {
            _state.update { it.copy(acting = true, error = null, successMessage = null, queuedOffline = false) }
            try {
                val result = shortPick.execute(input)
                _state.update { it.copy(acting = false, successMessage = result.message) }
                loadNextAfterAction(task.batchId)
            } catch (e: Throwable) {
                if (e is ApiError && e.isNetwork) {
                    enqueueShort(input)
                } else {
                    _state.update {
                        it.copy(acting = false, error = toUserMessage(e, "No se pudo registrar short"))
                    }
                }
            }
        }
    }

    fun complete() {
        val batchId = _state.value.batch?.batchId ?: return
        if (_state.value.acting) return
        scope.launch {
            _state.update { it.copy(acting = true, error = null, queuedOffline = false) }
            try {
                val result = completeBatch.execute(batchId)
                _state.update {
                    it.copy(
                        acting = false,
                        successMessage = result.message,
                        task = null,
                        done = true,
                        batch = it.batch?.copy(active = false),
                    )
                }
            } catch (e: Throwable) {
                if (e is ApiError && e.isNetwork) {
                    enqueueComplete(batchId)
                } else {
                    _state.update {
                        it.copy(acting = false, error = toUserMessage(e, "No se pudo completar batch"))
                    }
                }
            }
        }
    }

    private suspend fun enqueueConfirm(input: ConfirmPickInput) {
        val payload = json.encodeToString(
            ConfirmPickRequestDto(
                pickTaskId = input.pickTaskId,
                scannedBarcode = input.scannedBarcode,
                quantityPicked = input.quantityPicked,
            ),
        )
        outbox.enqueue(
            feature = OutboxFeature.PICKING,
            operation = OutboxOperation.CONFIRM_PICK,
            payloadJson = payload,
            warehouseId = warehouseContext.activeWarehouseId,
        )
        _state.update {
            it.copy(
                acting = false,
                queuedOffline = true,
                successMessage = "Sin red · confirm encolado para sync",
                error = null,
            )
        }
    }

    private suspend fun enqueueShort(input: ShortPickInput) {
        val payload = json.encodeToString(
            ShortPickRequestDto(
                pickTaskId = input.pickTaskId,
                quantityAvailable = input.quantityAvailable,
            ),
        )
        outbox.enqueue(
            feature = OutboxFeature.PICKING,
            operation = OutboxOperation.SHORT_PICK,
            payloadJson = payload,
            warehouseId = warehouseContext.activeWarehouseId,
        )
        _state.update {
            it.copy(
                acting = false,
                queuedOffline = true,
                successMessage = "Sin red · short encolado para sync",
                error = null,
            )
        }
    }

    private suspend fun enqueueComplete(batchId: Int) {
        val payload = json.encodeToString(BatchIdRequestDto(batchId))
        outbox.enqueue(
            feature = OutboxFeature.PICKING,
            operation = OutboxOperation.COMPLETE_BATCH,
            payloadJson = payload,
            warehouseId = warehouseContext.activeWarehouseId,
        )
        _state.update {
            it.copy(
                acting = false,
                queuedOffline = true,
                successMessage = "Sin red · complete-batch encolado para sync",
                error = null,
            )
        }
    }

    private suspend fun loadNextAfterAction(batchId: Int) {
        try {
            val batch = getActiveBatch.execute()
            val task = getNextTask.execute(batchId)
            _state.update {
                it.copy(
                    batch = batch,
                    task = task,
                    done = task == null,
                    qtyText = task?.quantityToPick?.toString()?.trimEnd('0')?.trimEnd('.') ?: "",
                    barcode = task?.upc.orEmpty().ifBlank { task?.sku.orEmpty() },
                    successMessage = if (task == null) {
                        (it.successMessage?.let { m -> "$m · " } ?: "") + "Batch sin más tareas"
                    } else it.successMessage,
                )
            }
        } catch (_: Throwable) {
            // keep prior success message
        }
    }
}
