package com.tecnotactil.smartwms.feature.inventory.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InventoryRowDto(
    @SerialName("inventory_id") val inventoryId: Int,
    @SerialName("item_id") val itemId: Int,
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    @SerialName("bin_id") val binId: Int,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("warehouse_id") val warehouseId: Int? = null,
    @SerialName("zone_name") val zoneName: String? = null,
    @SerialName("quantity_on_hand") val quantityOnHand: Double = 0.0,
    @SerialName("quantity_allocated") val quantityAllocated: Double = 0.0,
    @SerialName("quantity_available") val quantityAvailable: Double = 0.0,
    @SerialName("committed_to_orders") val committedToOrders: Double = 0.0,
    @SerialName("lot_number") val lotNumber: String? = null,
    @SerialName("last_counted_at") val lastCountedAt: String? = null,
)

@Serializable
data class InventoryOverviewDto(
    val inventory: List<InventoryRowDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("per_page") val perPage: Int = 50,
    val pages: Int = 0,
)

@Serializable
data class ItemBarcodeLookupDto(
    val item: ItemBarcodeItemDto,
    val locations: List<ItemLocationDto> = emptyList(),
)

@Serializable
data class ItemBarcodeItemDto(
    @SerialName("item_id") val itemId: Int,
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    val upc: String? = null,
)

@Serializable
data class ItemLocationDto(
    @SerialName("bin_id") val binId: Int,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("bin_type") val binType: String? = null,
    @SerialName("zone_name") val zoneName: String? = null,
    @SerialName("quantity_on_hand") val quantityOnHand: Double = 0.0,
    @SerialName("quantity_allocated") val quantityAllocated: Double = 0.0,
    @SerialName("quantity_available") val quantityAvailable: Double = 0.0,
    @SerialName("lot_number") val lotNumber: String? = null,
)
