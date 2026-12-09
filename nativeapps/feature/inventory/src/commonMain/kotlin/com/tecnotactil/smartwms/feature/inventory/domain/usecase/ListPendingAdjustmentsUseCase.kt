package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.PendingAdjustmentsPage
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

/**
 * Lists PENDING inventory adjustments (cycle-count variances and other pending rows).
 * Contract: GET /api/admin/adjustments/pending?warehouse_id=&page=&per_page=
 */
class ListPendingAdjustmentsUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(
        warehouseId: Int? = null,
        page: Int = 1,
        perPage: Int = 200,
    ): PendingAdjustmentsPage {
        if (warehouseId != null) {
            require(warehouseId > 0) { "warehouseId must be a positive integer" }
        }
        require(page >= 1) { "page must be a positive integer" }
        require(perPage in 1..1000) { "perPage must be between 1 and 1000" }
        return repository.listPendingAdjustments(
            warehouseId = warehouseId,
            page = page,
            perPage = perPage,
        )
    }
}
