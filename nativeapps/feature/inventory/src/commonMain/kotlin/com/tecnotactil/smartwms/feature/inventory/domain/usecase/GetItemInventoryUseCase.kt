package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryPage
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryQuery
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository

class GetItemInventoryUseCase(
    private val repository: InventoryRepository,
) {
    suspend fun execute(
        itemId: Int,
        warehouseId: Int? = null,
        page: Int = 1,
        perPage: Int = 50,
    ): InventoryPage {
        require(itemId > 0) { "itemId must be a positive integer" }
        require(page >= 1) { "page must be >= 1" }
        require(perPage in 1..500) { "perPage must be 1..500" }
        return repository.getItemInventory(
            itemId,
            InventoryQuery(
                warehouseId = warehouseId,
                itemId = itemId,
                page = page,
                perPage = perPage,
            ),
        )
    }
}
