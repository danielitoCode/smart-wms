package com.tecnotactil.smartwms.feature.warehouses.data.datasource.remote

import com.tecnotactil.smartwms.feature.warehouses.data.dto.WarehouseListItemDto
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

class WarehouseRemoteDataSource(
    private val api: ApiClient,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun listActive(): List<WarehouseListItemDto> {
        val element: JsonElement = api.get("/api/warehouses/list")
        return when (element) {
            is JsonArray -> element.map {
                json.decodeFromJsonElement(WarehouseListItemDto.serializer(), it)
            }
            is JsonObject -> {
                val arr = element["warehouses"] ?: element["items"] ?: element["data"]
                if (arr is JsonArray) {
                    arr.map {
                        json.decodeFromJsonElement(WarehouseListItemDto.serializer(), it)
                    }
                } else {
                    emptyList()
                }
            }
            else -> emptyList()
        }
    }
}
