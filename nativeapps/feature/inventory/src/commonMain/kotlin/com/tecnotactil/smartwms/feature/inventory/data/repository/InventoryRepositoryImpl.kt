package com.tecnotactil.smartwms.feature.inventory.data.repository

import com.tecnotactil.smartwms.feature.inventory.data.datasource.remote.InventoryRemoteDataSource
import com.tecnotactil.smartwms.feature.inventory.data.mapper.InventoryMapper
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
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

class InventoryRepositoryImpl(
    private val remote: InventoryRemoteDataSource,
) : InventoryRepository {
    override suspend fun lookupBarcode(barcode: String): ItemBarcodeLookup =
        InventoryMapper.toBarcodeLookup(remote.lookupBarcode(barcode))

    override suspend fun lookupBin(barcodeOrCode: String): BinLookup =
        InventoryMapper.toBinLookup(remote.lookupBin(barcodeOrCode))

    override suspend fun getOverview(params: InventoryQuery): InventoryPage =
        InventoryMapper.toOverview(
            remote.getOverview(
                warehouseId = params.warehouseId,
                itemId = params.itemId,
                binId = params.binId,
                query = params.query,
                page = params.page,
                perPage = params.perPage,
            ),
        )

    override suspend fun getItemInventory(itemId: Int, params: InventoryQuery): InventoryPage =
        getOverview(params.copy(itemId = itemId))

    override suspend fun createCycleCounts(warehouseId: Int, binIds: List<Int>): List<CycleCountSummary> {
        val response = remote.createCycleCounts(warehouseId, binIds)
        return response.counts.map { InventoryMapper.toCycleCountSummary(it, warehouseId) }
    }

    override suspend fun getCycleCount(countId: Int): CycleCountDetail =
        InventoryMapper.toCycleCountDetail(remote.getCycleCount(countId))

    override suspend fun submitCycleCount(
        countId: Int,
        lines: List<CycleCountSubmitLine>,
    ): CycleCountSubmitResult =
        InventoryMapper.toSubmitResult(remote.submitCycleCount(countId, lines))

    override suspend fun createDirectAdjustment(input: DirectAdjustmentInput): DirectAdjustmentResult =
        InventoryMapper.toDirectAdjustmentResult(remote.createDirectAdjustment(input))

    override suspend fun listPendingAdjustments(
        warehouseId: Int?,
        page: Int,
        perPage: Int,
    ): PendingAdjustmentsPage =
        InventoryMapper.toPendingAdjustmentsPage(
            remote.listPendingAdjustments(
                warehouseId = warehouseId,
                page = page,
                perPage = perPage,
            ),
        )

    override suspend fun reviewAdjustments(
        decisions: List<AdjustmentReviewDecision>,
    ): ReviewAdjustmentsResult =
        InventoryMapper.toReviewResult(remote.reviewAdjustments(decisions))
}
