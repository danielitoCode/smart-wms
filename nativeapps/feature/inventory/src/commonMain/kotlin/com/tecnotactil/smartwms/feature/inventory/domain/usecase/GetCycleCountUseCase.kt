package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountDetail
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

/** GET /api/inventory/cycle-count/{count_id} */
class GetCycleCountUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(countId: Int): CycleCountDetail {
        require(countId > 0) { "countId must be a positive integer" }
        return repository.getCycleCount(countId)
    }
}
