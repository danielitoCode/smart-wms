package com.tecnotactil.smartwms.feature.receiving.domain.entity

/**
 * Receiving domain — purchase order lookup and receipt operations.
 * Contracts: GET /api/receiving/po/{barcode}, POST /api/receiving/receive, POST /api/receiving/cancel
 */
data class PurchaseOrder(
    val poId: Int,
    val poNumber: String,
    val vendorName: String,
    val status: String,
    val warehouseId: Int,
)

data class PurchaseOrderLine(
    val poLineId: Int,
    val itemId: Int,
    val sku: String,
    val itemName: String,
    val upc: String?,
    val quantityOrdered: Double,
    val quantityReceived: Double,
    val quantityRemaining: Double,
    val status: String,
)

data class PurchaseOrderDetail(
    val purchaseOrder: PurchaseOrder,
    val lines: List<PurchaseOrderLine>,
)

data class ReceiveLineInput(
    val itemId: Int,
    val quantity: Double,
    val binId: Int,
    val lotNumber: String? = null,
)

data class ReceiveResult(
    val message: String,
    val receiptIds: List<Int>,
    val poStatus: String,
    val warnings: List<String>,
)

data class CancelReceiptsResult(
    val message: String,
    val reversed: Int,
)
