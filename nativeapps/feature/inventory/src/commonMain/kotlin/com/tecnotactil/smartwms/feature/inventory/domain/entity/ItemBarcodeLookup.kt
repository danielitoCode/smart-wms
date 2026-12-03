package com.tecnotactil.smartwms.feature.inventory.domain.entity

/** Result of GET /api/lookup/item/{barcode} — item header + stock locations. */
data class ItemBarcodeLookup(
    val itemId: Int,
    val sku: String,
    val itemName: String,
    val upc: String? = null,
    val locations: List<ItemStockLocation> = emptyList(),
)

data class ItemStockLocation(
    val binId: Int,
    val binCode: String,
    val binType: String? = null,
    val zoneName: String? = null,
    val quantityOnHand: Double,
    val quantityAllocated: Double,
    val quantityAvailable: Double,
    val lotNumber: String? = null,
)
