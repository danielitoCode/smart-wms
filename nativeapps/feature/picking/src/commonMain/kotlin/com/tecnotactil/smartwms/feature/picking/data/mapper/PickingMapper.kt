package com.tecnotactil.smartwms.feature.picking.data.mapper

import com.tecnotactil.smartwms.feature.picking.data.dto.ActiveBatchDto
import com.tecnotactil.smartwms.feature.picking.data.dto.MessageDto
import com.tecnotactil.smartwms.feature.picking.data.dto.PickTaskDto
import com.tecnotactil.smartwms.feature.picking.domain.entity.ActiveBatch
import com.tecnotactil.smartwms.feature.picking.domain.entity.PickTask
import com.tecnotactil.smartwms.feature.picking.domain.entity.SimpleMessageResult

object PickingMapper {
    fun toActiveBatch(dto: ActiveBatchDto) = ActiveBatch(
        active = dto.active == true && dto.batchId != null,
        batchId = dto.batchId,
        totalPicks = dto.totalPicks ?: 0,
        completedPicks = dto.completedPicks ?: 0,
        totalOrders = dto.totalOrders ?: 0,
        createdAt = dto.createdAt,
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
}
