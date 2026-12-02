package com.tecnotactil.smartwms.feature.picking.domain.usecase

import com.tecnotactil.smartwms.feature.picking.domain.entity.PickTask
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

class GetNextPickTaskUseCase(
    private val repository: PickingRepository,
) {
    suspend fun execute(batchId: Int): PickTask? {
        require(batchId > 0) { "batchId must be a positive integer" }
        return repository.getNextTask(batchId)
    }
}
