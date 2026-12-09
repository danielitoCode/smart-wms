package com.tecnotactil.smartwms.feature.inventory.data.datasource.remote

import com.tecnotactil.smartwms.feature.inventory.data.dto.AdjustmentDecisionDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.BinLookupDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CreateCycleCountRequestDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CreateCycleCountResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountDetailDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountSubmitRequestDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.CycleCountSubmitResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.DirectAdjustmentRequestDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.DirectAdjustmentResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.InventoryOverviewDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.ItemBarcodeLookupDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.PendingAdjustmentsResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.ReviewAdjustmentsRequestDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.ReviewAdjustmentsResponseDto
import com.tecnotactil.smartwms.feature.inventory.data.mapper.InventoryMapper
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewDecision
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentInput
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentType
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

class InventoryRemoteDataSource(
    private val api: ApiClient,
) {
    suspend fun lookupBarcode(barcode: String): ItemBarcodeLookupDto {
        val encoded = barcode.encodeURLPathPart()
        return api.get("/api/lookup/item/$encoded")
    }

    suspend fun lookupBin(barcodeOrCode: String): BinLookupDto {
        val encoded = barcodeOrCode.encodeURLPathPart()
        return api.get("/api/lookup/bin/$encoded")
    }

    suspend fun getOverview(
        warehouseId: Int? = null,
        itemId: Int? = null,
        binId: Int? = null,
        query: String? = null,
        page: Int = 1,
        perPage: Int = 50,
    ): InventoryOverviewDto {
        val params = buildList {
            if (warehouseId != null) add("warehouse_id" to warehouseId.toString())
            if (itemId != null) add("item_id" to itemId.toString())
            if (binId != null) add("bin_id" to binId.toString())
            val q = query?.trim().orEmpty()
            if (q.isNotEmpty()) add("q" to q)
            add("page" to page.toString())
            add("per_page" to perPage.toString())
        }
        val qs = params.joinToString("&") { (k, v) -> "$k=$v" }
        return api.get("/api/admin/inventory?$qs")
    }

    suspend fun createCycleCounts(warehouseId: Int, binIds: List<Int>): CreateCycleCountResponseDto =
        api.post(
            "/api/inventory/cycle-count/create",
            body = CreateCycleCountRequestDto(warehouseId = warehouseId, binIds = binIds),
        )

    suspend fun getCycleCount(countId: Int): CycleCountDetailDto =
        api.get("/api/inventory/cycle-count/$countId")

    suspend fun submitCycleCount(
        countId: Int,
        lines: List<CycleCountSubmitLine>,
    ): CycleCountSubmitResponseDto {
        val payloadLines = lines.map { line ->
            when (line) {
                is CycleCountSubmitLine.Expected -> buildJsonObject {
                    put("count_line_id", JsonPrimitive(line.countLineId))
                    put("counted_quantity", JsonPrimitive(line.countedQuantity))
                }
                is CycleCountSubmitLine.Unexpected -> buildJsonObject {
                    put("unexpected", JsonPrimitive(true))
                    put("item_id", JsonPrimitive(line.itemId))
                    line.sku?.let { put("sku", JsonPrimitive(it)) }
                    put("counted_quantity", JsonPrimitive(line.countedQuantity))
                }
            }
        }
        return api.post(
            "/api/inventory/cycle-count/submit",
            body = CycleCountSubmitRequestDto(countId = countId, lines = payloadLines),
        )
    }

    suspend fun createDirectAdjustment(input: DirectAdjustmentInput): DirectAdjustmentResponseDto =
        api.post(
            "/api/admin/adjustments/direct",
            body = DirectAdjustmentRequestDto(
                itemId = input.itemId,
                binId = input.binId,
                warehouseId = input.warehouseId,
                adjustmentType = when (input.type) {
                    InventoryAdjustmentType.ADD -> "ADD"
                    InventoryAdjustmentType.REMOVE -> "REMOVE"
                },
                quantity = input.quantity,
                reason = input.reason,
            ),
        )

    suspend fun listPendingAdjustments(
        warehouseId: Int? = null,
        page: Int = 1,
        perPage: Int = 200,
    ): PendingAdjustmentsResponseDto {
        val params = buildList {
            if (warehouseId != null) add("warehouse_id" to warehouseId.toString())
            add("page" to page.toString())
            add("per_page" to perPage.toString())
        }
        val qs = params.joinToString("&") { (k, v) -> "$k=$v" }
        return api.get("/api/admin/adjustments/pending?$qs")
    }

    suspend fun reviewAdjustments(
        decisions: List<AdjustmentReviewDecision>,
    ): ReviewAdjustmentsResponseDto =
        api.post(
            "/api/admin/adjustments/review",
            body = ReviewAdjustmentsRequestDto(
                decisions = decisions.map(InventoryMapper::toReviewDecisionDto),
            ),
        )
}
