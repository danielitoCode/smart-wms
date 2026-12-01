package com.tecnotactil.smartwms.feature.warehouses.domain.repository

import com.tecnotactil.smartwms.feature.warehouses.domain.entity.Warehouse

interface WarehouseRepository {
    /** GET /api/warehouses/list */
    suspend fun listActive(): List<Warehouse>
}
