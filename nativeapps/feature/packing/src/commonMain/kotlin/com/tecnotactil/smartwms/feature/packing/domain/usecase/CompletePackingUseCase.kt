package com.tecnotactil.smartwms.feature.packing.domain.usecase

import com.tecnotactil.smartwms.feature.packing.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.packing.domain.repository.PackingRepository

class CompletePackingUseCase(
    private val repository: PackingRepository,
) {
    suspend fun execute(soId: Int): SimpleMessageResult {
        require(soId > 0) { "soId must be a positive integer" }
        return repository.complete(soId)
    }
}
