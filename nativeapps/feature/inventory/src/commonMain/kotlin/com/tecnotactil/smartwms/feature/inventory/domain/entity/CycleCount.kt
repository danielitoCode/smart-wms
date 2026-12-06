package com.tecnotactil.smartwms.feature.inventory.domain.entity

/** Cycle-count workflow status — mirrors Flask inventory endpoints. */
enum class CycleCountStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    VARIANCE,
    CANCELLED,
}

val SUBMITTABLE_CYCLE_COUNT_STATUSES: Set<CycleCountStatus> =
    setOf(CycleCountStatus.PENDING, CycleCountStatus.IN_PROGRESS)

fun canSubmitCycleCount(status: CycleCountStatus): Boolean =
    status in SUBMITTABLE_CYCLE_COUNT_STATUSES

data class CycleCountSummary(
    val countId: Int,
    val warehouseId: Int,
    val binId: Int,
    val binCode: String,
    val status: CycleCountStatus,
    val lineCount: Int,
    val assignedTo: String? = null,
)

data class CycleCountLine(
    val countLineId: Int,
    val itemId: Int,
    val sku: String,
    val itemName: String,
    val upc: String? = null,
    val expectedQuantity: Double,
    val countedQuantity: Double? = null,
    val variance: Double? = null,
    val scanned: Boolean = false,
    val unexpected: Boolean = false,
)

data class CycleCountDetail(
    val countId: Int,
    val warehouseId: Int,
    val binId: Int,
    val binCode: String,
    val binBarcode: String? = null,
    val status: CycleCountStatus,
    val assignedTo: String? = null,
    val createdAt: String? = null,
    val showExpected: Boolean = true,
    val lines: List<CycleCountLine> = emptyList(),
)

/** Payload line for POST /api/inventory/cycle-count/submit. */
sealed interface CycleCountSubmitLine {
    val countedQuantity: Int

    data class Expected(
        val countLineId: Int,
        override val countedQuantity: Int,
    ) : CycleCountSubmitLine

    data class Unexpected(
        val itemId: Int,
        val sku: String? = null,
        override val countedQuantity: Int,
    ) : CycleCountSubmitLine
}

data class CycleCountVariance(
    val sku: String,
    val expected: Double,
    val counted: Double,
    val variance: Double,
    val adjustmentId: Int,
    val unexpected: Boolean = false,
)

data class CycleCountSubmitResult(
    val countId: Int,
    val binCode: String,
    val status: CycleCountStatus,
    val totalLines: Int,
    val linesMatched: Int,
    val linesWithVariance: Int,
    val adjustments: List<CycleCountVariance> = emptyList(),
)
