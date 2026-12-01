package com.tecnotactil.smartwms.feature.receiving.data.repository

import com.tecnotactil.smartwms.feature.receiving.data.datasource.remote.ReceivingRemoteDataSource
import com.tecnotactil.smartwms.feature.receiving.data.mapper.ReceivingMapper
import com.tecnotactil.smartwms.feature.receiving.domain.entity.CancelReceiptsResult
import com.tecnotactil.smartwms.feature.receiving.domain.entity.PurchaseOrderDetail
import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveLineInput
import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveResult
import com.tecnotactil.smartwms.feature.receiving.domain.repository.ReceivingRepository

class ReceivingRepositoryImpl(
    private val remote: ReceivingRemoteDataSource,
) : ReceivingRepository {

    override suspend fun lookupByBarcode(barcode: String): PurchaseOrderDetail {
        val dto = remote.lookupByBarcode(barcode)
        return ReceivingMapper.toDetail(dto)
    }

    override suspend fun receive(poId: Int, items: List<ReceiveLineInput>): ReceiveResult {
        val dto = remote.receive(poId, items)
        return ReceivingMapper.toReceiveResult(dto)
    }

    override suspend fun cancelReceipts(poId: Int, receiptIds: List<Int>): CancelReceiptsResult {
        val dto = remote.cancelReceipts(poId, receiptIds)
        return ReceivingMapper.toCancelResult(dto)
    }
}
