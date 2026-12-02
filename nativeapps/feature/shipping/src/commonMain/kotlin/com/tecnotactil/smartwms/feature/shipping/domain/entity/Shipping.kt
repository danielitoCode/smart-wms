package com.tecnotactil.smartwms.feature.shipping.domain.entity

data class ShippingSalesOrder(
    val soId: Int,
    val soNumber: String,
    val status: String,
)

data class ShippingLine(
    val sku: String,
    val quantity: Double,
    val itemName: String?,
)

data class ShippingOrderDetail(
    val salesOrder: ShippingSalesOrder,
    val lines: List<ShippingLine>,
    val totalItems: Double,
    val totalLines: Int,
)

data class FulfillShipmentInput(
    val soId: Int,
    val trackingNumber: String,
    val carrier: String,
    val shipMethod: String? = null,
)

data class FulfillShipmentResult(
    val message: String,
    val fulfillmentId: Int,
    val soNumber: String,
    val trackingNumber: String,
    val carrier: String,
    val linesShipped: Int,
    val totalQuantity: Double,
)
