package com.tecnotactil.smartwms.feature.packing.domain.entity

data class PackingSalesOrder(
    val soId: Int,
    val soNumber: String,
    val status: String,
)

data class PackingLine(
    val sku: String,
    val quantityPicked: Double,
    val quantityPacked: Double,
    val packVerified: Boolean,
)

data class PackingOrderDetail(
    val salesOrder: PackingSalesOrder,
    val lines: List<PackingLine>,
    val calculatedWeightLbs: Double,
    val totalItems: Int,
    val itemsVerified: Int,
)

data class VerifyPackInput(
    val soId: Int,
    val scannedBarcode: String,
    val quantity: Double = 1.0,
)

data class SimpleMessageResult(
    val message: String,
)
