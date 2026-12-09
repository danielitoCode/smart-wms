package com.tecnotactil.smartwms.feature.transfer.domain

import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferBinInfo
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferInput
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferItemInfo
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferResult
import com.tecnotactil.smartwms.feature.transfer.domain.repository.TransferRepository

class FakeTransferRepository : TransferRepository {
    var lastInput: BinTransferInput? = null
    var result: BinTransferResult = sampleResult()
    var error: Throwable? = null

    override suspend fun move(input: BinTransferInput): BinTransferResult {
        lastInput = input
        error?.let { throw it }
        return result
    }

    companion object {
        fun sampleInput(
            itemId: Int = 42,
            fromBinId: Int = 7,
            toBinId: Int = 8,
            quantity: Int = 3,
            reason: String? = "Reorganize",
            lotNumber: String? = null,
        ): BinTransferInput = BinTransferInput(
            itemId = itemId,
            fromBinId = fromBinId,
            toBinId = toBinId,
            quantity = quantity,
            reason = reason,
            lotNumber = lotNumber,
        )

        fun sampleResult(
            transferId: Int = 1001,
            quantityMoved: Int = 3,
        ): BinTransferResult = BinTransferResult(
            transferId = transferId,
            message = "Transfer completed",
            item = BinTransferItemInfo(sku = "SKU-42", itemName = "Widget"),
            fromBin = BinTransferBinInfo(binCode = "A-01", quantity = 7.0),
            toBin = BinTransferBinInfo(binCode = "B-02", quantity = 5.0),
            quantityMoved = quantityMoved,
        )
    }
}
