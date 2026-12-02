package com.tecnotactil.smartwms.feature.packing.ui.state

import com.tecnotactil.smartwms.feature.packing.domain.entity.PackingOrderDetail
import com.tecnotactil.smartwms.feature.packing.domain.entity.VerifyPackInput
import com.tecnotactil.smartwms.feature.packing.domain.usecase.CompletePackingUseCase
import com.tecnotactil.smartwms.feature.packing.domain.usecase.LoadPackingOrderUseCase
import com.tecnotactil.smartwms.feature.packing.domain.usecase.VerifyPackItemUseCase
import com.tecnotactil.smartwms.infrastructure.api.toUserMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PackingUiState(
    val query: String = "",
    val scanBarcode: String = "",
    val qtyText: String = "1",
    val loading: Boolean = false,
    val acting: Boolean = false,
    val detail: PackingOrderDetail? = null,
    val error: String? = null,
    val successMessage: String? = null,
)

class PackingState(
    private val loadOrder: LoadPackingOrderUseCase,
    private val verifyItem: VerifyPackItemUseCase,
    private val completePacking: CompletePackingUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(PackingUiState())
    val state: StateFlow<PackingUiState> = _state.asStateFlow()

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value, error = null) }
    }

    fun onScanChange(value: String) {
        _state.update { it.copy(scanBarcode = value, error = null) }
    }

    fun onQtyChange(value: String) {
        _state.update {
            it.copy(qtyText = value.filter { ch -> ch.isDigit() || ch == '.' }, error = null)
        }
    }

    fun load() {
        val q = _state.value.query
        if (q.isBlank()) {
            _state.update { it.copy(error = "barcode is required") }
            return
        }
        if (_state.value.loading) return
        scope.launch {
            _state.update { it.copy(loading = true, error = null, successMessage = null, detail = null) }
            try {
                val detail = loadOrder.execute(q)
                _state.update { it.copy(loading = false, detail = detail) }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudo cargar la orden de packing"),
                    )
                }
            }
        }
    }

    fun verify() {
        val s = _state.value
        val soId = s.detail?.salesOrder?.soId ?: return
        if (s.acting) return
        val qty = s.qtyText.toDoubleOrNull() ?: 1.0
        scope.launch {
            _state.update { it.copy(acting = true, error = null, successMessage = null) }
            try {
                val result = verifyItem.execute(
                    VerifyPackInput(
                        soId = soId,
                        scannedBarcode = s.scanBarcode,
                        quantity = qty,
                    ),
                )
                val refreshed = loadOrder.execute(s.query)
                _state.update {
                    it.copy(
                        acting = false,
                        successMessage = result.message,
                        detail = refreshed,
                        scanBarcode = "",
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        acting = false,
                        error = toUserMessage(e, "No se pudo verificar el ítem"),
                    )
                }
            }
        }
    }

    fun complete() {
        val soId = _state.value.detail?.salesOrder?.soId ?: return
        if (_state.value.acting) return
        scope.launch {
            _state.update { it.copy(acting = true, error = null) }
            try {
                val result = completePacking.execute(soId)
                _state.update {
                    it.copy(
                        acting = false,
                        successMessage = result.message,
                        detail = null,
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        acting = false,
                        error = toUserMessage(e, "No se pudo completar packing"),
                    )
                }
            }
        }
    }
}
