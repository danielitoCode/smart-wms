package com.tecnotactil.smartwms.feature.putaway.domain.usecase

import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredResult
import com.tecnotactil.smartwms.feature.putaway.domain.repository.PutawayRepository

/** POST /api/putaway/update-preferred — set primary preferred bin for an item. */
class UpdatePreferredBinUseCase(
    private val repository: PutawayRepository,
) {
    suspend fun execute(input: UpdatePreferredInput): UpdatePreferredResult {
        require(input.itemId > 0) { "itemId must be a positive integer" }
        require(input.binId > 0) { "binId must be a positive integer" }
        return repository.updatePreferred(input)
    }
}
