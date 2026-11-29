package com.tecnotactil.smartwms.feature.receiving

import com.tecnotactil.smartwms.domain.entity.PurchaseOrder
import com.tecnotactil.smartwms.domain.repository.ReceivingRepository

/**
 * Floor receiving: resolve a PO by barcode / number.
 * Validation stays in the use case; HTTP lives in the repository implementation.
 */
class LookupPurchaseOrderUseCase(
    private val repository: ReceivingRepository,
) {
    suspend fun execute(query: String): PurchaseOrder? {
        val normalized = query.trim()
        require(normalized.isNotEmpty()) { "Purchase order query must not be empty" }
        return repository.lookupPurchaseOrder(normalized)
    }
}
