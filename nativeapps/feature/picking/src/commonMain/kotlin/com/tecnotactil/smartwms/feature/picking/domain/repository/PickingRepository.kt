package com.tecnotactil.smartwms.feature.picking.domain.repository

import com.tecnotactil.smartwms.feature.picking.domain.entity.ActiveBatch
import com.tecnotactil.smartwms.feature.picking.domain.entity.ConfirmPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.PickTask
import com.tecnotactil.smartwms.feature.picking.domain.entity.ShortPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.SimpleMessageResult

interface PickingRepository {
    suspend fun getActiveBatch(): ActiveBatch
    suspend fun getNextTask(batchId: Int): PickTask?
    suspend fun confirm(input: ConfirmPickInput): SimpleMessageResult
    suspend fun short(input: ShortPickInput): SimpleMessageResult
    suspend fun completeBatch(batchId: Int): SimpleMessageResult
    suspend fun cancelBatch(batchId: Int): SimpleMessageResult
}
