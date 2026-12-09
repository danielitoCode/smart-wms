package com.tecnotactil.smartwms.feature.transfer.domain.repository

import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferInput
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferResult

interface TransferRepository {
    /** POST /api/transfers/move */
    suspend fun move(input: BinTransferInput): BinTransferResult
}
