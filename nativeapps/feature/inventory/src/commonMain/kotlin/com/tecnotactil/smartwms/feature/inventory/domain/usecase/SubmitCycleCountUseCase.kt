package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.canSubmitCycleCount
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

class SubmitCycleCountUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(countId: Int, lines: List<CycleCountSubmitLine>): CycleCountSubmitResult {
        require(countId > 0) { "countId must be a positive integer" }
        require(lines.isNotEmpty()) { "lines must not be empty" }

        val normalLineIds = mutableSetOf<Int>()
        val unexpectedItemIds = mutableSetOf<Int>()

        for (line in lines) {
            require(line.countedQuantity in 0..1_000_000) {
                "countedQuantity must be an integer between 0 and 1000000"
            }
            when (line) {
                is CycleCountSubmitLine.Expected -> {
                    require(line.countLineId > 0) { "countLineId must be a positive integer" }
                    require(line.countLineId !in normalLineIds) {
                        "lines must not contain duplicate countLineIds"
                    }
                    normalLineIds.add(line.countLineId)
                }
                is CycleCountSubmitLine.Unexpected -> {
                    require(line.itemId > 0) { "itemId must be a positive integer for unexpected lines" }
                    require(line.sku == null || line.sku.length <= 128) {
                        "sku must not exceed 128 characters"
                    }
                    require(line.itemId !in unexpectedItemIds) {
                        "unexpected lines must not contain duplicate itemIds"
                    }
                    unexpectedItemIds.add(line.itemId)
                }
            }
        }

        val detail = repository.getCycleCount(countId)
        val snapshotItemIds = detail.lines.map { it.itemId }.toSet()
        for (itemId in unexpectedItemIds) {
            require(itemId !in snapshotItemIds) {
                "unexpected itemIds must not duplicate items already present in the count snapshot"
            }
        }
        require(canSubmitCycleCount(detail.status)) {
            "Cycle count status is ${detail.status}, cannot submit"
        }

        return repository.submitCycleCount(countId, lines)
    }
}
