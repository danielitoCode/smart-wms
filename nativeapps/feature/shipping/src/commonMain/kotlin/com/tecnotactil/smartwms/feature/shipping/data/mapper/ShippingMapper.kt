package com.tecnotactil.smartwms.feature.shipping.data.mapper

import com.tecnotactil.smartwms.feature.shipping.data.dto.FulfillResponseDto
import com.tecnotactil.smartwms.feature.shipping.data.dto.ShippingOrderResponseDto
import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentResult
import com.tecnotactil.smartwms.feature.shipping.domain.entity.ShippingLine
import com.tecnotactil.smartwms.feature.shipping.domain.entity.ShippingOrderDetail
import com.tecnotactil.smartwms.feature.shipping.domain.entity.ShippingSalesOrder

object ShippingMapper {
    fun toDetail(dto: ShippingOrderResponseDto): ShippingOrderDetail {
        val lines = dto.lines.map {
            ShippingLine(
                sku = it.sku,
                quantity = it.quantity ?: it.qty ?: it.quantityOrdered ?: 0.0,
                itemName = it.itemName,
            )
        }
        return ShippingOrderDetail(
            salesOrder = ShippingSalesOrder(
                soId = dto.salesOrder.soId,
                soNumber = dto.salesOrder.soNumber,
                status = dto.salesOrder.status,
            ),
            lines = lines,
            totalItems = dto.totalItems ?: lines.sumOf { it.quantity },
            totalLines = dto.totalLines ?: lines.size,
        )
    }

    fun toFulfillResult(dto: FulfillResponseDto) = FulfillShipmentResult(
        message = dto.message,
        fulfillmentId = dto.fulfillmentId,
        soNumber = dto.soNumber,
        trackingNumber = dto.trackingNumber,
        carrier = dto.carrier,
        linesShipped = dto.linesShipped ?: 0,
        totalQuantity = dto.totalQuantity ?: 0.0,
    )
}
