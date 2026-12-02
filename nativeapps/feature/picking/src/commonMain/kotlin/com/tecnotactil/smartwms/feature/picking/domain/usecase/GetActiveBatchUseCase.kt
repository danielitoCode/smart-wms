package com.tecnotactil.smartwms.feature.picking.domain.usecase

import com.tecnotactil.smartwms.feature.picking.domain.entity.ActiveBatch
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

class GetActiveBatchUseCase(
    private val repository: PickingRepository,
) {
    suspend fun execute(): ActiveBatch = repository.getActiveBatch()
}
