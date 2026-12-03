package com.tecnotactil.smartwms.feature.putaway.data.repository

import com.tecnotactil.smartwms.feature.putaway.data.datasource.remote.PutawayRemoteDataSource
import com.tecnotactil.smartwms.feature.putaway.data.mapper.PutawayMapper
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayResult
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PendingPutawayItem
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PutawaySuggestion
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredResult
import com.tecnotactil.smartwms.feature.putaway.domain.repository.PutawayRepository

class PutawayRepositoryImpl(
    private val remote: PutawayRemoteDataSource,
) : PutawayRepository {
    override suspend fun listPending(warehouseId: Int): List<PendingPutawayItem> =
        remote.listPending(warehouseId).map(PutawayMapper::toPending)

    override suspend fun suggest(itemId: Int): PutawaySuggestion =
        PutawayMapper.toSuggestion(remote.suggest(itemId))

    override suspend fun confirm(input: ConfirmPutawayInput): ConfirmPutawayResult =
        PutawayMapper.toConfirmResult(remote.confirm(input))

    override suspend fun updatePreferred(input: UpdatePreferredInput): UpdatePreferredResult =
        PutawayMapper.toUpdatePreferredResult(remote.updatePreferred(input))
}
