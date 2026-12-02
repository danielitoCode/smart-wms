package com.tecnotactil.smartwms.feature.picking.domain.entity

data class ActiveBatch(
    val active: Boolean,
    val batchId: Int?,
    val totalPicks: Int,
    val completedPicks: Int,
    val totalOrders: Int,
    val createdAt: String?,
    val warehouseId: Int? = null,
    val kind: String? = null,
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

/** POST /api/picking/wave-validate */
data class WaveValidateResult(
    val valid: Boolean,
    val kind: String? = null,
    val toId: Int? = null,
    val toNumber: String? = null,
    val batchNumber: String? = null,
    val assignedTo: String? = null,
    val toStatus: String? = null,
    val soNumber: String? = null,
    val soId: Int? = null,
    val lineCount: Int? = null,
    val totalUnits: Double? = null,
    val error: String? = null,
    val batchId: Int? = null,
    val message: String? = null,
)

/** POST /api/picking/wave-create */
data class WaveCreateResult(
    val batchId: Int,
    val batchNumber: String,
    val totalOrders: Int,
    val totalPicks: Int,
    val totalUnits: Double,
    val orders: List<WaveOrderSummary> = emptyList(),
    val firstPick: PickTask? = null,
    val warnings: List<WaveWarning> = emptyList(),
)

data class WaveOrderSummary(
    val soId: Int,
    val soNumber: String,
    val lineCount: Int,
)

data class WaveWarning(
    val sku: String,
    val needed: Double,
    val available: Double,
)

/** POST /api/picking/create-batch */
data class CreateBatchResult(
    val batchId: Int,
    val batchNumber: String,
    val totalOrders: Int,
    val totalItems: Int,
)
