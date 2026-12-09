package com.tecnotactil.smartwms.feature.transfer.data.datasource.remote

import com.tecnotactil.smartwms.feature.transfer.data.dto.MoveRequestDto
import com.tecnotactil.smartwms.feature.transfer.data.dto.MoveResponseDto
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferInput
import com.tecnotactil.smartwms.infrastructure.api.ApiClient

class TransferRemoteDataSource(
    private val api: ApiClient,
) {
    suspend fun move(input: BinTransferInput): MoveResponseDto =
        api.post(
            "/api/transfers/move",
            body = MoveRequestDto(
                itemId = input.itemId,
                fromBinId = input.fromBinId,
                toBinId = input.toBinId,
                quantity = input.quantity,
                reason = input.reason,
                lotNumber = input.lotNumber,
            ),
        )
}
