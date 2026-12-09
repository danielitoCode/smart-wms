package com.tecnotactil.smartwms.feature.inventory.domain

import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewAction
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewDecision
import com.tecnotactil.smartwms.feature.inventory.domain.entity.BinLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountDetail
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountStatus
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSummary
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentInput
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentStatus
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentType
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryQuery
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryStock
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemStockLocation
import com.tecnotactil.smartwms.feature.inventory.domain.entity.PendingAdjustment
import com.tecnotactil.smartwms.feature.inventory.domain.entity.PendingAdjustmentsPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ReviewAdjustmentsResult
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

/**
 * In-memory [InventoryRepository] for unit tests.
 */
class FakeInventoryRepository : InventoryRepository {
    var lastLookupBarcode: String? = null
    var lastBinLookupCode: String? = null
    var lastGetItemId: Int? = null
    var lastGetParams: InventoryQuery? = null
    var lastCreateWarehouseId: Int? = null
    var lastCreateBinIds: List<Int>? = null
    var lastGetCycleCountId: Int? = null
    var lastSubmitCountId: Int? = null
    var lastSubmitLines: List<CycleCountSubmitLine>? = null
    var lastDirectAdjustment: DirectAdjustmentInput? = null
    var lastPendingWarehouseId: Int? = null
    var lastPendingPage: Int? = null
    var lastPendingPerPage: Int? = null
    var lastReviewDecisions: List<AdjustmentReviewDecision>? = null

    var lookupResult: ItemBarcodeLookup = sampleLookup()
    var lookupError: Throwable? = null

    var binLookupResult: BinLookup = sampleBinLookup()
    var binLookupError: Throwable? = null

    var itemInventoryResult: InventoryPage = samplePage()
    var itemInventoryError: Throwable? = null

    var overviewResult: InventoryPage = samplePage()
    var overviewError: Throwable? = null

    var createResult: List<CycleCountSummary> = listOf(sampleSummary())
    var createError: Throwable? = null

    var cycleCountDetail: CycleCountDetail = sampleDetail()
    var getCycleCountError: Throwable? = null

    var submitResult: CycleCountSubmitResult = sampleSubmitResult()
    var submitError: Throwable? = null

    var directAdjustmentResult: DirectAdjustmentResult = sampleDirectAdjustmentResult()
    var directAdjustmentError: Throwable? = null

    var pendingResult: PendingAdjustmentsPage = samplePendingPage()
    var pendingError: Throwable? = null

    var reviewResult: ReviewAdjustmentsResult = ReviewAdjustmentsResult(approved = 1, rejected = 0)
    var reviewError: Throwable? = null

    override suspend fun lookupBarcode(barcode: String): ItemBarcodeLookup {
        lastLookupBarcode = barcode
        lookupError?.let { throw it }
        return lookupResult
    }

    override suspend fun lookupBin(barcodeOrCode: String): BinLookup {
        lastBinLookupCode = barcodeOrCode
        binLookupError?.let { throw it }
        return binLookupResult
    }

    override suspend fun getOverview(params: InventoryQuery): InventoryPage {
        lastGetParams = params
        overviewError?.let { throw it }
        return overviewResult
    }

    override suspend fun getItemInventory(itemId: Int, params: InventoryQuery): InventoryPage {
        lastGetItemId = itemId
        lastGetParams = params
        itemInventoryError?.let { throw it }
        return itemInventoryResult
    }

    override suspend fun createCycleCounts(warehouseId: Int, binIds: List<Int>): List<CycleCountSummary> {
        lastCreateWarehouseId = warehouseId
        lastCreateBinIds = binIds
        createError?.let { throw it }
        return createResult
    }

    override suspend fun getCycleCount(countId: Int): CycleCountDetail {
        lastGetCycleCountId = countId
        getCycleCountError?.let { throw it }
        return cycleCountDetail
    }

    override suspend fun submitCycleCount(
        countId: Int,
        lines: List<CycleCountSubmitLine>,
    ): CycleCountSubmitResult {
        lastSubmitCountId = countId
        lastSubmitLines = lines
        submitError?.let { throw it }
        return submitResult
    }

    override suspend fun createDirectAdjustment(input: DirectAdjustmentInput): DirectAdjustmentResult {
        lastDirectAdjustment = input
        directAdjustmentError?.let { throw it }
        return directAdjustmentResult
    }

    override suspend fun listPendingAdjustments(
        warehouseId: Int?,
        page: Int,
        perPage: Int,
    ): PendingAdjustmentsPage {
        lastPendingWarehouseId = warehouseId
        lastPendingPage = page
        lastPendingPerPage = perPage
        pendingError?.let { throw it }
        return pendingResult
    }

    override suspend fun reviewAdjustments(
        decisions: List<AdjustmentReviewDecision>,
    ): ReviewAdjustmentsResult {
        lastReviewDecisions = decisions
        reviewError?.let { throw it }
        return reviewResult
    }

