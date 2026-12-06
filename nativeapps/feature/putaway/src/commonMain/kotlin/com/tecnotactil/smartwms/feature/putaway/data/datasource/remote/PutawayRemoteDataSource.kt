package com.tecnotactil.smartwms.feature.putaway.data.datasource.remote

import com.tecnotactil.smartwms.feature.putaway.data.dto.ConfirmPutawayRequestDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.ConfirmPutawayResponseDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.PendingPutawayItemDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.SuggestResponseDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.UpdatePreferredRequestDto
import com.tecnotactil.smartwms.feature.putaway.data.dto.UpdatePreferredResponseDto
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredInput
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

class PutawayRemoteDataSource(
    private val api: ApiClient,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun listPending(warehouseId: Int): List<PendingPutawayItemDto> {
        val element: JsonElement = api.get("/api/putaway/pending/$warehouseId")
        return when (element) {
            is JsonArray -> element.map {
                json.decodeFromJsonElement(PendingPutawayItemDto.serializer(), it)
            }
            is JsonObject -> {
                val arr = element["pending_items"] ?: element["items"]
                if (arr is JsonArray) {
                    arr.map {
                        json.decodeFromJsonElement(PendingPutawayItemDto.serializer(), it)
                    }
                } else emptyList()
            }
            else -> emptyList()
        }
    }

    suspend fun suggest(itemId: Int): SuggestResponseDto =
        api.get("/api/putaway/suggest/$itemId")

    suspend fun confirm(input: ConfirmPutawayInput): ConfirmPutawayResponseDto =
        api.post(
            "/api/putaway/confirm",
            body = ConfirmPutawayRequestDto(
                itemId = input.itemId,
                fromBinId = input.fromBinId,
                toBinId = input.toBinId,
                quantity = input.quantity,
                lotNumber = input.lotNumber,
            ),
        )

    suspend fun updatePreferred(input: UpdatePreferredInput): UpdatePreferredResponseDto =
        api.post(
            "/api/putaway/update-preferred",
            body = UpdatePreferredRequestDto(
                itemId = input.itemId,
                binId = input.binId,
                setAsPrimary = input.setAsPrimary,
            ),
        )
}
