package com.tecnotactil.smartwms.feature.shipping.domain.usecase

import com.tecnotactil.smartwms.feature.shipping.domain.entity.ShippingOrderDetail
import com.tecnotactil.smartwms.feature.shipping.domain.repository.ShippingRepository

class LoadShippingOrderUseCase(
    private val repository: ShippingRepository,
) {
    suspend fun execute(barcode: String): ShippingOrderDetail {
        val code = barcode.trim()
        require(code.isNotEmpty()) { "barcode is required" }
        return repository.loadOrder(code)
    }
}
