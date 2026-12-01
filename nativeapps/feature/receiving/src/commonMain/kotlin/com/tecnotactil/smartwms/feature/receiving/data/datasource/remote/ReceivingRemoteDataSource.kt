package com.tecnotactil.smartwms.feature.receiving.data.datasource.remote

import com.tecnotactil.smartwms.feature.receiving.data.dto.CancelRequestDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.CancelResponseDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.PurchaseOrderLookupDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.ReceiveItemDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.ReceiveRequestDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.ReceiveResponseDto
import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveLineInput
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import io.ktor.http.encodeURLPathPart

class ReceivingRemoteDataSource(
    private val api: ApiClient,
) {
    suspend fun lookupByBarcode(barcode: String): PurchaseOrderLookupDto {
        val encoded = barcode.encodeURLPathPart()
        return api.get("/api/receiving/po/$encoded")
    }

    suspend fun receive(poId: Int, items: List<ReceiveLineInput>): ReceiveResponseDto {
        val body = ReceiveRequestDto(
            poId = poId,
            items = items.map { item ->
                ReceiveItemDto(
                    itemId = item.itemId,
                    quantity = item.quantity,
                    binId = item.binId,
                    lotNumber = item.lotNumber?.takeIf { it.isNotBlank() },
                )
            },
        )
        return api.post("/api/receiving/receive", body = body)
    }

    suspend fun cancelReceipts(poId: Int, receiptIds: List<Int>): CancelResponseDto {
        return api.post(
            "/api/receiving/cancel",
            body = CancelRequestDto(poId = poId, receiptIds = receiptIds),
        )
    }
}
