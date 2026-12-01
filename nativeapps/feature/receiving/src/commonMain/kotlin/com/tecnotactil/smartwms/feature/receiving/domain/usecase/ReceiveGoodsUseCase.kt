package com.tecnotactil.smartwms.feature.receiving.domain.usecase

import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveLineInput
import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveResult
import com.tecnotactil.smartwms.feature.receiving.domain.repository.ReceivingRepository

/** Mirrors webapp ReceiveGoodsUseCase — POST /api/receiving/receive */
class ReceiveGoodsUseCase(
    private val repository: ReceivingRepository,
) {
    suspend fun execute(poId: Int, items: List<ReceiveLineInput>): ReceiveResult {
        require(poId > 0) { "poId must be a positive integer" }
        require(items.isNotEmpty()) { "items must not be empty" }
        for (item in items) {
            require(item.itemId > 0) { "itemId must be a positive integer" }
            require(item.quantity > 0) { "quantity must be greater than 0" }
            require(item.binId > 0) { "binId must be a positive integer" }
        }
        return repository.receive(poId, items)
    }
}
