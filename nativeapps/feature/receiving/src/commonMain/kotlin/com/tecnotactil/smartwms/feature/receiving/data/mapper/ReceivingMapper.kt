package com.tecnotactil.smartwms.feature.receiving.data.mapper

import com.tecnotactil.smartwms.feature.receiving.data.dto.CancelResponseDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.PurchaseOrderDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.PurchaseOrderLineDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.PurchaseOrderLookupDto
import com.tecnotactil.smartwms.feature.receiving.data.dto.ReceiveResponseDto
import com.tecnotactil.smartwms.feature.receiving.domain.entity.CancelReceiptsResult
import com.tecnotactil.smartwms.feature.receiving.domain.entity.PurchaseOrder
import com.tecnotactil.smartwms.feature.receiving.domain.entity.PurchaseOrderDetail
import com.tecnotactil.smartwms.feature.receiving.domain.entity.PurchaseOrderLine
import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveResult

object ReceivingMapper {
    fun toPurchaseOrder(dto: PurchaseOrderDto): PurchaseOrder =
        PurchaseOrder(
            poId = dto.poId,
            poNumber = dto.poNumber,
            vendorName = dto.vendorName,
            status = dto.status,
            warehouseId = dto.warehouseId,
        )

    fun toLine(dto: PurchaseOrderLineDto): PurchaseOrderLine =
        PurchaseOrderLine(
            poLineId = dto.poLineId,
            itemId = dto.itemId,
            sku = dto.sku,
            itemName = dto.itemName,
            upc = dto.upc,
            quantityOrdered = dto.quantityOrdered,
            quantityReceived = dto.quantityReceived,
            quantityRemaining = dto.quantityRemaining,
            status = dto.status,
        )

    fun toDetail(dto: PurchaseOrderLookupDto): PurchaseOrderDetail =
        PurchaseOrderDetail(
            purchaseOrder = toPurchaseOrder(dto.purchaseOrder),
            lines = dto.lines.map { toLine(it) },
        )

    fun toReceiveResult(dto: ReceiveResponseDto): ReceiveResult =
        ReceiveResult(
            message = dto.message,
            receiptIds = dto.receiptIds,
            poStatus = dto.poStatus,
            warnings = dto.warnings,
        )

    fun toCancelResult(dto: CancelResponseDto): CancelReceiptsResult =
        CancelReceiptsResult(
            message = dto.message,
            reversed = dto.reversed,
        )
}
