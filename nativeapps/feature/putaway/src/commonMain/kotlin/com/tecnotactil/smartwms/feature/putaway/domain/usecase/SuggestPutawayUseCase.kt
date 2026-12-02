package com.tecnotactil.smartwms.feature.putaway.domain.usecase

import com.tecnotactil.smartwms.feature.putaway.domain.entity.PutawaySuggestion
import com.tecnotactil.smartwms.feature.putaway.domain.repository.PutawayRepository

class SuggestPutawayUseCase(
    private val repository: PutawayRepository,
) {
    suspend fun execute(itemId: Int): PutawaySuggestion {
        require(itemId > 0) { "itemId must be a positive integer" }
        return repository.suggest(itemId)
    }
}
