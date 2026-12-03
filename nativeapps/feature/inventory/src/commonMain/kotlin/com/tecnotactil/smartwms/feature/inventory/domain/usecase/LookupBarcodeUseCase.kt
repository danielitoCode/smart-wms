package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

class LookupBarcodeUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(barcode: String): ItemBarcodeLookup {
        val normalized = barcode.trim()
        require(normalized.isNotEmpty()) { "item barcode is required" }
        require(normalized.length <= 128) { "item barcode cannot exceed 128 characters" }
        return repository.lookupBarcode(normalized)
    }
}
