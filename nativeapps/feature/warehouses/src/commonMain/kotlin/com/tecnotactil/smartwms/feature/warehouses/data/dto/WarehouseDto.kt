package com.tecnotactil.smartwms.feature.warehouses.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WarehouseListItemDto(
    val id: Int? = null,
    @SerialName("warehouse_id") val warehouseId: Int? = null,
    val name: String? = null,
    @SerialName("warehouse_name") val warehouseName: String? = null,
    val code: String? = null,
    @SerialName("warehouse_code") val warehouseCode: String? = null,
    val active: Boolean? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
)

@Serializable
data class WarehouseListResponseDto(
    val warehouses: List<WarehouseListItemDto>? = null,
    val items: List<WarehouseListItemDto>? = null,
    val data: List<WarehouseListItemDto>? = null,
)
