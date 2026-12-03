package com.tecnotactil.smartwms.feature.inventory.data.dto

import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body stored in outbox / posted live to POST /api/inventory/cycle-count/submit.
 * Mirrors Flask contract (snake_case).
 */
@Serializable
data class CycleCountSubmitOutboxPayload(
    @SerialName("count_id") val countId: Int,
    val lines: List<CycleCountSubmitOutboxLine>,
)

@Serializable
data class CycleCountSubmitOutboxLine(
    @SerialName("count_line_id") val countLineId: Int? = null,
    @SerialName("counted_quantity") val countedQuantity: Int,
    val unexpected: Boolean? = null,
    @SerialName("item_id") val itemId: Int? = null,
    val sku: String? = null,
)

fun CycleCountSubmitLine.toOutboxLine(): CycleCountSubmitOutboxLine =
    when (this) {
        is CycleCountSubmitLine.Expected -> CycleCountSubmitOutboxLine(
            countLineId = countLineId,
            countedQuantity = countedQuantity,
        )
        is CycleCountSubmitLine.Unexpected -> CycleCountSubmitOutboxLine(
            countedQuantity = countedQuantity,
            unexpected = true,
            itemId = itemId,
            sku = sku,
        )
    }

fun buildCycleCountSubmitPayload(
    countId: Int,
    lines: List<CycleCountSubmitLine>,
): CycleCountSubmitOutboxPayload =
    CycleCountSubmitOutboxPayload(
        countId = countId,
        lines = lines.map { it.toOutboxLine() },
    )
