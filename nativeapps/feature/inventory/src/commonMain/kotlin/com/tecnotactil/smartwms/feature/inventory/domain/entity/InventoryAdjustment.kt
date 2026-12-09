package com.tecnotactil.smartwms.feature.inventory.domain.entity

/**
 * Floor/admin stock correction applied via POST /api/admin/adjustments/direct.
 * Signed quantity_change is authoritative on the server (ADD → +, REMOVE → −).
 */
enum class InventoryAdjustmentType {
    ADD,
    REMOVE,
}

enum class InventoryAdjustmentStatus {
    PENDING,
    APPROVED,
    REJECTED,
}

data class DirectAdjustmentInput(
    val itemId: Int,
    val binId: Int,
    val warehouseId: Int,
    val type: InventoryAdjustmentType,
    val quantity: Int,
    val reason: String,
)

data class DirectAdjustmentResult(
    val adjustmentId: Int,
    val status: InventoryAdjustmentStatus,
    val quantityChange: Int,
    val message: String? = null,
)

/**
 * Pending adjustment from GET /api/admin/adjustments/pending.
 * Often originates from a cycle-count variance (`cycleCountId` non-null).
 */
data class PendingAdjustment(
    val adjustmentId: Int,
    val itemId: Int,
    val binId: Int,
    val warehouseId: Int,
    val quantityChange: Double,
    val expectedQuantity: Double? = null,
    val countedQuantity: Double? = null,
    val reasonCode: String? = null,
    val reasonDetail: String? = null,
    val status: InventoryAdjustmentStatus = InventoryAdjustmentStatus.PENDING,
    val adjustedBy: String? = null,
    val adjustedAt: String? = null,
    val cycleCountId: Int? = null,
    val sku: String? = null,
    val itemName: String? = null,
    val binCode: String? = null,
)

data class PendingAdjustmentsPage(
    val adjustments: List<PendingAdjustment>,
    val total: Int,
    val page: Int,
    val perPage: Int,
    val pages: Int,
)

enum class AdjustmentReviewAction {
    APPROVE,
    REJECT,
}

/**
 * One decision for POST /api/admin/adjustments/review.
 * Reject requires non-blank [rejectionReason] (enforced in use case).
 */
data class AdjustmentReviewDecision(
    val adjustmentId: Int,
    val action: AdjustmentReviewAction,
    val rejectionReason: String? = null,
)

data class ReviewAdjustmentsResult(
    val approved: Int,
    val rejected: Int,
)
