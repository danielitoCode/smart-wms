package com.tecnotactil.smartwms.feature.transfer.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MoveRequestDto(
    @SerialName("item_id") val itemId: Int,
    @SerialName("from_bin_id") val fromBinId: Int,
    @SerialName("to_bin_id") val toBinId: Int,
    val quantity: Int,
    val reason: String? = null,
    @SerialName("lot_number") val lotNumber: String? = null,
)

@Serializable
data class MoveItemDto(
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
)

@Serializable
data class MoveFromBinDto(
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("remaining_quantity") val remainingQuantity: Double = 0.0,
)

@Serializable
data class MoveToBinDto(
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("new_quantity") val newQuantity: Double = 0.0,
)

@Serializable
data class MoveResponseDto(
    val message: String = "",
    @SerialName("transfer_id") val transferId: Int = 0,
    val item: MoveItemDto = MoveItemDto(),
    @SerialName("from_bin") val fromBin: MoveFromBinDto = MoveFromBinDto(),
    @SerialName("to_bin") val toBin: MoveToBinDto = MoveToBinDto(),
    @SerialName("quantity_moved") val quantityMoved: Int = 0,
)
