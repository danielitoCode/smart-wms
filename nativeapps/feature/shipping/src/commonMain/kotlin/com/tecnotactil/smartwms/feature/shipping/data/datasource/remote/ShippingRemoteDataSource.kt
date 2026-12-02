package com.tecnotactil.smartwms.feature.shipping.data.datasource.remote

import com.tecnotactil.smartwms.feature.shipping.data.dto.FulfillRequestDto
import com.tecnotactil.smartwms.feature.shipping.data.dto.FulfillResponseDto
import com.tecnotactil.smartwms.feature.shipping.data.dto.ShippingOrderResponseDto
import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentInput
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import io.ktor.http.encodeURLPathPart

class ShippingRemoteDataSource(
    private val api: ApiClient,
) {
    suspend fun loadOrder(barcode: String): ShippingOrderResponseDto {
        val encoded = barcode.encodeURLPathPart()
        return api.get("/api/shipping/order/$encoded")
    }

    suspend fun fulfill(input: FulfillShipmentInput): FulfillResponseDto =
        api.post(
            "/api/shipping/fulfill",
            body = FulfillRequestDto(
                soId = input.soId,
                trackingNumber = input.trackingNumber,
                carrier = input.carrier,
                shipMethod = input.shipMethod,
            ),
        )
}
