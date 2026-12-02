package com.tecnotactil.smartwms.feature.packing.domain.repository

import com.tecnotactil.smartwms.feature.packing.domain.entity.PackingOrderDetail
import com.tecnotactil.smartwms.feature.packing.domain.entity.SimpleMessageResult
import com.tecnotactil.smartwms.feature.packing.domain.entity.VerifyPackInput

interface PackingRepository {
    suspend fun loadOrder(barcode: String): PackingOrderDetail
    suspend fun verify(input: VerifyPackInput): SimpleMessageResult
    suspend fun complete(soId: Int): SimpleMessageResult
}
