package com.tecnotactil.smartwms.feature.picking.data.datasource.remote

import com.tecnotactil.smartwms.feature.picking.data.dto.ActiveBatchDto
import com.tecnotactil.smartwms.feature.picking.data.dto.BatchIdRequestDto
import com.tecnotactil.smartwms.feature.picking.data.dto.ConfirmPickRequestDto
import com.tecnotactil.smartwms.feature.picking.data.dto.CreateBatchDto
import com.tecnotactil.smartwms.feature.picking.data.dto.CreateBatchRequestDto
import com.tecnotactil.smartwms.feature.picking.data.dto.MessageDto
import com.tecnotactil.smartwms.feature.picking.data.dto.PickTaskDto
import com.tecnotactil.smartwms.feature.picking.data.dto.ShortPickRequestDto
import com.tecnotactil.smartwms.feature.picking.data.dto.WaveCreateDto
import com.tecnotactil.smartwms.feature.picking.data.dto.WaveCreateRequestDto
import com.tecnotactil.smartwms.feature.picking.data.dto.WaveValidateDto
import com.tecnotactil.smartwms.feature.picking.data.dto.WaveValidateRequestDto
import com.tecnotactil.smartwms.feature.picking.domain.entity.ConfirmPickInput
import com.tecnotactil.smartwms.feature.picking.domain.entity.ShortPickInput
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import com.tecnotactil.smartwms.infrastructure.api.ApiError

class PickingRemoteDataSource(
    private val api: ApiClient,
) {
    suspend fun getActiveBatch(): ActiveBatchDto =
        api.get("/api/picking/active-batch")

    suspend fun getNextTask(batchId: Int): PickTaskDto? =
        try {
            api.get("/api/picking/batch/$batchId/next")
        } catch (e: ApiError) {
            if (e.status == 404) null else throw e
        }

    suspend fun confirm(input: ConfirmPickInput): MessageDto =
        api.post(
            "/api/picking/confirm",
            body = ConfirmPickRequestDto(
                pickTaskId = input.pickTaskId,
                scannedBarcode = input.scannedBarcode,
                quantityPicked = input.quantityPicked,
            ),
        )

    suspend fun short(input: ShortPickInput): MessageDto =
        api.post(
            "/api/picking/short",
            body = ShortPickRequestDto(
                pickTaskId = input.pickTaskId,
                quantityAvailable = input.quantityAvailable,
            ),
        )

    suspend fun completeBatch(batchId: Int): MessageDto =
        api.post("/api/picking/complete-batch", body = BatchIdRequestDto(batchId))

    suspend fun cancelBatch(batchId: Int): MessageDto =
        api.post("/api/picking/cancel-batch", body = BatchIdRequestDto(batchId))

    suspend fun waveValidate(soBarcode: String, warehouseId: Int): WaveValidateDto =
        api.post(
            "/api/picking/wave-validate",
            body = WaveValidateRequestDto(barcode = soBarcode, warehouseId = warehouseId),
        )

    suspend fun waveCreate(soIds: List<Int>, warehouseId: Int): WaveCreateDto =
        api.post(
            "/api/picking/wave-create",
            body = WaveCreateRequestDto(soIds = soIds, warehouseId = warehouseId),
        )

    suspend fun createBatch(soIdentifiers: List<String>, warehouseId: Int): CreateBatchDto =
        api.post(
            "/api/picking/create-batch",
            body = CreateBatchRequestDto(soIdentifiers = soIdentifiers, warehouseId = warehouseId),
        )
}
