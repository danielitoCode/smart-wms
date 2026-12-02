package com.tecnotactil.smartwms.feature.packing.data.repository

import com.tecnotactil.smartwms.feature.packing.data.datasource.remote.PackingRemoteDataSource
import com.tecnotactil.smartwms.feature.packing.data.mapper.PackingMapper
import com.tecnotactil.smartwms.feature.packing.domain.entity.PackingOrderDetail
import com.tecnotactil.smartwms.feature.packing.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.packing.domain.entity.VerifyPackInput
import com.tecnotactil.smartwms.feature.packing.domain.repository.PackingRepository

class PackingRepositoryImpl(
    private val remote: PackingRemoteDataSource,
) : PackingRepository {
    override suspend fun loadOrder(barcode: String): PackingOrderDetail =
        PackingMapper.toDetail(remote.loadOrder(barcode))

    override suspend fun verify(input: VerifyPackInput): SimpleMessageResult =
        PackingMapper.toMessage(remote.verify(input))

    override suspend fun complete(soId: Int): SimpleMessageResult =
        PackingMapper.toMessage(remote.complete(soId))
}
