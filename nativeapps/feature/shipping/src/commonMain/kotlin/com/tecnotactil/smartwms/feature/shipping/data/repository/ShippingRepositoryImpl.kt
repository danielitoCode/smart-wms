package com.tecnotactil.smartwms.feature.shipping.data.repository

import com.tecnotactil.smartwms.feature.shipping.data.datasource.remote.ShippingRemoteDataSource
import com.tecnotactil.smartwms.feature.shipping.data.mapper.ShippingMapper
import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentInput
import com.tecnotactil.smartwms.feature.shipping.domain.entity.FulfillShipmentResult
import com.tecnotactil.smartwms.feature.shipping.domain.entity.ShippingOrderDetail
import com.tecnotactil.smartwms.feature.shipping.domain.repository.ShippingRepository

class ShippingRepositoryImpl(
    private val remote: ShippingRemoteDataSource,
) : ShippingRepository {
    override suspend fun loadOrder(barcode: String): ShippingOrderDetail =
        ShippingMapper.toDetail(remote.loadOrder(barcode))

    override suspend fun fulfill(input: FulfillShipmentInput): FulfillShipmentResult =
        ShippingMapper.toFulfillResult(remote.fulfill(input))
}
