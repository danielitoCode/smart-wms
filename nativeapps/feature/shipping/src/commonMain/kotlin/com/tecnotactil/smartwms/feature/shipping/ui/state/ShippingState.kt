package com.tecnotactil.smartwms.feature.shipping.ui.state

import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentInput
import com.tecnotactil.smartwms.feature.shipping.domain.entity.ShippingOrderDetail
import com.tecnotactil.smartwms.feature.shipping.domain.usecase.FulfillShipmentUseCase
import com.tecnotactil.smartwms.feature.shipping.domain.usecase.LoadShippingOrderUseCase
import com.tecnotactil.smartwms.infrastructure.api.toUserMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShippingUiState(
    val query: String = "",
    val tracking: String = "",
    val carrier: String = "",
    val shipMethod: String = "",
    val loading: Boolean = false,
    val fulfilling: Boolean = false,
    val detail: ShippingOrderDetail? = null,
    val error: String? = null,
    val successMessage: String? = null,
)

class ShippingState(
    private val loadOrder: LoadShippingOrderUseCase,
    private val fulfillShipment: FulfillShipmentUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(ShippingUiState())
    val state: StateFlow<ShippingUiState> = _state.asStateFlow()

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value, error = null) }
    }

    fun onTrackingChange(value: String) {
        _state.update { it.copy(tracking = value, error = null) }
    }

    fun onCarrierChange(value: String) {
        _state.update { it.copy(carrier = value, error = null) }
    }

    fun onShipMethodChange(value: String) {
        _state.update { it.copy(shipMethod = value, error = null) }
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
                        error = toUserMessage(e, "No se pudo cargar la orden de shipping"),
                    )
                }
            }
        }
    }

    fun fulfill() {
        val s = _state.value
        val soId = s.detail?.salesOrder?.soId ?: return
        if (s.fulfilling) return
        scope.launch {
            _state.update { it.copy(fulfilling = true, error = null, successMessage = null) }
            try {
                val result = fulfillShipment.execute(
                    FulfillShipmentInput(
                        soId = soId,
                        trackingNumber = s.tracking,
                        carrier = s.carrier,
                        shipMethod = s.shipMethod.ifBlank { null },
                    ),
                )
                _state.update {
                    it.copy(
                        fulfilling = false,
                        successMessage = "${result.message}: ${result.soNumber} " +
                            "${result.carrier} ${result.trackingNumber} " +
                            "(fulfillment ${result.fulfillmentId})",
                        detail = null,
                        tracking = "",
                        carrier = "",
                        shipMethod = "",
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        fulfilling = false,
                        error = toUserMessage(e, "No se pudo cumplir el envío"),
                    )
                }
            }
        }
    }
}
