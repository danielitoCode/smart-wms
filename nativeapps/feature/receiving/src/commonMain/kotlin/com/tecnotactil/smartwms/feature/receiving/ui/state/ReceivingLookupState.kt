package com.tecnotactil.smartwms.feature.receiving.ui.state

import com.tecnotactil.smartwms.feature.receiving.domain.entity.PurchaseOrderDetail
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.LookupPurchaseOrderUseCase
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
    val detail: PurchaseOrderDetail? = null,
    val error: String? = null,
)

/**
 * UI state for PO lookup — mirrors webapp receivingState responsibilities for lookup only.
 * Does not hold ApiClient or repository; only the use case.
 */
class ReceivingLookupState(
    private val lookupPurchaseOrder: LookupPurchaseOrderUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    private val _state = MutableStateFlow(ReceivingLookupUiState())
    val state: StateFlow<ReceivingLookupUiState> = _state.asStateFlow()

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value, error = null) }
    }

    fun lookup() {
        val q = _state.value.query
        if (q.isBlank()) {
            _state.update { it.copy(error = "barcode is required") }
            return
        }
        if (_state.value.loading) return

        scope.launch {
            _state.update { it.copy(loading = true, error = null, detail = null) }
            try {
                val detail = lookupPurchaseOrder.execute(q)
                _state.update { it.copy(loading = false, detail = detail) }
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
}
