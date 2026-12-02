package com.tecnotactil.smartwms.feature.shipping.domain.repository

import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentInput
import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentResult
import com.tecnotactil.smartwms.feature.shipping.domain.entity.ShippingOrderDetail

interface ShippingRepository {
    suspend fun loadOrder(barcode: String): ShippingOrderDetail
    suspend fun fulfill(input: FulfillShipmentInput): FulfillShipmentResult
}
