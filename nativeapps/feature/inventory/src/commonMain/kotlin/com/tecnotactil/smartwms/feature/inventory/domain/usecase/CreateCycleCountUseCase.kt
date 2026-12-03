package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSummary
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

class CreateCycleCountUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(warehouseId: Int, binIds: List<Int>): List<CycleCountSummary> {
        require(warehouseId > 0) { "warehouseId must be a positive integer" }
        require(binIds.isNotEmpty()) { "binIds must contain at least one bin" }
        require(binIds.all { it > 0 }) { "each binId must be a positive integer" }
        require(binIds.toSet().size == binIds.size) { "binIds must not contain duplicates" }
        return repository.createCycleCounts(warehouseId, binIds)
    }
}
