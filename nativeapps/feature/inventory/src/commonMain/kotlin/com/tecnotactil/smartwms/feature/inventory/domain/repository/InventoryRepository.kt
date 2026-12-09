package com.tecnotactil.smartwms.feature.inventory.domain.repository

import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewDecision
import com.tecnotactil.smartwms.feature.inventory.domain.entity.BinLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountDetail
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSummary
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentInput
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentResult
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryQuery
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ItemBarcodeLookup
import com.tecnotactil.smartwms.feature.inventory.domain.entity.PendingAdjustmentsPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ReviewAdjustmentsResult

interface InventoryRepository {
    suspend fun lookupBarcode(barcode: String): ItemBarcodeLookup

    /** GET /api/lookup/bin/{barcode|code} */
    suspend fun lookupBin(barcodeOrCode: String): BinLookup

    suspend fun getOverview(params: InventoryQuery = InventoryQuery()): InventoryPage
    suspend fun getItemInventory(itemId: Int, params: InventoryQuery = InventoryQuery()): InventoryPage

    suspend fun createCycleCounts(warehouseId: Int, binIds: List<Int>): List<CycleCountSummary>
    suspend fun getCycleCount(countId: Int): CycleCountDetail
    suspend fun submitCycleCount(countId: Int, lines: List<CycleCountSubmitLine>): CycleCountSubmitResult

    /** POST /api/admin/adjustments/direct */
    suspend fun createDirectAdjustment(input: DirectAdjustmentInput): DirectAdjustmentResult

    /** GET /api/admin/adjustments/pending */
    suspend fun listPendingAdjustments(
        warehouseId: Int? = null,
        page: Int = 1,
        perPage: Int = 200,
    ): PendingAdjustmentsPage

    /** POST /api/admin/adjustments/review */
    suspend fun reviewAdjustments(decisions: List<AdjustmentReviewDecision>): ReviewAdjustmentsResult
}
