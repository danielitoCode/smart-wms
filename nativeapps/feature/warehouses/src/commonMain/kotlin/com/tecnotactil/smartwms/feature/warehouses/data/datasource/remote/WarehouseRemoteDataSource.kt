package com.tecnotactil.smartwms.feature.warehouses.data.datasource.remote

import com.tecnotactil.smartwms.feature.warehouses.data.dto.WarehouseListItemDto
import com.tecnotactil.smartwms.feature.warehouses.data.dto.WarehouseListResponseDto
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

class WarehouseRemoteDataSource(
    private val api: ApiClient,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun listActive(): List<WarehouseListItemDto> {
        // Response may be a bare array or { warehouses|items|data: [...] }
        val text: String = api.get("/api/warehouses/list")
        return parseList(text)
    }

    private fun parseList(text: String): List<WarehouseListItemDto> {
        val element = json.parseToJsonElement(text)
        when (element) {
            is JsonArray -> return element.map {
                json.decodeFromJsonElement(WarehouseListItemDto.serializer(), it)
            }
            is JsonObject -> {
                val arr = element["warehouses"] ?: element["items"] ?: element["data"]
                if (arr is JsonArray) {
                    return arr.map {
                        json.decodeFromJsonElement(WarehouseListItemDto.serializer(), it)
                    }
                }
            }
            else -> Unit
        }
        return emptyList()
    }
}
