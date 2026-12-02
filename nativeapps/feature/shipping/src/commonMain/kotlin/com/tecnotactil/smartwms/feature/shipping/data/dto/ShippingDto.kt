package com.tecnotactil.smartwms.feature.shipping.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShippingSalesOrderDto(
    @SerialName("so_id") val soId: Int,
    @SerialName("so_number") val soNumber: String = "",
    val status: String = "",
)

@Serializable
data class ShippingLineDto(
    val sku: String = "",
    val quantity: Double? = null,
    val qty: Double? = null,
    @SerialName("item_name") val itemName: String? = null,
    @SerialName("quantity_ordered") val quantityOrdered: Double? = null,
)

@Serializable
data class ShippingOrderResponseDto(
    @SerialName("sales_order") val salesOrder: ShippingSalesOrderDto,
    val lines: List<ShippingLineDto> = emptyList(),
    @SerialName("total_items") val totalItems: Double? = null,
    @SerialName("total_lines") val totalLines: Int? = null,
)

@Serializable
data class FulfillRequestDto(
    @SerialName("so_id") val soId: Int,
    @SerialName("tracking_number") val trackingNumber: String,
    val carrier: String,
    @SerialName("ship_method") val shipMethod: String? = null,
)

@Serializable
data class FulfillResponseDto(
    val message: String = "",
    @SerialName("fulfillment_id") val fulfillmentId: Int = 0,
    @SerialName("so_number") val soNumber: String = "",
    @SerialName("tracking_number") val trackingNumber: String = "",
    val carrier: String = "",
    @SerialName("lines_shipped") val linesShipped: Int? = null,
    @SerialName("total_quantity") val totalQuantity: Double? = null,
)
