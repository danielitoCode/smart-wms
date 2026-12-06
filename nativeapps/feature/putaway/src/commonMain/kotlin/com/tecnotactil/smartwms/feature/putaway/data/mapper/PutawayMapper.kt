package com.tecnotactil.smartwms.feature.putaway.data.mapper

import com.tecnotactil.smartwms.feature.putaway.data.dto.ConfirmPutawayResponseDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.PendingPutawayItemDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.SuggestResponseDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.SuggestedBinDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.UpdatePreferredResponseDto
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayResult
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PendingPutawayItem
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PutawaySuggestion
import com.tecnotactil.smartwms.feature.putaway.domain.entity.SuggestedBin
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredResult

object PutawayMapper {
    fun toPending(dto: PendingPutawayItemDto) = PendingPutawayItem(
        inventoryId = dto.inventoryId,
        itemId = dto.itemId,
        sku = dto.sku,
        itemName = dto.itemName,
        quantity = dto.quantity,
        binId = dto.binId,
        binCode = dto.binCode,
        lotNumber = dto.lotNumber,
    )

    fun toBin(dto: SuggestedBinDto?): SuggestedBin? =
        dto?.let {
            SuggestedBin(
                binId = it.binId,
                binCode = it.binCode,
                binBarcode = it.binBarcode,
                zoneName = it.zoneName,
                priority = it.priority,
            )
        }

    fun toSuggestion(dto: SuggestResponseDto) = PutawaySuggestion(
        itemId = dto.itemId,
        sku = dto.sku,
        itemName = dto.itemName,
        preferredBin = toBin(dto.preferredBin),
        suggestedBin = toBin(dto.suggestedBin),
    )

    fun toConfirmResult(dto: ConfirmPutawayResponseDto) = ConfirmPutawayResult(
        message = dto.message,
        transferId = dto.transferId,
        item = dto.item,
        fromBin = dto.fromBin,
        toBin = dto.toBin,
        quantity = dto.quantity,
    )

    fun toUpdatePreferredResult(dto: UpdatePreferredResponseDto) = UpdatePreferredResult(
        message = dto.message,
        itemId = dto.itemId,
        binId = dto.binId,
        binCode = dto.binCode,
    )
}
