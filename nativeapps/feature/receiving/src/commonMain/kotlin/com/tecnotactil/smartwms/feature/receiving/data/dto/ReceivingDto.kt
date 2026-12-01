package com.tecnotactil.smartwms.feature.receiving.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PurchaseOrderDto(
    @SerialName("po_id") val poId: Int,
    @SerialName("po_number") val poNumber: String,
    @SerialName("vendor_name") val vendorName: String = "",
    @SerialName("status") val status: String = "",
    @SerialName("warehouse_id") val warehouseId: Int = 0,
)

@Serializable
data class PurchaseOrderLineDto(
    @SerialName("po_line_id") val poLineId: Int,
    @SerialName("item_id") val itemId: Int,
    @SerialName("sku") val sku: String = "",
    @SerialName("item_name") val itemName: String = "",
    @SerialName("upc") val upc: String? = null,
    @SerialName("quantity_ordered") val quantityOrdered: Double = 0.0,
    @SerialName("quantity_received") val quantityReceived: Double = 0.0,
    @SerialName("quantity_remaining") val quantityRemaining: Double = 0.0,
    @SerialName("status") val status: String = "",
)

@Serializable
data class PurchaseOrderLookupDto(
    @SerialName("purchase_order") val purchaseOrder: PurchaseOrderDto,
    @SerialName("lines") val lines: List<PurchaseOrderLineDto> = emptyList(),
)

@Serializable
data class ReceiveItemDto(
    @SerialName("item_id") val itemId: Int,
    @SerialName("quantity") val quantity: Double,
    @SerialName("bin_id") val binId: Int,
    @SerialName("lot_number") val lotNumber: String? = null,
)

@Serializable
data class ReceiveRequestDto(
    @SerialName("po_id") val poId: Int,
    @SerialName("items") val items: List<ReceiveItemDto>,
)

@Serializable
data class ReceiveResponseDto(
    @SerialName("message") val message: String = "",
    @SerialName("receipt_ids") val receiptIds: List<Int> = emptyList(),
    @SerialName("po_status") val poStatus: String = "",
    @SerialName("warnings") val warnings: List<String> = emptyList(),
)

@Serializable
data class CancelRequestDto(
    @SerialName("po_id") val poId: Int,
    @SerialName("receipt_ids") val receiptIds: List<Int>,
)

@Serializable
data class CancelResponseDto(
    @SerialName("message") val message: String = "",
    @SerialName("reversed") val reversed: Int = 0,
)
