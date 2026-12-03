package com.tecnotactil.smartwms.feature.inventory.data.mapper

import com.tecnotactil.smartwms.feature.inventory.data.dto.InventoryOverviewDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.InventoryRowDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.ItemBarcodeLookupDto
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryStock
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemStockLocation

object InventoryMapper {
    fun toStock(dto: InventoryRowDto): InventoryStock =
        InventoryStock(
            inventoryId = dto.inventoryId,
            itemId = dto.itemId,
            binId = dto.binId,
            warehouseId = dto.warehouseId,
            quantityOnHand = dto.quantityOnHand,
            quantityAllocated = dto.quantityAllocated,
            quantityAvailable = dto.quantityAvailable,
            committedToOrders = dto.committedToOrders,
            lotNumber = dto.lotNumber,
            sku = dto.sku,
            itemName = dto.itemName,
            binCode = dto.binCode,
            zoneName = dto.zoneName,
            lastCountedAt = dto.lastCountedAt,
        )

    fun toOverview(dto: InventoryOverviewDto): InventoryPage =
        InventoryPage(
            items = dto.inventory.map(::toStock),
            page = dto.page,
            perPage = dto.perPage,
            total = dto.total,
            pages = dto.pages,
        )

    fun toBarcodeLookup(dto: ItemBarcodeLookupDto): ItemBarcodeLookup =
        ItemBarcodeLookup(
            itemId = dto.item.itemId,
            sku = dto.item.sku,
            itemName = dto.item.itemName,
            upc = dto.item.upc,
            locations = dto.locations.map { loc ->
                ItemStockLocation(
                    binId = loc.binId,
                    binCode = loc.binCode,
                    binType = loc.binType,
                    zoneName = loc.zoneName,
                    quantityOnHand = loc.quantityOnHand,
                    quantityAllocated = loc.quantityAllocated,
                    quantityAvailable = loc.quantityAvailable,
                    lotNumber = loc.lotNumber,
                )
            },
        )
}
