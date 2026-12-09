package com.tecnotactil.smartwms.feature.inventory.data.mapper

import com.tecnotactil.smartwms.feature.inventory.data.dto.AdjustmentDecisionDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.BinLookupDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountDetailDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountLineDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountSubmitResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountSummaryDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.DirectAdjustmentResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.InventoryOverviewDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.InventoryRowDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.ItemBarcodeLookupDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.PendingAdjustmentDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.PendingAdjustmentsResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.ReviewAdjustmentsResponseDto
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewAction
import com.tecnotactil.smartwms.feature.inventory.domain.entity.BinLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.BinLookupItem
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewDecision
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
import com.tecnotactil.smartwms.feature.inventory.domain.entity.PendingAdjustment
import com.tecnotactil.smartwms.feature.inventory.domain.entity.PendingAdjustmentsPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ReviewAdjustmentsResult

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

    fun toBinLookup(dto: BinLookupDto): BinLookup =
        BinLookup(
            binId = dto.bin.binId,
            warehouseId = dto.bin.warehouseId,
            binCode = dto.bin.binCode,
            binBarcode = dto.bin.binBarcode,
            binType = dto.bin.binType,
            zoneName = dto.bin.zoneName,
            aisle = dto.bin.aisle,
            rowNum = dto.bin.rowNum,
            levelNum = dto.bin.levelNum,
            items = dto.items.map { item ->
                BinLookupItem(
                    itemId = item.itemId,
                    sku = item.sku,
                    itemName = item.itemName,
                    upc = item.upc,
                    quantityOnHand = item.quantityOnHand,
                    quantityAllocated = item.quantityAllocated,
                    quantityAvailable = item.quantityAvailable,
                    lotNumber = item.lotNumber,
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

    fun toAdjustmentStatus(raw: String): InventoryAdjustmentStatus =
        when (raw.uppercase()) {
            "APPROVED" -> InventoryAdjustmentStatus.APPROVED
            "REJECTED" -> InventoryAdjustmentStatus.REJECTED
            else -> InventoryAdjustmentStatus.PENDING
        }

    fun toPendingAdjustment(dto: PendingAdjustmentDto): PendingAdjustment =
        PendingAdjustment(
            adjustmentId = dto.adjustmentId,
            itemId = dto.itemId,
            binId = dto.binId,
            warehouseId = dto.warehouseId,
            quantityChange = dto.quantityChange,
            expectedQuantity = dto.expectedQuantity,
            countedQuantity = dto.countedQuantity,
            reasonCode = dto.reasonCode,
            reasonDetail = dto.reasonDetail,
            status = toAdjustmentStatus(dto.status),
            adjustedBy = dto.adjustedBy,
            adjustedAt = dto.adjustedAt,
            cycleCountId = dto.cycleCountId,
            sku = dto.sku,
            itemName = dto.itemName,
            binCode = dto.binCode,
        )

    fun toPendingAdjustmentsPage(dto: PendingAdjustmentsResponseDto): PendingAdjustmentsPage =
        PendingAdjustmentsPage(
            adjustments = dto.adjustments.map(::toPendingAdjustment),
            total = dto.total,
            page = dto.page,
            perPage = dto.perPage,
            pages = dto.pages,
        )

    fun toReviewDecisionDto(decision: AdjustmentReviewDecision): AdjustmentDecisionDto =
        AdjustmentDecisionDto(
            adjustmentId = decision.adjustmentId,
            action = when (decision.action) {
                AdjustmentReviewAction.APPROVE -> "approve"
                AdjustmentReviewAction.REJECT -> "reject"
            },
            rejectionReason = decision.rejectionReason,
        )

    fun toReviewResult(dto: ReviewAdjustmentsResponseDto): ReviewAdjustmentsResult =
        ReviewAdjustmentsResult(
            approved = dto.approved,
            rejected = dto.rejected,
        )
}
