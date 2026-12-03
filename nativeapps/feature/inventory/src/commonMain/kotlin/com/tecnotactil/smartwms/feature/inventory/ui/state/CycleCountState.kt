package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.data.dto.buildCycleCountSubmitPayload
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountDetail
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSummary
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.GetCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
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

/** Floor-added item not present in the cycle-count snapshot. */
data class UnexpectedCountItem(
    val itemId: Int,
    val sku: String,
    val itemName: String,
    val countedQuantity: Int,
)

data class CycleCountUiState(
    val binIdInput: String = "",
    val countIdInput: String = "",
    /** Hardware / keyboard wedge scan buffer */
    val scanInput: String = "",
    /** countLineId → counted qty text */
    val countsByLineId: Map<Int, String> = emptyMap(),
    /** itemId → unexpected count (not in snapshot) */
    val unexpectedByItemId: Map<Int, UnexpectedCountItem> = emptyMap(),
    val lastScannedLineId: Int? = null,
    val lastScannedUnexpectedItemId: Int? = null,
    val loading: Boolean = false,
    val scanning: Boolean = false,
    val submitting: Boolean = false,
    val created: List<CycleCountSummary> = emptyList(),
    val detail: CycleCountDetail? = null,
    val submitResult: CycleCountSubmitResult? = null,
    val error: String? = null,
    val message: String? = null,
    val queuedOffline: Boolean = false,
)

/**
 * Floor cycle-count: create by bin → load detail → enter/scan counts → submit.
 * Scan matches SKU/UPC on the loaded snapshot (+1). Miss → barcode lookup;
 * resolved items not in snapshot become unexpected lines on submit.
 * On network failure during submit, enqueues outbox for later sync.
 */
