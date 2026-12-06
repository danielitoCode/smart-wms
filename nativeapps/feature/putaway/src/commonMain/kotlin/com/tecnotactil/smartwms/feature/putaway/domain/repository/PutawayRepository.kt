package com.tecnotactil.smartwms.feature.putaway.domain.repository

import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayResult
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PendingPutawayItem
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PutawaySuggestion
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredResult

interface PutawayRepository {
    /** GET /api/putaway/pending/{warehouse_id} */
    suspend fun listPending(warehouseId: Int): List<PendingPutawayItem>

    /** GET /api/putaway/suggest/{item_id} */
    suspend fun suggest(itemId: Int): PutawaySuggestion

    /** POST /api/putaway/confirm */
    suspend fun confirm(input: ConfirmPutawayInput): ConfirmPutawayResult

    /** POST /api/putaway/update-preferred */
    suspend fun updatePreferred(input: UpdatePreferredInput): UpdatePreferredResult
}
