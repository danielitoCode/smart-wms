package com.tecnotactil.smartwms.feature.warehouses.data.mapper

import com.tecnotactil.smartwms.feature.warehouses.data.dto.WarehouseListItemDto
import com.tecnotactil.smartwms.feature.warehouses.domain.entity.Warehouse

object WarehouseMapper {
    fun toWarehouse(dto: WarehouseListItemDto): Warehouse =
        Warehouse(
            id = dto.id ?: dto.warehouseId ?: 0,
            code = dto.code ?: dto.warehouseCode ?: "",
            name = dto.name ?: dto.warehouseName ?: "",
            active = dto.active ?: dto.isActive ?: true,
        )
}
