package com.tecnotactil.smartwms.feature.packing.domain.usecase

import com.tecnotactil.smartwms.feature.packing.domain.entity.PackingOrderDetail
import com.tecnotactil.smartwms.feature.packing.domain.repository.PackingRepository

class LoadPackingOrderUseCase(
    private val repository: PackingRepository,
) {
    suspend fun execute(barcode: String): PackingOrderDetail {
        val code = barcode.trim()
        require(code.isNotEmpty()) { "barcode is required" }
        return repository.loadOrder(code)
    }
}