    companion object {
        fun sampleBinLookup(
            binId: Int = 7,
            warehouseId: Int = 1,
            binCode: String = "A-01-01",
        ): BinLookup = BinLookup(
            binId = binId,
            warehouseId = warehouseId,
            binCode = binCode,
            binBarcode = "BIN-$binCode",
            binType = "STORAGE",
            zoneName = "Zone A",
        )

        fun sampleLookup(
            itemId: Int = 42,
            sku: String = "SKU-42",
            itemName: String = "Widget",
            locations: List<ItemStockLocation> = listOf(
                ItemStockLocation(
                    binId = 7,
                    binCode = "A-01-01",
                    binType = "STORAGE",
                    zoneName = "Zone A",
                    quantityOnHand = 10.0,
                    quantityAllocated = 2.0,
                    quantityAvailable = 8.0,
                    lotNumber = "LOT-1",
                ),
            ),
        ): ItemBarcodeLookup = ItemBarcodeLookup(
            itemId = itemId,
            sku = sku,
            itemName = itemName,
            upc = "012345678905",
            locations = locations,
        )

        fun samplePage(
            itemId: Int = 42,
            page: Int = 1,
            perPage: Int = 50,
            total: Int = 1,
        ): InventoryPage {
            val stock = InventoryStock(
                inventoryId = 1,
                itemId = itemId,
                binId = 7,
                warehouseId = 1,
                quantityOnHand = 10.0,
                quantityAllocated = 2.0,
                quantityAvailable = 8.0,
                committedToOrders = 0.0,
                lotNumber = "LOT-1",
                sku = "SKU-42",
                itemName = "Widget",
                binCode = "A-01-01",
                zoneName = "Zone A",
                lastCountedAt = null,
            )
            return InventoryPage(
                items = listOf(stock),
                page = page,
                perPage = perPage,
                total = total,
                pages = if (total == 0) 0 else ((total + perPage - 1) / perPage),
            )
        }

        fun sampleSummary(
            countId: Int = 10,
            warehouseId: Int = 1,
            binId: Int = 7,
            status: CycleCountStatus = CycleCountStatus.PENDING,
        ): CycleCountSummary = CycleCountSummary(
            countId = countId,
            warehouseId = warehouseId,
            binId = binId,
            binCode = "A-01-01",
            status = status,
            lineCount = 1,
            assignedTo = null,
        )

        fun sampleDetail(
            countId: Int = 10,
            status: CycleCountStatus = CycleCountStatus.PENDING,
            lines: List<CycleCountLine> = listOf(
                CycleCountLine(
                    countLineId = 100,
                    itemId = 42,
                    sku = "SKU-42",
                    itemName = "Widget",
                    expectedQuantity = 10.0,
                ),
            ),
        ): CycleCountDetail = CycleCountDetail(
            countId = countId,
            warehouseId = 1,
            binId = 7,
            binCode = "A-01-01",
            status = status,
            showExpected = true,
            lines = lines,
        )

        fun sampleSubmitResult(
            countId: Int = 10,
            status: CycleCountStatus = CycleCountStatus.COMPLETED,
        ): CycleCountSubmitResult = CycleCountSubmitResult(
            countId = countId,
            binCode = "A-01-01",
            status = status,
            totalLines = 1,
            linesMatched = 1,
            linesWithVariance = 0,
        )

        fun sampleDirectAdjustmentResult(
            adjustmentId: Int = 55,
            status: InventoryAdjustmentStatus = InventoryAdjustmentStatus.APPROVED,
            quantityChange: Int = 3,
        ): DirectAdjustmentResult = DirectAdjustmentResult(
            adjustmentId = adjustmentId,
            status = status,
            quantityChange = quantityChange,
            message = "Adjustment applied",
        )

        fun sampleDirectInput(
            itemId: Int = 42,
            binId: Int = 7,
            warehouseId: Int = 1,
            type: InventoryAdjustmentType = InventoryAdjustmentType.ADD,
            quantity: Int = 3,
            reason: String = "Found stock",
        ): DirectAdjustmentInput = DirectAdjustmentInput(
            itemId = itemId,
            binId = binId,
            warehouseId = warehouseId,
            type = type,
            quantity = quantity,
            reason = reason,
        )

        fun samplePendingAdjustment(
            adjustmentId: Int = 501,
            cycleCountId: Int? = 10,
            quantityChange: Double = -2.0,
        ): PendingAdjustment = PendingAdjustment(
            adjustmentId = adjustmentId,
            itemId = 42,
            binId = 7,
            warehouseId = 1,
            quantityChange = quantityChange,
            expectedQuantity = 10.0,
            countedQuantity = 8.0,
            reasonCode = "CYCLE_COUNT",
            reasonDetail = "Variance",
            status = InventoryAdjustmentStatus.PENDING,
            adjustedBy = "counter",
            adjustedAt = "2026-12-01T12:00:00Z",
            cycleCountId = cycleCountId,
            sku = "SKU-42",
            itemName = "Widget",
            binCode = "A-01-01",
        )

        fun samplePendingPage(
            adjustments: List<PendingAdjustment> = listOf(samplePendingAdjustment()),
            page: Int = 1,
            perPage: Int = 200,
        ): PendingAdjustmentsPage = PendingAdjustmentsPage(
            adjustments = adjustments,
            total = adjustments.size,
            page = page,
            perPage = perPage,
            pages = 1,
        )
    }
}
