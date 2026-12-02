package com.tecnotactil.smartwms.feature.picking.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ActiveBatchDto(
    val active: Boolean? = null,
    @SerialName("batch_id") val batchId: Int? = null,
    @SerialName("total_picks") val totalPicks: Int? = null,
    @SerialName("completed_picks") val completedPicks: Int? = null,
    @SerialName("total_orders") val totalOrders: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val message: String? = null,
)

@Serializable
data class PickTaskDto(
    @SerialName("pick_task_id") val pickTaskId: Int? = null,
    @SerialName("task_id") val taskId: Int? = null,
    @SerialName("batch_id") val batchId: Int = 0,
    @SerialName("item_id") val itemId: Int = 0,
    val sku: String = "",
    @SerialName("item_name") val itemName: String? = null,
    val name: String? = null,
    val upc: String? = null,
    @SerialName("quantity_to_pick") val quantityToPick: Double? = null,
    @SerialName("qty_to_pick") val qtyToPick: Double? = null,
    @SerialName("bin_id") val binId: Int? = null,
    @SerialName("bin_code") val binCode: String? = null,
    val status: String? = null,
    val message: String? = null,
)

@Serializable
data class MessageDto(
    val message: String = "",
)

@Serializable
data class ConfirmPickRequestDto(
    @SerialName("pick_task_id") val pickTaskId: Int,
    @SerialName("scanned_barcode") val scannedBarcode: String,
    @SerialName("quantity_picked") val quantityPicked: Double,
)

@Serializable
data class ShortPickRequestDto(
    @SerialName("pick_task_id") val pickTaskId: Int,
    @SerialName("quantity_available") val quantityAvailable: Double,
)

@Serializable
data class BatchIdRequestDto(
    @SerialName("batch_id") val batchId: Int,
)
