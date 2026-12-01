package com.tecnotactil.smartwms.feature.receiving.domain.usecase

import com.tecnotactil.smartwms.feature.receiving.domain.entity.PurchaseOrderDetail
import com.tecnotactil.smartwms.feature.receiving.domain.repository.ReceivingRepository

class LookupPurchaseOrderUseCase(
    private val repository: ReceivingRepository,
) {
    suspend fun execute(barcode: String): PurchaseOrderDetail {
        val code = barcode.trim()
        require(code.isNotEmpty()) { "barcode is required" }
        return repository.lookupByBarcode(code)
    }
}
