package com.tecnotactil.smartwms.feature.picking.data.repository

import com.tecnotactil.smartwms.feature.picking.data.datasource.remote.PickingRemoteDataSource
import com.tecnotactil.smartwms.feature.picking.data.mapper.PickingMapper
import com.tecnotactil.smartwms.feature.picking.domain.entity.ActiveBatch
import com.tecnotactil.smartwms.feature.picking.domain.entity.ConfirmPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.CreateBatchResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.PickTask
import com.tecnotactil.smartwms.feature.picking.domain.entity.ShortPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveCreateResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveValidateResult
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository

class PickingRepositoryImpl(
    private val remote: PickingRemoteDataSource,
) : PickingRepository {
    override suspend fun getActiveBatch(): ActiveBatch =
        PickingMapper.toActiveBatch(remote.getActiveBatch())

    override suspend fun getNextTask(batchId: Int): PickTask? {
        val dto = remote.getNextTask(batchId) ?: return null
        return PickingMapper.toPickTask(dto)
    }

    override suspend fun confirm(input: ConfirmPickInput): SimpleMessageResult =
        PickingMapper.toMessage(remote.confirm(input))

    override suspend fun short(input: ShortPickInput): SimpleMessageResult =
        PickingMapper.toMessage(remote.short(input))

    override suspend fun completeBatch(batchId: Int): SimpleMessageResult =
        PickingMapper.toMessage(remote.completeBatch(batchId))

    override suspend fun cancelBatch(batchId: Int): SimpleMessageResult =
        PickingMapper.toMessage(remote.cancelBatch(batchId))

    override suspend fun waveValidate(soBarcode: String, warehouseId: Int): WaveValidateResult =
        PickingMapper.toWaveValidate(remote.waveValidate(soBarcode, warehouseId))

    override suspend fun waveCreate(soIds: List<Int>, warehouseId: Int): WaveCreateResult =
        PickingMapper.toWaveCreate(remote.waveCreate(soIds, warehouseId))

    override suspend fun createBatch(
        soIdentifiers: List<String>,
        warehouseId: Int,
    ): CreateBatchResult =
        PickingMapper.toCreateBatch(remote.createBatch(soIdentifiers, warehouseId))
}
