package com.tecnotactil.smartwms.feature.transfer.data.repository

import com.tecnotactil.smartwms.feature.transfer.data.datasource.remote.TransferRemoteDataSource
import com.tecnotactil.smartwms.feature.transfer.data.mapper.TransferMapper
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferInput
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferResult
import com.tecnotactil.smartwms.feature.transfer.domain.repository.TransferRepository

class TransferRepositoryImpl(
    private val remote: TransferRemoteDataSource,
) : TransferRepository {
    override suspend fun move(input: BinTransferInput): BinTransferResult =
        TransferMapper.toResult(remote.move(input))
}
