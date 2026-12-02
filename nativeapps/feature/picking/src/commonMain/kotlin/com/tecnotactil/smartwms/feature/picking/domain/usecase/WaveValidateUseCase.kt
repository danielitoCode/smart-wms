package com.tecnotactil.smartwms.feature.picking.domain.usecase

import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveValidateResult
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

/** POST /api/picking/wave-validate */
class WaveValidateUseCase(
    private val repository: PickingRepository,
) {
    suspend fun execute(soBarcode: String, warehouseId: Int): WaveValidateResult {
        val code = soBarcode.trim()
        require(code.isNotEmpty()) { "so_barcode is required" }
        require(warehouseId > 0) { "warehouse_id must be a positive integer" }
        return repository.waveValidate(code, warehouseId)
    }
}
