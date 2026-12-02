package com.tecnotactil.smartwms.feature.packing.data.mapper

import com.tecnotactil.smartwms.feature.packing.data.dto.MessageDto
import com.tecnotactil.smartwms.feature.packing.data.dto.PackingOrderResponseDto
import com.tecnotactil.smartwms.feature.packing.domain.entity.PackingLine
import com.tecnotactil.smartwms.feature.packing.domain.entity.PackingOrderDetail
import com.tecnotactil.smartwms.feature.packing.domain.entity.PackingSalesOrder
import com.tecnotactil.smartwms.feature.packing.domain.entity.SimpleMessageResult

object PackingMapper {
    fun toDetail(dto: PackingOrderResponseDto) = PackingOrderDetail(
        salesOrder = PackingSalesOrder(
            soId = dto.salesOrder.soId,
            soNumber = dto.salesOrder.soNumber,
            status = dto.salesOrder.status,
        ),
        lines = dto.lines.map {
            PackingLine(
                sku = it.sku,
                quantityPicked = it.quantityPicked,
                quantityPacked = it.quantityPacked,
                packVerified = it.packVerified,
            )
        },
        calculatedWeightLbs = dto.calculatedWeightLbs ?: 0.0,
        totalItems = dto.totalItems ?: 0,
        itemsVerified = dto.itemsVerified ?: 0,
    )

    fun toMessage(dto: MessageDto) = SimpleMessageResult(message = dto.message)
}
