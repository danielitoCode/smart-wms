package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentInput
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentResult
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

/**
 * Creates an immediate (APPROVED) stock correction.
 * Contract: POST /api/admin/adjustments/direct
 *
 * Floor use: damage / found / lost corrections with a non-blank reason.
 */
class CreateDirectAdjustmentUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(input: DirectAdjustmentInput): DirectAdjustmentResult {
        require(input.itemId > 0) { "itemId must be a positive integer" }
        require(input.binId > 0) { "binId must be a positive integer" }
        require(input.warehouseId > 0) { "warehouseId must be a positive integer" }
        require(input.quantity > 0) { "quantity must be greater than 0" }
        require(input.quantity <= 1_000_000) { "quantity must be at most 1000000" }
        val reason = input.reason.trim()
        require(reason.isNotEmpty()) { "reason must not be blank" }
        return repository.createDirectAdjustment(input.copy(reason = reason))
    }
}
