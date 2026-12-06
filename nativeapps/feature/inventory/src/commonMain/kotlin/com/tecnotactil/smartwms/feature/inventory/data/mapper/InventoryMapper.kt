package com.tecnotactil.smartwms.feature.inventory.data.mapper

import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountDetailDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountLineDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountSubmitResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountSummaryDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.DirectAdjustmentResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.InventoryOverviewDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.InventoryRowDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.ItemBarcodeLookupDto
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountDetail
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountStatus
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSummary
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountVariance
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentStatus
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryStock
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemStockLocation

object InventoryMapper {
    fun toStock(dto: InventoryRowDto): InventoryStock =
        InventoryStock(
            inventoryId = dto.inventoryId,
            itemId = dto.itemId,
            binId = dto.binId,
            warehouseId = dto.warehouseId,
            quantityOnHand = dto.quantityOnHand,
            quantityAllocated = dto.quantityAllocated,
            quantityAvailable = dto.quantityAvailable,
            committedToOrders = dto.committedToOrders,
            lotNumber = dto.lotNumber,
            sku = dto.sku,
            itemName = dto.itemName,
            binCode = dto.binCode,
            zoneName = dto.zoneName,
            lastCountedAt = dto.lastCountedAt,
        )

    fun toOverview(dto: InventoryOverviewDto): InventoryPage =
        InventoryPage(
            items = dto.inventory.map(::toStock),
            page = dto.page,
            perPage = dto.perPage,
            total = dto.total,
            pages = dto.pages,
        )

    fun toBarcodeLookup(dto: ItemBarcodeLookupDto): ItemBarcodeLookup =
        ItemBarcodeLookup(
            itemId = dto.item.itemId,
            sku = dto.item.sku,
            itemName = dto.item.itemName,
            upc = dto.item.upc,
            locations = dto.locations.map { loc ->
                ItemStockLocation(
                    binId = loc.binId,
                    binCode = loc.binCode,
                    binType = loc.binType,
                    zoneName = loc.zoneName,
                    quantityOnHand = loc.quantityOnHand,
                    quantityAllocated = loc.quantityAllocated,
                    quantityAvailable = loc.quantityAvailable,
                    lotNumber = loc.lotNumber,
                )
            },
        )

    fun toCycleCountStatus(raw: String): CycleCountStatus =
        when (raw.uppercase()) {
            "IN_PROGRESS", "INPROGRESS" -> CycleCountStatus.IN_PROGRESS
            "COMPLETED", "COMPLETE" -> CycleCountStatus.COMPLETED
            "VARIANCE" -> CycleCountStatus.VARIANCE
            "CANCELLED", "CANCELED" -> CycleCountStatus.CANCELLED
            else -> CycleCountStatus.PENDING
        }

    fun toCycleCountSummary(dto: CycleCountSummaryDto, warehouseId: Int): CycleCountSummary =
        CycleCountSummary(
            countId = dto.countId,
            warehouseId = warehouseId,
            binId = dto.binId,
            binCode = dto.binCode,
            status = toCycleCountStatus(dto.status),
            lineCount = dto.lines,
            assignedTo = dto.assignedTo,
        )

    fun toCycleCountLine(dto: CycleCountLineDto): CycleCountLine =
        CycleCountLine(
            countLineId = dto.countLineId,
            itemId = dto.itemId,
            sku = dto.sku,
            itemName = dto.itemName,
            upc = dto.upc,
            expectedQuantity = dto.expectedQuantity ?: 0.0,
            countedQuantity = dto.countedQuantity,
            variance = dto.variance,
            scanned = dto.scanned,
            unexpected = dto.unexpected,
        )

    fun toCycleCountDetail(dto: CycleCountDetailDto): CycleCountDetail {
        val header = dto.cycleCount
        return CycleCountDetail(
            countId = header.countId,
            warehouseId = header.warehouseId,
            binId = header.binId,
            binCode = header.binCode,
            binBarcode = header.binBarcode,
            status = toCycleCountStatus(header.status),
            assignedTo = header.assignedTo,
            createdAt = header.createdAt,
            showExpected = dto.showExpected,
            lines = dto.lines.map(::toCycleCountLine),
        )
    }

    fun toSubmitResult(dto: CycleCountSubmitResponseDto): CycleCountSubmitResult =
        CycleCountSubmitResult(
            countId = dto.countId,
            binCode = dto.binCode,
            status = toCycleCountStatus(dto.status),
            totalLines = dto.summary.totalLines,
            linesMatched = dto.summary.linesMatched,
            linesWithVariance = dto.summary.linesWithVariance,
            adjustments = dto.summary.adjustments.map { adj ->
                CycleCountVariance(
                    sku = adj.sku,
                    expected = adj.expected,
                    counted = adj.counted,
                    variance = adj.variance,
                    adjustmentId = adj.adjustmentId,
                    unexpected = adj.unexpected == true,
                )
            },
        )

    fun toDirectAdjustmentResult(dto: DirectAdjustmentResponseDto): DirectAdjustmentResult {
        val status = when (dto.status.uppercase()) {
            "PENDING" -> InventoryAdjustmentStatus.PENDING
            "REJECTED" -> InventoryAdjustmentStatus.REJECTED
            else -> InventoryAdjustmentStatus.APPROVED
        }
        return DirectAdjustmentResult(
            adjustmentId = dto.adjustmentId,
            status = status,
            quantityChange = dto.quantityChange,
            message = dto.message,
        )
    }
}
