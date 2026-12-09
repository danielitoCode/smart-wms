package com.tecnotactil.smartwms.feature.inventory.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class InventoryRowDto(
    @SerialName("inventory_id") val inventoryId: Int,
    @SerialName("item_id") val itemId: Int,
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    @SerialName("bin_id") val binId: Int,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("warehouse_id") val warehouseId: Int? = null,
    @SerialName("zone_name") val zoneName: String? = null,
    @SerialName("quantity_on_hand") val quantityOnHand: Double = 0.0,
    @SerialName("quantity_allocated") val quantityAllocated: Double = 0.0,
    @SerialName("quantity_available") val quantityAvailable: Double = 0.0,
    @SerialName("committed_to_orders") val committedToOrders: Double = 0.0,
    @SerialName("lot_number") val lotNumber: String? = null,
    @SerialName("last_counted_at") val lastCountedAt: String? = null,
)

@Serializable
data class InventoryOverviewDto(
    val inventory: List<InventoryRowDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("per_page") val perPage: Int = 50,
    val pages: Int = 0,
)

@Serializable
data class ItemBarcodeLookupDto(
    val item: ItemBarcodeItemDto,
    val locations: List<ItemLocationDto> = emptyList(),
)

@Serializable
data class ItemBarcodeItemDto(
    @SerialName("item_id") val itemId: Int,
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    val upc: String? = null,
)

@Serializable
data class ItemLocationDto(
    @SerialName("bin_id") val binId: Int,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("bin_type") val binType: String? = null,
    @SerialName("zone_name") val zoneName: String? = null,
    @SerialName("quantity_on_hand") val quantityOnHand: Double = 0.0,
    @SerialName("quantity_allocated") val quantityAllocated: Double = 0.0,
    @SerialName("quantity_available") val quantityAvailable: Double = 0.0,
    @SerialName("lot_number") val lotNumber: String? = null,
)

@Serializable
data class CycleCountSummaryDto(
    @SerialName("count_id") val countId: Int,
    @SerialName("bin_id") val binId: Int,
    @SerialName("bin_code") val binCode: String = "",
    val status: String = "PENDING",
    val lines: Int = 0,
    @SerialName("assigned_to") val assignedTo: String? = null,
)

@Serializable
data class CreateCycleCountRequestDto(
    @SerialName("warehouse_id") val warehouseId: Int,
    @SerialName("bin_ids") val binIds: List<Int>,
)

@Serializable
data class CreateCycleCountResponseDto(
    val counts: List<CycleCountSummaryDto> = emptyList(),
)

@Serializable
data class CycleCountHeaderDto(
    @SerialName("count_id") val countId: Int,
    @SerialName("warehouse_id") val warehouseId: Int = 0,
    @SerialName("bin_id") val binId: Int = 0,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("bin_barcode") val binBarcode: String? = null,
    val status: String = "PENDING",
    @SerialName("assigned_to") val assignedTo: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class CycleCountLineDto(
    @SerialName("count_line_id") val countLineId: Int,
    @SerialName("item_id") val itemId: Int,
    val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    val upc: String? = null,
    @SerialName("expected_quantity") val expectedQuantity: Double? = null,
    @SerialName("counted_quantity") val countedQuantity: Double? = null,
    val variance: Double? = null,
    val scanned: Boolean = false,
    val unexpected: Boolean = false,
)

@Serializable
data class CycleCountDetailDto(
    @SerialName("cycle_count") val cycleCount: CycleCountHeaderDto,
    @SerialName("show_expected") val showExpected: Boolean = true,
    val lines: List<CycleCountLineDto> = emptyList(),
)

@Serializable
data class CycleCountSubmitRequestDto(
    @SerialName("count_id") val countId: Int,
    val lines: List<JsonElement>,
)

@Serializable
data class CycleCountAdjustmentDto(
    val sku: String = "",
    val expected: Double = 0.0,
    val counted: Double = 0.0,
    val variance: Double = 0.0,
    @SerialName("adjustment_id") val adjustmentId: Int = 0,
    val unexpected: Boolean? = null,
)

@Serializable
data class CycleCountSubmitSummaryDto(
    @SerialName("total_lines") val totalLines: Int = 0,
    @SerialName("lines_matched") val linesMatched: Int = 0,
    @SerialName("lines_with_variance") val linesWithVariance: Int = 0,
    val adjustments: List<CycleCountAdjustmentDto> = emptyList(),
)

@Serializable
data class CycleCountSubmitResponseDto(
    val message: String = "",
    @SerialName("count_id") val countId: Int,
    @SerialName("bin_code") val binCode: String = "",
    val status: String = "COMPLETED",
    val summary: CycleCountSubmitSummaryDto = CycleCountSubmitSummaryDto(),
)

@Serializable
data class DirectAdjustmentRequestDto(
    @SerialName("item_id") val itemId: Int,
    @SerialName("bin_id") val binId: Int,
    @SerialName("warehouse_id") val warehouseId: Int,
    @SerialName("adjustment_type") val adjustmentType: String,
    val quantity: Int,
    val reason: String,
)

@Serializable
data class DirectAdjustmentResponseDto(
    @SerialName("adjustment_id") val adjustmentId: Int = 0,
    @SerialName("item_id") val itemId: Int = 0,
    val sku: String = "",
    @SerialName("bin_id") val binId: Int = 0,
    @SerialName("bin_code") val binCode: String = "",
    @SerialName("warehouse_id") val warehouseId: Int = 0,
    @SerialName("adjustment_type") val adjustmentType: String = "",
    @SerialName("quantity_change") val quantityChange: Int = 0,
    val reason: String = "",
    val status: String = "APPROVED",
    @SerialName("adjusted_at") val adjustedAt: String? = null,
    val message: String? = null,
)

/** GET /api/admin/adjustments/pending row. */
@Serializable
data class PendingAdjustmentDto(
    @SerialName("adjustment_id") val adjustmentId: Int,
    @SerialName("item_id") val itemId: Int,
    @SerialName("bin_id") val binId: Int,
    @SerialName("warehouse_id") val warehouseId: Int,
    @SerialName("quantity_change") val quantityChange: Double = 0.0,
    @SerialName("expected_quantity") val expectedQuantity: Double? = null,
    @SerialName("counted_quantity") val countedQuantity: Double? = null,
    @SerialName("reason_code") val reasonCode: String? = null,
    @SerialName("reason_detail") val reasonDetail: String? = null,
    val status: String = "PENDING",
    @SerialName("adjusted_by") val adjustedBy: String? = null,
    @SerialName("adjusted_at") val adjustedAt: String? = null,
    @SerialName("cycle_count_id") val cycleCountId: Int? = null,
    val sku: String? = null,
    @SerialName("item_name") val itemName: String? = null,
    @SerialName("bin_code") val binCode: String? = null,
)

@Serializable
data class PendingAdjustmentsResponseDto(
    val adjustments: List<PendingAdjustmentDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("per_page") val perPage: Int = 200,
    val pages: Int = 0,
)

@Serializable
data class AdjustmentDecisionDto(
    @SerialName("adjustment_id") val adjustmentId: Int,
    val action: String,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
)

@Serializable
data class ReviewAdjustmentsRequestDto(
    val decisions: List<AdjustmentDecisionDto>,
)

@Serializable
data class ReviewAdjustmentsResponseDto(
    val approved: Int = 0,
    val rejected: Int = 0,
)
