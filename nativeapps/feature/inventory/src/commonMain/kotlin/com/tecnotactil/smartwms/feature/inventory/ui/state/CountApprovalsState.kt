package com.tecnotactil.smartwms.feature.inventory.ui.state

import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewAction
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewDecision
import com.tecnotactil.smartwms.feature.inventory.domain.entity.PendingAdjustment
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.ListPendingAdjustmentsUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.ReviewAdjustmentsUseCase
import com.tecnotactil.smartwms.infrastructure.api.toUserMessage
import com.tecnotactil.smartwms.infrastructure.warehouse.WarehouseContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CountApprovalsUiState(
    val loading: Boolean = false,
    val reviewing: Boolean = false,
    val items: List<PendingAdjustment> = emptyList(),
    val total: Int = 0,
    val rejectTargetId: Int? = null,
    val rejectReason: String = "",
    val message: String? = null,
    val error: String? = null,
)

/**
 * Supervisor queue for PENDING inventory adjustments (cycle-count variances).
 * Contracts: GET /api/admin/adjustments/pending, POST /api/admin/adjustments/review.
 * Requires page grant "adjustments" on the backend.
 */
class CountApprovalsState(
    private val listPending: ListPendingAdjustmentsUseCase,
    private val review: ReviewAdjustmentsUseCase,
    private val warehouseContext: WarehouseContext,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(CountApprovalsUiState())
    val state: StateFlow<CountApprovalsUiState> = _state.asStateFlow()

    fun load() {
        if (_state.value.loading || _state.value.reviewing) return
        _state.update { it.copy(loading = true, error = null, message = null) }
        scope.launch {
            try {
                val warehouseId = warehouseContext.requireWarehouseId()
                val page = listPending.execute(warehouseId = warehouseId, page = 1, perPage = 200)
                _state.update {
                    it.copy(
                        loading = false,
                        items = page.adjustments,
                        total = page.total,
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = toUserMessage(e, "No se pudo cargar ajustes pendientes"),
                    )
                }
            }
        }
    }

    fun beginReject(adjustmentId: Int) {
        _state.update {
            it.copy(rejectTargetId = adjustmentId, rejectReason = "", error = null, message = null)
        }
    }

    fun cancelReject() {
        _state.update { it.copy(rejectTargetId = null, rejectReason = "") }
    }

    fun onRejectReasonChange(value: String) {
        _state.update { it.copy(rejectReason = value, error = null) }
    }

    fun approve(adjustmentId: Int) {
        submit(
            listOf(
                AdjustmentReviewDecision(
                    adjustmentId = adjustmentId,
                    action = AdjustmentReviewAction.APPROVE,
                ),
            ),
        )
    }

    fun confirmReject() {
        val id = _state.value.rejectTargetId ?: return
        val reason = _state.value.rejectReason.trim()
        if (reason.isEmpty()) {
            _state.update { it.copy(error = "Motivo de rechazo obligatorio") }
            return
        }
        submit(
            listOf(
                AdjustmentReviewDecision(
                    adjustmentId = id,
                    action = AdjustmentReviewAction.REJECT,
                    rejectionReason = reason,
                ),
            ),
        )
    }

    private fun submit(decisions: List<AdjustmentReviewDecision>) {
        if (_state.value.reviewing || _state.value.loading) return
        _state.update {
            it.copy(reviewing = true, error = null, message = null, rejectTargetId = null, rejectReason = "")
        }
        scope.launch {
            try {
                warehouseContext.requireWarehouseId()
                val result = review.execute(decisions)
                _state.update {
                    it.copy(
                        reviewing = false,
                        message = "Aprobados ${result.approved} · Rechazados ${result.rejected}",
                    )
                }
                // Reload queue after successful review.
                loadAfterReview()
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        reviewing = false,
                        error = toUserMessage(e, "No se pudo revisar el ajuste"),
                    )
                }
            }
        }
    }

    private suspend fun loadAfterReview() {
        try {
            val warehouseId = warehouseContext.requireWarehouseId()
            val page = listPending.execute(warehouseId = warehouseId, page = 1, perPage = 200)
            _state.update {
                it.copy(items = page.adjustments, total = page.total, loading = false)
            }
        } catch (e: Throwable) {
            _state.update {
                it.copy(
                    error = toUserMessage(e, "Revisión ok, pero falló recargar la cola"),
                )
            }
        }
    }
}
