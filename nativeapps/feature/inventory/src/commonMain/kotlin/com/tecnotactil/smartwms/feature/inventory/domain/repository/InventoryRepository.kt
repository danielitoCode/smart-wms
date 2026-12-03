package com.tecnotactil.smartwms.feature.inventory.domain.repository

import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryQuery
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup

interface InventoryRepository {
    suspend fun lookupBarcode(barcode: String): ItemBarcodeLookup
    suspend fun getOverview(params: InventoryQuery = InventoryQuery()): InventoryPage
    suspend fun getItemInventory(itemId: Int, params: InventoryQuery = InventoryQuery()): InventoryPage
}
