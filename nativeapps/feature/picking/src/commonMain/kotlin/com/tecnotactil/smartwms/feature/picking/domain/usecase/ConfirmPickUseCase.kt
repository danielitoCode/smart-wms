package com.tecnotactil.smartwms.feature.picking.domain.usecase

import com.tecnotactil.smartwms.feature.picking.domain.entity.ConfirmPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

class ConfirmPickUseCase(
    private val repository: PickingRepository,
) {
    suspend fun execute(input: ConfirmPickInput): SimpleMessageResult {
        require(input.pickTaskId > 0) { "pickTaskId must be a positive integer" }
        val barcode = input.scannedBarcode.trim()
        require(barcode.isNotEmpty()) { "scannedBarcode is required" }
        require(input.quantityPicked > 0) { "quantityPicked must be greater than 0" }
        return repository.confirm(input.copy(scannedBarcode = barcode))
    }
}
