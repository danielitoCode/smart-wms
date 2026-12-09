package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewAction
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewDecision
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ReviewAdjustmentsResult
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

/**
 * Approves or rejects pending inventory adjustments.
 * Contract: POST /api/admin/adjustments/review
 *
 * Domain rules (mirroring Flask schema):
 * - at least one decision
 * - unique adjustmentId values
 * - reject requires non-blank rejectionReason
 */
class ReviewAdjustmentsUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(decisions: List<AdjustmentReviewDecision>): ReviewAdjustmentsResult {
        require(decisions.isNotEmpty()) { "at least one decision is required" }

        val ids = decisions.map { it.adjustmentId }
        require(ids.all { it > 0 }) { "adjustmentId must be a positive integer" }
        require(ids.size == ids.toSet().size) { "duplicate adjustmentId in decisions" }

        val normalized = decisions.map { decision ->
            when (decision.action) {
                AdjustmentReviewAction.APPROVE -> decision.copy(rejectionReason = null)
                AdjustmentReviewAction.REJECT -> {
                    val reason = decision.rejectionReason?.trim().orEmpty()
                    require(reason.isNotEmpty()) {
                        "rejectionReason is required when rejecting an adjustment"
                    }
                    decision.copy(rejectionReason = reason)
                }
            }
        }

        return repository.reviewAdjustments(normalized)
    }
}
