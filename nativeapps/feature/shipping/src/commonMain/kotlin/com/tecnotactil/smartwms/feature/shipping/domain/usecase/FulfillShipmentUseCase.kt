package com.tecnotactil.smartwms.feature.shipping.domain.usecase

import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentInput
import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentResult
import com.tecnotactil.smartwms.feature.shipping.domain.repository.ShippingRepository

class FulfillShipmentUseCase(
    private val repository: ShippingRepository,
) {
    suspend fun execute(input: FulfillShipmentInput): FulfillShipmentResult {
        require(input.soId > 0) { "soId must be a positive integer" }
        val tracking = input.trackingNumber.trim()
        require(tracking.isNotEmpty()) { "tracking_number is required" }
        require(tracking.length <= 255) { "tracking_number max length is 255" }
        val carrier = input.carrier.trim()
        require(carrier.isNotEmpty()) { "carrier is required" }
        require(carrier.length <= 100) { "carrier max length is 100" }
        return repository.fulfill(
            input.copy(
                trackingNumber = tracking,
                carrier = carrier,
                shipMethod = input.shipMethod?.trim()?.takeIf { it.isNotEmpty() },
            ),
        )
    }
}
