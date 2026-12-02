package com.tecnotactil.smartwms.feature.putaway.domain.usecase

import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayResult
import com.tecnotactil.smartwms.feature.putaway.domain.repository.PutawayRepository

class ConfirmPutawayUseCase(
    private val repository: PutawayRepository,
) {
    suspend fun execute(input: ConfirmPutawayInput): ConfirmPutawayResult {
        require(input.itemId > 0) { "itemId must be a positive integer" }
        require(input.fromBinId > 0) { "fromBinId must be a positive integer" }
        require(input.toBinId > 0) { "toBinId must be a positive integer" }
        require(input.fromBinId != input.toBinId) { "toBinId must differ from fromBinId" }
        require(input.quantity > 0) { "quantity must be greater than 0" }
        return repository.confirm(
            input.copy(lotNumber = input.lotNumber?.trim()?.takeIf { it.isNotEmpty() }),
        )
    }
}
