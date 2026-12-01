package com.tecnotactil.smartwms.feature.receiving.domain.usecase

import com.tecnotactil.smartwms.feature.receiving.domain.entity.CancelReceiptsResult
import com.tecnotactil.smartwms.feature.receiving.domain.repository.ReceivingRepository

/** Mirrors webapp CancelReceiptsUseCase — POST /api/receiving/cancel */
class CancelReceiptsUseCase(
    private val repository: ReceivingRepository,
) {
    suspend fun execute(poId: Int, receiptIds: List<Int>): CancelReceiptsResult {
        require(poId > 0) { "poId must be a positive integer" }
        require(receiptIds.isNotEmpty()) { "receiptIds must not be empty" }
        require(receiptIds.all { it > 0 }) { "each receiptId must be a positive integer" }
        return repository.cancelReceipts(poId, receiptIds)
    }
}
