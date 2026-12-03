package com.tecnotactil.smartwms.feature.inventory.data.repository

import com.tecnotactil.smartwms.feature.inventory.data.datasource.remote.InventoryRemoteDataSource
import com.tecnotactil.smartwms.feature.inventory.data.mapper.InventoryMapper
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryQuery
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

class InventoryRepositoryImpl(
    private val remote: InventoryRemoteDataSource,
) : InventoryRepository {
    override suspend fun lookupBarcode(barcode: String): ItemBarcodeLookup =
        InventoryMapper.toBarcodeLookup(remote.lookupBarcode(barcode))

    override suspend fun getOverview(params: InventoryQuery): InventoryPage =
        InventoryMapper.toOverview(
            remote.getOverview(
                warehouseId = params.warehouseId,
                itemId = params.itemId,
                binId = params.binId,
                query = params.query,
                page = params.page,
                perPage = params.perPage,
            ),
        )

    override suspend fun getItemInventory(itemId: Int, params: InventoryQuery): InventoryPage =
        getOverview(params.copy(itemId = itemId))
}
