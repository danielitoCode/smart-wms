package com.tecnotactil.smartwms.feature.picking.domain.entity

data class ActiveBatch(
    val active: Boolean,
    val batchId: Int?,
    val totalPicks: Int,
    val completedPicks: Int,
    val totalOrders: Int,
    val createdAt: String?,
)

data class PickTask(
    val pickTaskId: Int,
    val batchId: Int,
    val itemId: Int,
    val sku: String,
    val itemName: String,
    val upc: String?,
    val quantityToPick: Double,
    val binId: Int?,
    val binCode: String?,
    val status: String,
)

data class ConfirmPickInput(
    val pickTaskId: Int,
    val scannedBarcode: String,
    val quantityPicked: Double,
)

data class ShortPickInput(
    val pickTaskId: Int,
    val quantityAvailable: Double,
)

data class SimpleMessageResult(
    val message: String,
)
