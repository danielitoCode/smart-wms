package com.tecnotactil.smartwms.feature.inventory.domain.entity

/** One inventory row (item + bin + optional lot). */
data class InventoryStock(
    val inventoryId: Int,
    val itemId: Int,
    val binId: Int,
    val warehouseId: Int? = null,
    val quantityOnHand: Double,
    val quantityAllocated: Double,
    val quantityAvailable: Double,
    val committedToOrders: Double,
    val lotNumber: String? = null,
    val sku: String,
    val itemName: String,
    val binCode: String,
    val zoneName: String? = null,
    val lastCountedAt: String? = null,
)

data class InventoryQuery(
    val warehouseId: Int? = null,
    val itemId: Int? = null,
    val binId: Int? = null,
    val query: String? = null,
    val page: Int = 1,
    val perPage: Int = 50,
)

data class InventoryPage(
    val items: List<InventoryStock>,
    val page: Int,
    val perPage: Int,
    val total: Int,
    val pages: Int,
)
