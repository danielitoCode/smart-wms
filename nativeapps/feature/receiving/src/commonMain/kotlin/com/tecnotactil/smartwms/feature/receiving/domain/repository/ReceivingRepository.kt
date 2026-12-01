package com.tecnotactil.smartwms.feature.receiving.domain.repository

import com.tecnotactil.smartwms.feature.receiving.domain.entity.CancelReceiptsResult
import com.tecnotactil.smartwms.feature.receiving.domain.entity.PurchaseOrderDetail
import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveLineInput
import com.tecnotactil.smartwms.feature.receiving.domain.entity.ReceiveResult

interface ReceivingRepository {
    /** GET /api/receiving/po/{barcode} */
    suspend fun lookupByBarcode(barcode: String): PurchaseOrderDetail

    /** POST /api/receiving/receive */
    suspend fun receive(poId: Int, items: List<ReceiveLineInput>): ReceiveResult

    /** POST /api/receiving/cancel */
    suspend fun cancelReceipts(poId: Int, receiptIds: List<Int>): CancelReceiptsResult
}
