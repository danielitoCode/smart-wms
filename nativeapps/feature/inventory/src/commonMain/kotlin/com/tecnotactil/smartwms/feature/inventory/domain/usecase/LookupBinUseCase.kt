package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.BinLookup
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

class LookupBinUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(barcodeOrCode: String): BinLookup {
        val normalized = barcodeOrCode.trim()
        require(normalized.isNotEmpty()) { "bin barcode/code is required" }
        require(normalized.length <= 128) { "bin barcode/code cannot exceed 128 characters" }
        return repository.lookupBin(normalized)
    }
}
