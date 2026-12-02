package com.tecnotactil.smartwms.feature.packing.data.datasource.remote

import com.tecnotactil.smartwms.feature.packing.data.dto.CompletePackRequestDto
import com.tecnotactil.smartwms.feature.packing.data.dto.MessageDto
import com.tecnotactil.smartwms.feature.packing.data.dto.PackingOrderResponseDto
import com.tecnotactil.smartwms.feature.packing.data.dto.VerifyPackRequestDto
import com.tecnotactil.smartwms.feature.packing.domain.entity.VerifyPackInput
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import io.ktor.http.encodeURLPathPart

class PackingRemoteDataSource(
    private val api: ApiClient,
) {
    suspend fun loadOrder(barcode: String): PackingOrderResponseDto {
        val encoded = barcode.encodeURLPathPart()
        return api.get("/api/packing/order/$encoded")
    }

    suspend fun verify(input: VerifyPackInput): MessageDto =
        api.post(
            "/api/packing/verify",
            body = VerifyPackRequestDto(
                soId = input.soId,
                scannedBarcode = input.scannedBarcode,
                quantity = input.quantity,
            ),
        )

    suspend fun complete(soId: Int): MessageDto =
        api.post("/api/packing/complete", body = CompletePackRequestDto(soId = soId))
}
