package com.tecnotactil.smartwms.feature.packing.domain.usecase

import com.tecnotactil.smartwms.feature.packing.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.packing.domain.entity.VerifyPackInput
import com.tecnotactil.smartwms.feature.packing.domain.repository.PackingRepository

class VerifyPackItemUseCase(
    private val repository: PackingRepository,
) {
    suspend fun execute(input: VerifyPackInput): SimpleMessageResult {
        require(input.soId > 0) { "soId must be a positive integer" }
        val barcode = input.scannedBarcode.trim()
        require(barcode.isNotEmpty()) { "scannedBarcode is required" }
        require(input.quantity > 0) { "quantity must be greater than 0" }
        return repository.verify(input.copy(scannedBarcode = barcode))
    }
}
