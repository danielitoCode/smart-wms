package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.data.dto.buildCycleCountSubmitPayload
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountDetail
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSummary
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.GetCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.SubmitCycleCountUseCase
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

data class CycleCountUiState(
    val binIdInput: String = "",
    val countIdInput: String = "",
    /** countLineId → counted qty text */
    val countsByLineId: Map<Int, String> = emptyMap(),
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val created: List<CycleCountSummary> = emptyList(),
    val detail: CycleCountDetail? = null,
    val submitResult: CycleCountSubmitResult? = null,
    val error: String? = null,
    val message: String? = null,
    val queuedOffline: Boolean = false,
)

/**
 * Floor cycle-count: create by bin → load detail → enter counts → submit.
 * On network failure during submit, enqueues outbox for later sync.
 */
class CycleCountState(
    private val createCycleCount: CreateCycleCountUseCase,
    private val getCycleCount: GetCycleCountUseCase,
    private val submitCycleCount: SubmitCycleCountUseCase,
    private val warehouseContext: WarehouseContext,
    private val outbox: OutboxRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(CycleCountUiState())
    val state: StateFlow<CycleCountUiState> = _state.asStateFlow()

    fun onBinIdChange(value: String) {
        _state.update { it.copy(binIdInput = value, error = null) }
    }

    fun onCountIdChange(value: String) {
        _state.update { it.copy(countIdInput = value, error = null) }
    }

    fun onCountedQuantityChange(countLineId: Int, value: String) {
        _state.update {
            it.copy(
                countsByLineId = it.countsByLineId + (countLineId to value),
                error = null,
            )
        }
    }

    fun create() {
        val binId = _state.value.binIdInput.trim().toIntOrNull()
        if (binId == null || binId <= 0) {
            _state.update { it.copy(error = "binId must be a positive integer") }
            return
        }
        if (_state.value.loading) return

        scope.launch {
            _state.update {
                it.copy(
                    loading = true,
                    error = null,
                    message = null,
                    created = emptyList(),
                    submitResult = null,
                    queuedOffline = false,
                )
            }
            try {
                val warehouseId = warehouseContext.requireWarehouseId()
                val created = createCycleCount.execute(warehouseId, listOf(binId))
                val first = created.firstOrNull()
                _state.update {
                    it.copy(
                        loading = false,
                        created = created,
                        countIdInput = first?.countId?.toString().orEmpty(),
                        message = "Created ${created.size} count(s)",
                    )
                }
                if (first != null) {
                    loadDetail(first.countId)
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudo crear el cycle count"),
                    )
                }
            }
        }
    }

    fun load() {
        val countId = _state.value.countIdInput.trim().toIntOrNull()
        if (countId == null || countId <= 0) {
            _state.update { it.copy(error = "countId must be a positive integer") }
            return
        }
        if (_state.value.loading) return
        scope.launch { loadDetail(countId) }
    }

    private suspend fun loadDetail(countId: Int) {
        _state.update {
            it.copy(
                loading = true,
                error = null,
                detail = null,
                submitResult = null,
                queuedOffline = false,
            )
        }
        try {
            warehouseContext.requireWarehouseId()
            val detail = getCycleCount.execute(countId)
            val prefill = detail.lines.associate { line ->
                line.countLineId to (line.countedQuantity?.toInt()?.toString() ?: "")
            }
            _state.update {
                it.copy(
                    loading = false,
                    detail = detail,
                    countsByLineId = prefill,
                    countIdInput = countId.toString(),
                )
            }
        } catch (e: Throwable) {
            _state.update {
                it.copy(
                    loading = false,
                    error = toUserMessage(e, "No se pudo cargar el cycle count"),
                )
            }
        }
    }

    fun submit() {
        val detail = _state.value.detail
        if (detail == null) {
            _state.update { it.copy(error = "Load a cycle count first") }
            return
        }
        if (_state.value.submitting || _state.value.loading) return

        val lines = mutableListOf<CycleCountSubmitLine>()
        for (line in detail.lines) {
            val raw = _state.value.countsByLineId[line.countLineId]?.trim().orEmpty()
            val qty = raw.toIntOrNull()
            if (qty == null || qty < 0) {
                _state.update {
                    it.copy(error = "Invalid counted qty for line ${line.countLineId} (${line.sku})")
                }
                return
            }
            lines.add(
                CycleCountSubmitLine.Expected(
                    countLineId = line.countLineId,
                    countedQuantity = qty,
                ),
            )
        }
        if (lines.isEmpty()) {
            _state.update { it.copy(error = "No lines to submit") }
            return
        }

        scope.launch {
            _state.update {
                it.copy(submitting = true, error = null, message = null, queuedOffline = false)
            }
            try {
                warehouseContext.requireWarehouseId()
                val result = submitCycleCount.execute(detail.countId, lines)
                _state.update {
                    it.copy(
                        submitting = false,
                        submitResult = result,
                        message = "Submitted: ${result.linesMatched} matched, ${result.linesWithVariance} variance",
                        detail = null,
                    )
                }
            } catch (e: Throwable) {
                if (e is ApiError && e.isNetwork) {
                    val payload = json.encodeToString(
                        buildCycleCountSubmitPayload(detail.countId, lines),
                    )
                    outbox.enqueue(
                        feature = OutboxFeature.INVENTORY,
                        operation = OutboxOperation.SUBMIT_CYCLE_COUNT,
                        payloadJson = payload,
                        warehouseId = warehouseContext.activeWarehouseId,
                    )
                    _state.update {
                        it.copy(
                            submitting = false,
                            queuedOffline = true,
                            message = "Sin red · cycle count encolado para sync",
                            error = null,
                            detail = null,
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            submitting = false,
                            error = toUserMessage(e, "No se pudo enviar el cycle count"),
                        )
                    }
                }
            }
        }
    }

    fun clear() {
        _state.update { CycleCountUiState() }
    }
}
