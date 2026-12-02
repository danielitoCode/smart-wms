package com.tecnotactil.smartwms.feature.picking.data.mapper

import com.tecnotactil.smartwms.feature.picking.data.dto.ActiveBatchDto
import com.tecnotactil.smartwms.feature.picking.data.dto.CreateBatchDto
import com.tecnotactil.smartwms.feature.picking.data.dto.MessageDto
import com.tecnotactil.smartwms.feature.picking.data.dto.PickTaskDto
import com.tecnotactil.smartwms.feature.picking.data.dto.WaveCreateDto
import com.tecnotactil.smartwms.feature.picking.data.dto.WaveValidateDto
import com.tecnotactil.smartwms.feature.picking.domain.entity.ActiveBatch
import com.tecnotactil.smartwms.feature.picking.domain.entity.CreateBatchResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.PickTask
import com.tecnotactil.smartwms.feature.picking.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveCreateResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveOrderSummary
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveValidateResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveWarning

object PickingMapper {
    fun toActiveBatch(dto: ActiveBatchDto) = ActiveBatch(
        active = dto.active == true && dto.batchId != null,
        batchId = dto.batchId,
        totalPicks = dto.totalPicks ?: 0,
        completedPicks = dto.completedPicks ?: 0,
        totalOrders = dto.totalOrders ?: 0,
        createdAt = dto.createdAt,
        warehouseId = dto.warehouseId,
        kind = dto.kind,
    )

    fun toPickTask(dto: PickTaskDto): PickTask? {
        if (dto.message != null && dto.pickTaskId == null && dto.taskId == null) return null
        val id = dto.pickTaskId ?: dto.taskId ?: return null
        return PickTask(
            pickTaskId = id,
            batchId = dto.batchId,
            itemId = dto.itemId,
            sku = dto.sku,
            itemName = dto.itemName ?: dto.name ?: "",
            upc = dto.upc,
            quantityToPick = dto.quantityToPick ?: dto.qtyToPick ?: 0.0,
            binId = dto.binId,
            binCode = dto.binCode,
            status = dto.status ?: "PENDING",
        )
    }

    fun toMessage(dto: MessageDto) = SimpleMessageResult(message = dto.message)

    fun toWaveValidate(dto: WaveValidateDto) = WaveValidateResult(
        valid = dto.valid == true,
        kind = dto.kind,
        toId = dto.toId,
        toNumber = dto.toNumber,
        batchNumber = dto.batchNumber,
        assignedTo = dto.assignedTo,
        toStatus = dto.toStatus,
        soNumber = dto.soNumber,
        soId = dto.soId,
        lineCount = dto.lineCount,
        totalUnits = dto.totalUnits,
        error = dto.error,
        batchId = dto.batchId,
        message = dto.message,
    )

    fun toWaveCreate(dto: WaveCreateDto) = WaveCreateResult(
        batchId = dto.batchId,
        batchNumber = dto.batchNumber,
        totalOrders = dto.totalOrders,
        totalPicks = dto.totalPicks,
        totalUnits = dto.totalUnits,
        orders = dto.orders.map {
            WaveOrderSummary(soId = it.soId, soNumber = it.soNumber, lineCount = it.lineCount)
        },
        firstPick = dto.firstPick?.let { toPickTask(it) },
        warnings = dto.warnings.map {
            WaveWarning(sku = it.sku, needed = it.needed, available = it.available)
        },
    )

    fun toCreateBatch(dto: CreateBatchDto) = CreateBatchResult(
        batchId = dto.batchId,
        batchNumber = dto.batchNumber ?: "BATCH-${dto.batchId}",
        totalOrders = dto.totalOrders ?: 0,
        totalItems = dto.totalItems ?: 0,
    )
}
