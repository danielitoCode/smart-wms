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
