package com.tecnotactil.smartwms.feature.picking.domain.usecase

import com.tecnotactil.smartwms.feature.picking.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

class CompleteBatchUseCase(
    private val repository: PickingRepository,
) {
    suspend fun execute(batchId: Int): SimpleMessageResult {
        require(batchId > 0) { "batchId must be a positive integer" }
        return repository.completeBatch(batchId)
    }
}
