package com.tecnotactil.smartwms.feature.putaway.domain.usecase

import com.tecnotactil.smartwms.feature.putaway.domain.entity.PendingPutawayItem
import com.tecnotactil.smartwms.feature.putaway.domain.repository.PutawayRepository

class ListPendingPutawayUseCase(
    private val repository: PutawayRepository,
) {
    suspend fun execute(warehouseId: Int): List<PendingPutawayItem> {
        require(warehouseId > 0) { "warehouseId must be a positive integer" }
        return repository.listPending(warehouseId)
    }
}
