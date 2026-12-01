package com.tecnotactil.smartwms.feature.warehouses.data.repository

import com.tecnotactil.smartwms.feature.warehouses.data.datasource.remote.WarehouseRemoteDataSource
import com.tecnotactil.smartwms.feature.warehouses.data.mapper.WarehouseMapper
import com.tecnotactil.smartwms.feature.warehouses.domain.entity.Warehouse
import com.tecnotactil.smartwms.feature.warehouses.domain.repository.WarehouseRepository

class WarehouseRepositoryImpl(
    private val remote: WarehouseRemoteDataSource,
) : WarehouseRepository {
    override suspend fun listActive(): List<Warehouse> =
        remote.listActive()
            .map(WarehouseMapper::toWarehouse)
            .filter { it.id > 0 && it.active }
}
