package com.tecnotactil.smartwms.feature.putaway.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PendingPutawayItemDto(
    @SerialName("inventory_id") val inventoryId: Int,
    @SerialName("item_id") val itemId: Int,
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    val quantity: Double = 0.0,
    @SerialName("bin_id") val binId: Int,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("lot_number") val lotNumber: String? = null,
)

@Serializable
data class SuggestedBinDto(
    @SerialName("bin_id") val binId: Int,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("bin_barcode") val binBarcode: String? = null,
    @SerialName("zone_name") val zoneName: String? = null,
    val priority: Int? = null,
)

@Serializable
data class SuggestResponseDto(
    @SerialName("item_id") val itemId: Int,
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    @SerialName("preferred_bin") val preferredBin: SuggestedBinDto? = null,
    @SerialName("suggested_bin") val suggestedBin: SuggestedBinDto? = null,
)

@Serializable
data class ConfirmPutawayRequestDto(
    @SerialName("item_id") val itemId: Int,
    @SerialName("from_bin_id") val fromBinId: Int,
    @SerialName("to_bin_id") val toBinId: Int,
    val quantity: Double,
    @SerialName("lot_number") val lotNumber: String? = null,
)

@Serializable
data class ConfirmPutawayResponseDto(
    val message: String = "",
    @SerialName("transfer_id") val transferId: Int = 0,
    val item: String = "",
    @SerialName("from_bin") val fromBin: String = "",
    @SerialName("to_bin") val toBin: String = "",
    val quantity: Double = 0.0,
)

@Serializable
data class UpdatePreferredRequestDto(
    @SerialName("item_id") val itemId: Int,
    @SerialName("bin_id") val binId: Int,
    @SerialName("set_as_primary") val setAsPrimary: Boolean = true,
)

@Serializable
data class UpdatePreferredResponseDto(
    val message: String = "",
    @SerialName("item_id") val itemId: Int = 0,
    @SerialName("bin_id") val binId: Int = 0,
    @SerialName("bin_code") val binCode: String = "",
)
