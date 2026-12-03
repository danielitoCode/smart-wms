package com.tecnotactil.smartwms.feature.inventory.domain

import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryQuery
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryStock
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemStockLocation
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

/**
 * In-memory [InventoryRepository] for unit tests.
 * Configure [lookupResult], [lookupError], [itemInventoryResult], [itemInventoryError]
 * before calling the use case under test.
 */
class FakeInventoryRepository : InventoryRepository {
    var lastLookupBarcode: String? = null
    var lastGetItemId: Int? = null
    var lastGetParams: InventoryQuery? = null

    var lookupResult: ItemBarcodeLookup = sampleLookup()
    var lookupError: Throwable? = null

    var itemInventoryResult: InventoryPage = samplePage()
    var itemInventoryError: Throwable? = null

    var overviewResult: InventoryPage = samplePage()
    var overviewError: Throwable? = null

    override suspend fun lookupBarcode(barcode: String): ItemBarcodeLookup {
        lastLookupBarcode = barcode
        lookupError?.let { throw it }
        return lookupResult
    }

    override suspend fun getOverview(params: InventoryQuery): InventoryPage {
        lastGetParams = params
        overviewError?.let { throw it }
        return overviewResult
    }

    override suspend fun getItemInventory(itemId: Int, params: InventoryQuery): InventoryPage {
        lastGetItemId = itemId
        lastGetParams = params
        itemInventoryError?.let { throw it }
        return itemInventoryResult
    }

    companion object {
        fun sampleLookup(
            itemId: Int = 42,
            sku: String = "SKU-42",
            itemName: String = "Widget",
            locations: List<ItemStockLocation> = listOf(
                ItemStockLocation(
                    binId = 7,
                    binCode = "A-01-01",
                    binType = "STORAGE",
                    zoneName = "Zone A",
                    quantityOnHand = 10.0,
                    quantityAllocated = 2.0,
                    quantityAvailable = 8.0,
                    lotNumber = "LOT-1",
                ),
            ),
        ): ItemBarcodeLookup = ItemBarcodeLookup(
            itemId = itemId,
            sku = sku,
            itemName = itemName,
            upc = "012345678905",
            locations = locations,
        )

        fun samplePage(
            itemId: Int = 42,
            page: Int = 1,
            perPage: Int = 50,
            total: Int = 1,
        ): InventoryPage {
            val stock = InventoryStock(
                inventoryId = 1,
                itemId = itemId,
                binId = 7,
                warehouseId = 1,
                quantityOnHand = 10.0,
                quantityAllocated = 2.0,
                quantityAvailable = 8.0,
                committedToOrders = 0.0,
                lotNumber = "LOT-1",
                sku = "SKU-42",
                itemName = "Widget",
                binCode = "A-01-01",
                zoneName = "Zone A",
                lastCountedAt = null,
            )
            return InventoryPage(
                items = listOf(stock),
                page = page,
                perPage = perPage,
                total = total,
                pages = if (total == 0) 0 else ((total + perPage - 1) / perPage),
            )
        }
    }
}
