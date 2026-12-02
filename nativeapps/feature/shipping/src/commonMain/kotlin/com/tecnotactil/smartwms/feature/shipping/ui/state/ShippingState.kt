package com.tecnotactil.smartwms.feature.shipping.ui.state

import com.tecnotactil.smartwms.feature.shipping.data.dto.FulfillRequestDto
import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentInput
import com.tecnotactil.smartwms.feature.shipping.domain.entity.ShippingOrderDetail
import com.tecnotactil.smartwms.feature.shipping.domain.usecase.FulfillShipmentUseCase
import com.tecnotactil.smartwms.feature.shipping.domain.usecase.LoadShippingOrderUseCase
import com.tecnotactil.smartwms.infrastructure.api.ApiError
import com.tecnotactil.smartwms.infrastructure.api.toUserMessage
import com.tecnotactil.smartwms.infrastructure.db.OutboxFeature
import com.tecnotactil.smartwms.infrastructure.db.OutboxOperation
import com.tecnotactil.smartwms.infrastructure.db.OutboxRepository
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
    val queuedOffline: Boolean = false,
)

class ShippingState(
    private val loadOrder: LoadShippingOrderUseCase,
    private val fulfillShipment: FulfillShipmentUseCase,
    private val outbox: OutboxRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(ShippingUiState())
    val state: StateFlow<ShippingUiState> = _state.asStateFlow()

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value, error = null, queuedOffline = false) }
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
            _state.update {
                it.copy(loading = true, error = null, successMessage = null, detail = null, queuedOffline = false)
            }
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
        val input = FulfillShipmentInput(
            soId = soId,
            trackingNumber = s.tracking,
            carrier = s.carrier,
            shipMethod = s.shipMethod.ifBlank { null },
        )
        scope.launch {
            _state.update {
                it.copy(fulfilling = true, error = null, successMessage = null, queuedOffline = false)
            }
            try {
                val result = fulfillShipment.execute(input)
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
                if (e is ApiError && e.isNetwork) {
                    val payload = json.encodeToString(
                        FulfillRequestDto(
                            soId = input.soId,
                            trackingNumber = input.trackingNumber,
                            carrier = input.carrier,
                            shipMethod = input.shipMethod,
                        ),
                    )
                    outbox.enqueue(
                        feature = OutboxFeature.SHIPPING,
                        operation = OutboxOperation.FULFILL_SHIPMENT,
                        payloadJson = payload,
                        warehouseId = null,
                    )
                    _state.update {
                        it.copy(
                            fulfilling = false,
                            queuedOffline = true,
                            successMessage = "Sin red · fulfill encolado para sync",
                            error = null,
                            detail = null,
                            tracking = "",
                            carrier = "",
                            shipMethod = "",
                        )
                    }
                } else {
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
}
