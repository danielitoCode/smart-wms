package com.tecnotactil.smartwms.feature.picking.domain.usecase

import com.tecnotactil.smartwms.feature.picking.domain.entity.ShortPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

class ShortPickUseCase(
    private val repository: PickingRepository,
) {
    suspend fun execute(input: ShortPickInput): SimpleMessageResult {
        require(input.pickTaskId > 0) { "pickTaskId must be a positive integer" }
        require(input.quantityAvailable >= 0) { "quantityAvailable must be non-negative" }
        return repository.short(input)
    }
}
