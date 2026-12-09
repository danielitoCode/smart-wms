package com.tecnotactil.smartwms.feature.inventory.domain.entity

/**
 * Result of GET /api/lookup/bin/{barcode|code}.
 * Warehouse-scoped on the server (V-026).
 */
data class BinLookup(
    val binId: Int,
    val warehouseId: Int,
    val binCode: String,
    val binBarcode: String? = null,
    val binType: String? = null,
    val zoneName: String? = null,
    val aisle: String? = null,
    val rowNum: String? = null,
    val levelNum: String? = null,
    val items: List<BinLookupItem> = emptyList(),
)

data class BinLookupItem(
    val itemId: Int,
    val sku: String,
    val itemName: String,
    val upc: String? = null,
    val quantityOnHand: Double = 0.0,
    val quantityAllocated: Double = 0.0,
    val quantityAvailable: Double = 0.0,
    val lotNumber: String? = null,
)
