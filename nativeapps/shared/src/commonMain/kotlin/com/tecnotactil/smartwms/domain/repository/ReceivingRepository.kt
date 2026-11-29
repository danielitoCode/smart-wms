package com.tecnotactil.smartwms.domain.repository

import com.tecnotactil.smartwms.domain.entity.PurchaseOrder

/**
 * Port for receiving operations. Implemented later in data layer.
 */
interface ReceivingRepository {
    suspend fun lookupPurchaseOrder(query: String): PurchaseOrder?
}
