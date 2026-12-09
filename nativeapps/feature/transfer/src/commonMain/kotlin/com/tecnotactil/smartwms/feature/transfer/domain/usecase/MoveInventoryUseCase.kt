package com.tecnotactil.smartwms.feature.transfer.domain.usecase

import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferInput
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferResult
import com.tecnotactil.smartwms.feature.transfer.domain.repository.TransferRepository

/**
 * Executes a same-warehouse bin-to-bin stock move.
 * Mirrors Flask [MoveRequest] constraints before hitting the repository.
 */
class MoveInventoryUseCase(
    private val repository: TransferRepository,
) {
    suspend fun execute(input: BinTransferInput): BinTransferResult {
        require(input.itemId > 0) { "itemId must be a positive integer" }
        require(input.fromBinId > 0) { "fromBinId must be a positive integer" }
        require(input.toBinId > 0) { "toBinId must be a positive integer" }
        require(input.fromBinId != input.toBinId) {
            "fromBinId and toBinId must be different"
        }
        require(input.quantity in 1..100_000) {
            "quantity must be between 1 and 100000"
        }

        val reason = input.reason?.trim()?.takeIf { it.isNotEmpty() }
        if (reason != null) {
            require(reason.length <= 500) { "reason must be at most 500 characters" }
        }

        val lot = input.lotNumber?.trim()?.takeIf { it.isNotEmpty() }
        if (lot != null) {
            require(lot.length <= 100) { "lotNumber must be at most 100 characters" }
        }

        return repository.move(
            input.copy(
                reason = reason,
                lotNumber = lot,
            ),
        )
    }
}
