package com.tecnotactil.smartwms.feature.packing.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PackingSalesOrderDto(
    @SerialName("so_id") val soId: Int,
    @SerialName("so_number") val soNumber: String = "",
    val status: String = "",
)

@Serializable
data class PackingLineDto(
    val sku: String = "",
    @SerialName("quantity_picked") val quantityPicked: Double = 0.0,
    @SerialName("quantity_packed") val quantityPacked: Double = 0.0,
    @SerialName("pack_verified") val packVerified: Boolean = false,
)

@Serializable
data class PackingOrderResponseDto(
    @SerialName("sales_order") val salesOrder: PackingSalesOrderDto,
    val lines: List<PackingLineDto> = emptyList(),
    @SerialName("calculated_weight_lbs") val calculatedWeightLbs: Double? = null,
    @SerialName("total_items") val totalItems: Int? = null,
    @SerialName("items_verified") val itemsVerified: Int? = null,
)

@Serializable
data class MessageDto(val message: String = "")

@Serializable
data class VerifyPackRequestDto(
    @SerialName("so_id") val soId: Int,
    @SerialName("scanned_barcode") val scannedBarcode: String,
    val quantity: Double = 1.0,
)

@Serializable
data class CompletePackRequestDto(
    @SerialName("so_id") val soId: Int,
)
