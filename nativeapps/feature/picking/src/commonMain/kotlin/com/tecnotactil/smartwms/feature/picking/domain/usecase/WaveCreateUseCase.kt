package com.tecnotactil.smartwms.feature.picking.domain.usecase

import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveCreateResult
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

/** POST /api/picking/wave-create */
class WaveCreateUseCase(
    private val repository: PickingRepository,
) {
    suspend fun execute(soIds: List<Int>, warehouseId: Int): WaveCreateResult {
        require(soIds.isNotEmpty()) { "so_ids must not be empty" }
        require(soIds.all { it > 0 }) { "each so_id must be a positive integer" }
        require(warehouseId > 0) { "warehouse_id must be a positive integer" }
        return repository.waveCreate(soIds, warehouseId)
    }
}
