package com.tecnotactil.smartwms.feature.picking.domain.usecase

import com.tecnotactil.smartwms.feature.picking.domain.entity.CreateBatchResult
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

/** POST /api/picking/create-batch */
class CreateBatchUseCase(
    private val repository: PickingRepository,
) {
    suspend fun execute(soIdentifiers: List<String>, warehouseId: Int): CreateBatchResult {
        val ids = soIdentifiers.map { it.trim() }.filter { it.isNotEmpty() }
        require(ids.isNotEmpty()) {
            "so_identifiers must contain at least one SO number or barcode"
        }
        require(warehouseId > 0) { "warehouse_id must be a positive integer" }
        return repository.createBatch(ids, warehouseId)
    }
}
