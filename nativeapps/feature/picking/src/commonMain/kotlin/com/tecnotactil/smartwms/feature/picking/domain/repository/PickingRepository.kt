package com.tecnotactil.smartwms.feature.picking.domain.repository

import com.tecnotactil.smartwms.feature.picking.domain.entity.ActiveBatch
import com.tecnotactil.smartwms.feature.picking.domain.entity.ConfirmPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.CreateBatchResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.PickTask
import com.tecnotactil.smartwms.feature.picking.domain.entity.ShortPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveCreateResult
import com.tecnotactil.smartwms.feature.picking.domain.entity.WaveValidateResult

interface PickingRepository {
    suspend fun getActiveBatch(): ActiveBatch
    suspend fun getNextTask(batchId: Int): PickTask?
    suspend fun confirm(input: ConfirmPickInput): SimpleMessageResult
    suspend fun short(input: ShortPickInput): SimpleMessageResult
    suspend fun completeBatch(batchId: Int): SimpleMessageResult
    suspend fun cancelBatch(batchId: Int): SimpleMessageResult

    /** POST /api/picking/wave-validate */
    suspend fun waveValidate(soBarcode: String, warehouseId: Int): WaveValidateResult

    /** POST /api/picking/wave-create */
    suspend fun waveCreate(soIds: List<Int>, warehouseId: Int): WaveCreateResult

    /** POST /api/picking/create-batch */
    suspend fun createBatch(soIdentifiers: List<String>, warehouseId: Int): CreateBatchResult
}