class CycleCountState(
    private val createCycleCount: CreateCycleCountUseCase,
    private val getCycleCount: GetCycleCountUseCase,
    private val submitCycleCount: SubmitCycleCountUseCase,
    private val lookupBarcode: LookupBarcodeUseCase,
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

    fun onScanInputChange(value: String) {
        _state.update { it.copy(scanInput = value, error = null) }
    }

    fun onCountedQuantityChange(countLineId: Int, value: String) {
        _state.update {
            it.copy(
                countsByLineId = it.countsByLineId + (countLineId to value),
                error = null,
            )
        }
    }

    fun onUnexpectedQuantityChange(itemId: Int, value: String) {
        val qty = value.trim().toIntOrNull()
        _state.update { s ->
            val existing = s.unexpectedByItemId[itemId] ?: return@update s
            if (qty == null || qty < 0) {
                s.copy(error = "Invalid unexpected qty for ${existing.sku}")
            } else {
                s.copy(
                    unexpectedByItemId = s.unexpectedByItemId + (
                        itemId to existing.copy(countedQuantity = qty)
                    ),
                    error = null,
                )
            }
        }
    }

    fun removeUnexpected(itemId: Int) {
        _state.update {
            it.copy(
                unexpectedByItemId = it.unexpectedByItemId - itemId,
                lastScannedUnexpectedItemId = if (it.lastScannedUnexpectedItemId == itemId) {
                    null
                } else {
                    it.lastScannedUnexpectedItemId
                },
            )
        }
    }

    /**
     * Match [scanInput] against loaded lines (SKU or UPC).
     * On miss, lookup barcode and add/increment unexpected item.
     */
    fun applyScan() {
        val detail = _state.value.detail
        if (detail == null) {
            _state.update { it.copy(error = "Load a cycle count first") }
            return
        }
        if (_state.value.submitting || _state.value.loading || _state.value.scanning) return

        val code = _state.value.scanInput.trim()
        if (code.isEmpty()) {
            _state.update { it.copy(error = "Scan a SKU or UPC") }
            return
        }

        val match = findLineByScan(detail.lines, code)
        if (match != null) {
            incrementExpected(match)
            return
        }

        // Already tracked as unexpected by SKU (offline re-scan without network)
        val existingUnexpected = _state.value.unexpectedByItemId.values.firstOrNull {
            it.sku.equals(code, ignoreCase = true)
        }
        if (existingUnexpected != null) {
            incrementUnexpected(existingUnexpected.itemId)
            return
        }

        scope.launch {
            _state.update {
                it.copy(scanning = true, error = null, message = null)
            }
            try {
                warehouseContext.requireWarehouseId()
                val lookup = lookupBarcode.execute(code)
                val snapshotIds = detail.lines.map { it.itemId }.toSet()
                if (lookup.itemId in snapshotIds) {
                    val line = detail.lines.first { it.itemId == lookup.itemId }
                    incrementExpected(line)
                    _state.update { it.copy(scanning = false) }
                    return@launch
                }
                val prev = _state.value.unexpectedByItemId[lookup.itemId]
                val nextQty = (prev?.countedQuantity ?: 0) + 1
                val item = UnexpectedCountItem(
                    itemId = lookup.itemId,
                    sku = lookup.sku,
                    itemName = lookup.itemName,
                    countedQuantity = nextQty,
                )
                _state.update {
                    it.copy(
                        scanning = false,
                        unexpectedByItemId = it.unexpectedByItemId + (lookup.itemId to item),
                        scanInput = "",
                        lastScannedLineId = null,
                        lastScannedUnexpectedItemId = lookup.itemId,
                        message = if (prev == null) {
                            "Unexpected +1 ${lookup.sku}"
                        } else {
                            "+1 unexpected ${lookup.sku}"
                        },
                        error = null,
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        scanning = false,
                        error = toUserMessage(e, "No line matches scan: $code"),
                        lastScannedLineId = null,
                        lastScannedUnexpectedItemId = null,
                    )
                }
            }
        }
    }

    private fun incrementExpected(line: CycleCountLine) {
        val current = _state.value.countsByLineId[line.countLineId]?.trim().orEmpty()
        val nextQty = (current.toIntOrNull() ?: 0) + 1
        _state.update {
            it.copy(
                countsByLineId = it.countsByLineId + (line.countLineId to nextQty.toString()),
                scanInput = "",
                lastScannedLineId = line.countLineId,
                lastScannedUnexpectedItemId = null,
                error = null,
                message = "+1 ${line.sku}",
            )
        }
    }

    private fun incrementUnexpected(itemId: Int) {
        val existing = _state.value.unexpectedByItemId[itemId] ?: return
        val next = existing.copy(countedQuantity = existing.countedQuantity + 1)
        _state.update {
            it.copy(
                unexpectedByItemId = it.unexpectedByItemId + (itemId to next),
                scanInput = "",
                lastScannedLineId = null,
                lastScannedUnexpectedItemId = itemId,
                error = null,
                message = "+1 unexpected ${existing.sku}",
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
                    lastScannedLineId = null,
                    lastScannedUnexpectedItemId = null,
                    unexpectedByItemId = emptyMap(),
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
                lastScannedLineId = null,
                lastScannedUnexpectedItemId = null,
                scanInput = "",
                unexpectedByItemId = emptyMap(),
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
        if (_state.value.submitting || _state.value.loading || _state.value.scanning) return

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
        for (unexpected in _state.value.unexpectedByItemId.values) {
            if (unexpected.countedQuantity < 0) {
                _state.update {
                    it.copy(error = "Invalid unexpected qty for ${unexpected.sku}")
                }
                return
            }
            lines.add(
                CycleCountSubmitLine.Unexpected(
                    itemId = unexpected.itemId,
                    sku = unexpected.sku,
                    countedQuantity = unexpected.countedQuantity,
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
                        lastScannedLineId = null,
                        lastScannedUnexpectedItemId = null,
                        scanInput = "",
                        unexpectedByItemId = emptyMap(),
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
                            lastScannedLineId = null,
                            lastScannedUnexpectedItemId = null,
                            scanInput = "",
                            unexpectedByItemId = emptyMap(),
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

    companion object {
        internal fun findLineByScan(lines: List<CycleCountLine>, code: String): CycleCountLine? {
            val needle = code.trim()
            if (needle.isEmpty()) return null
            return lines.firstOrNull { line ->
                line.sku.equals(needle, ignoreCase = true) ||
                    (!line.upc.isNullOrBlank() && line.upc.equals(needle, ignoreCase = true))
            }
        }
    }
}
