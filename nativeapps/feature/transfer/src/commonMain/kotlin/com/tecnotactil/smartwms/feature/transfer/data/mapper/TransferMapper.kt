package com.tecnotactil.smartwms.feature.transfer.data.mapper

import com.tecnotactil.smartwms.feature.transfer.data.dto.MoveResponseDto
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferBinInfo
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferItemInfo
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferResult

object TransferMapper {
    fun toResult(dto: MoveResponseDto): BinTransferResult =
        BinTransferResult(
            transferId = dto.transferId,
            message = dto.message,
            item = BinTransferItemInfo(
                sku = dto.item.sku,
                itemName = dto.item.itemName,
            ),
            fromBin = BinTransferBinInfo(
                binCode = dto.fromBin.binCode,
                quantity = dto.fromBin.remainingQuantity,
            ),
            toBin = BinTransferBinInfo(
                binCode = dto.toBin.binCode,
                quantity = dto.toBin.newQuantity,
            ),
            quantityMoved = dto.quantityMoved,
        )
}
