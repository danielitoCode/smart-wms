package com.tecnotactil.smartwms.feature.receiving.ui.state

import com.tecnotactil.smartwms.feature.receiving.domain.entity.PurchaseOrderDetail
import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveLineInput
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.LookupPurchaseOrderUseCase
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.ReceiveGoodsUseCase
import com.tecnotactil.smartwms.infrastructure.api.toUserMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReceivingLookupUiState(
    val query: String = "",
    val loading: Boolean = false,
    val receiving: Boolean = false,
    val detail: PurchaseOrderDetail? = null,
    /** Default destination bin for receive lines. */
    val binIdText: String = "",
    /** itemId → qty to receive (as string for text fields). */
    val lineQtyTexts: Map<Int, String> = emptyMap(),
    val error: String? = null,
    val successMessage: String? = null,
)

/**
 * Floor receiving state: lookup + receive.
 * Only use cases — no ApiClient / repository.
 */
class ReceivingLookupState(
    private val lookupPurchaseOrder: LookupPurchaseOrderUseCase,
    private val receiveGoods: ReceiveGoodsUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(ReceivingLookupUiState())
    val state: StateFlow<ReceivingLookupUiState> = _state.asStateFlow()

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value, error = null, successMessage = null) }
    }

    fun onBinIdChange(value: String) {
        _state.update { it.copy(binIdText = value.filter { ch -> ch.isDigit() }, error = null) }
    }

    fun onLineQtyChange(itemId: Int, value: String) {
        val filtered = value.filter { it.isDigit() || it == '.' }
        _state.update {
            it.copy(lineQtyTexts = it.lineQtyTexts + (itemId to filtered), error = null)
        }
    }

    fun lookup() {
        val q = _state.value.query
        if (q.isBlank()) {
            _state.update { it.copy(error = "barcode is required") }
            return
        }
        if (_state.value.loading) return

        scope.launch {
            _state.update {
                it.copy(loading = true, error = null, detail = null, successMessage = null, lineQtyTexts = emptyMap())
            }
            try {
                val detail = lookupPurchaseOrder.execute(q)
                val defaults = detail.lines.associate { line ->
                    line.itemId to line.quantityRemaining.toString().trimEnd('0').trimEnd('.')
                }
                _state.update {
                    it.copy(loading = false, detail = detail, lineQtyTexts = defaults)
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudo consultar el pedido"),
                    )
                }
            }
        }
    }

    fun receiveAllRemaining() {
        val s = _state.value
        val detail = s.detail ?: return
        if (s.receiving || s.loading) return

        val binId = s.binIdText.toIntOrNull()
        if (binId == null || binId <= 0) {
            _state.update { it.copy(error = "binId must be a positive integer") }
            return
        }

        val items = detail.lines.mapNotNull { line ->
            val qty = s.lineQtyTexts[line.itemId]?.toDoubleOrNull() ?: 0.0
            if (qty <= 0) null
            else ReceiveLineInput(
                itemId = line.itemId,
                quantity = qty,
                binId = binId,
            )
        }

        if (items.isEmpty()) {
            _state.update { it.copy(error = "items must not be empty") }
            return
        }

        scope.launch {
            _state.update { it.copy(receiving = true, error = null, successMessage = null) }
            try {
                val result = receiveGoods.execute(detail.purchaseOrder.poId, items)
                val warn = if (result.warnings.isEmpty()) "" else " · ${result.warnings.joinToString()}"
                _state.update {
                    it.copy(
                        receiving = false,
                        successMessage = "${result.message} (receipts ${result.receiptIds}) · PO ${result.poStatus}$warn",
                    )
                }
                // Refresh PO so remaining quantities update
                try {
                    val refreshed = lookupPurchaseOrder.execute(s.query)
                    val defaults = refreshed.lines.associate { line ->
                        line.itemId to line.quantityRemaining.toString().trimEnd('0').trimEnd('.')
                    }
                    _state.update { it.copy(detail = refreshed, lineQtyTexts = defaults) }
                } catch (_: Throwable) {
                    // keep success message; refresh is best-effort
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        receiving = false,
                        error = toUserMessage(e, "No se pudo recibir mercancía"),
                    )
                }
            }
        }
    }
}
