package com.tecnotactil.smartwms.feature.picking.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ActiveBatchDto(
    val active: Boolean? = null,
    @SerialName("batch_id") val batchId: Int? = null,
    @SerialName("warehouse_id") val warehouseId: Int? = null,
    val kind: String? = null,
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

@Serializable
data class WaveValidateRequestDto(
    val barcode: String,
    @SerialName("warehouse_id") val warehouseId: Int,
)

@Serializable
data class WaveValidateDto(
    val valid: Boolean? = null,
    val kind: String? = null,
    @SerialName("to_id") val toId: Int? = null,
    @SerialName("to_number") val toNumber: String? = null,
    @SerialName("batch_number") val batchNumber: String? = null,
    @SerialName("assigned_to") val assignedTo: String? = null,
    @SerialName("to_status") val toStatus: String? = null,
    @SerialName("so_id") val soId: Int? = null,
    @SerialName("so_number") val soNumber: String? = null,
    @SerialName("line_count") val lineCount: Int? = null,
    @SerialName("total_units") val totalUnits: Double? = null,
    val error: String? = null,
    @SerialName("batch_id") val batchId: Int? = null,
    val message: String? = null,
)

@Serializable
data class WaveCreateRequestDto(
    @SerialName("so_ids") val soIds: List<Int>,
    @SerialName("warehouse_id") val warehouseId: Int,
)

@Serializable
data class WaveOrderDto(
    @SerialName("so_id") val soId: Int = 0,
    @SerialName("so_number") val soNumber: String = "",
    @SerialName("line_count") val lineCount: Int = 0,
)

@Serializable
data class WaveWarningDto(
    val sku: String = "",
    val needed: Double = 0.0,
    val available: Double = 0.0,
)

@Serializable
data class WaveCreateDto(
    @SerialName("batch_id") val batchId: Int = 0,
    @SerialName("batch_number") val batchNumber: String = "",
    @SerialName("total_orders") val totalOrders: Int = 0,
    @SerialName("total_picks") val totalPicks: Int = 0,
    @SerialName("total_units") val totalUnits: Double = 0.0,
    val orders: List<WaveOrderDto> = emptyList(),
    @SerialName("first_pick") val firstPick: PickTaskDto? = null,
    val warnings: List<WaveWarningDto> = emptyList(),
)

@Serializable
data class CreateBatchRequestDto(
    @SerialName("so_identifiers") val soIdentifiers: List<String>,
    @SerialName("warehouse_id") val warehouseId: Int,
)

@Serializable
data class CreateBatchDto(
    @SerialName("batch_id") val batchId: Int = 0,
    @SerialName("batch_number") val batchNumber: String? = null,
    @SerialName("total_orders") val totalOrders: Int? = null,
    @SerialName("total_items") val totalItems: Int? = null,
)
