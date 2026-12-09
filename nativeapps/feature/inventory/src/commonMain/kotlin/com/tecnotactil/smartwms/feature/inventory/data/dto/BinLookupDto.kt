package com.tecnotactil.smartwms.feature.inventory.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BinLookupBinDto(
    @SerialName("bin_id") val binId: Int = 0,
    @SerialName("warehouse_id") val warehouseId: Int = 0,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("bin_barcode") val binBarcode: String? = null,
    @SerialName("bin_type") val binType: String? = null,
    @SerialName("zone_name") val zoneName: String? = null,
    val aisle: String? = null,
    @SerialName("row_num") val rowNum: String? = null,
    @SerialName("level_num") val levelNum: String? = null,
)

@Serializable
data class BinLookupItemDto(
    @SerialName("item_id") val itemId: Int = 0,
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    val upc: String? = null,
    @SerialName("quantity_on_hand") val quantityOnHand: Double = 0.0,
    @SerialName("quantity_allocated") val quantityAllocated: Double = 0.0,
    @SerialName("quantity_available") val quantityAvailable: Double = 0.0,
    @SerialName("lot_number") val lotNumber: String? = null,
)

@Serializable
data class BinLookupDto(
    val bin: BinLookupBinDto = BinLookupBinDto(),
    val items: List<BinLookupItemDto> = emptyList(),
)
