package com.tecnotactil.smartwms.feature.warehouses.domain.usecase

import com.tecnotactil.smartwms.feature.warehouses.domain.entity.Warehouse
import com.tecnotactil.smartwms.feature.warehouses.domain.repository.WarehouseRepository

class ListWarehousesUseCase(
    private val repository: WarehouseRepository,
) {
    suspend fun execute(): List<Warehouse> = repository.listActive()
}
