package com.tecnotactil.smartwms.feature.transfer.domain.entity

/**
 * Floor bin-to-bin inventory move.
 * Contract: POST /api/transfers/move ([MoveRequest] on Flask).
 * Cross-warehouse is rejected by the backend (400).
 */
data class BinTransferInput(
    val itemId: Int,
    val fromBinId: Int,
    val toBinId: Int,
    val quantity: Int,
    val reason: String? = null,
    val lotNumber: String? = null,
)

data class BinTransferItemInfo(
    val sku: String,
    val itemName: String,
)

data class BinTransferBinInfo(
    val binCode: String,
    /** Source remaining on-hand after move, or destination new on-hand. */
    val quantity: Double,
)

data class BinTransferResult(
    val transferId: Int,
    val message: String,
    val item: BinTransferItemInfo,
    val fromBin: BinTransferBinInfo,
    val toBin: BinTransferBinInfo,
    val quantityMoved: Int,
)
