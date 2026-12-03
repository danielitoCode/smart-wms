package com.tecnotactil.smartwms.feature.inventory.data.datasource.remote

import com.tecnotactil.smartwms.feature.inventory.data.dto.InventoryOverviewDto
import com.tecnotactil.smartwms.feature.inventory.data.dto.ItemBarcodeLookupDto
import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import io.ktor.http.encodeURLPathPart

class InventoryRemoteDataSource(
    private val api: ApiClient,
) {
    suspend fun lookupBarcode(barcode: String): ItemBarcodeLookupDto {
        val encoded = barcode.encodeURLPathPart()
        return api.get("/api/lookup/item/$encoded")
    }

    suspend fun getOverview(
        warehouseId: Int? = null,
        itemId: Int? = null,
        binId: Int? = null,
        query: String? = null,
        page: Int = 1,
        perPage: Int = 50,
    ): InventoryOverviewDto {
        val params = buildList {
            if (warehouseId != null) add("warehouse_id" to warehouseId.toString())
            if (itemId != null) add("item_id" to itemId.toString())
            if (binId != null) add("bin_id" to binId.toString())
            val q = query?.trim().orEmpty()
            if (q.isNotEmpty()) add("q" to q)
            add("page" to page.toString())
            add("per_page" to perPage.toString())
        }
        val qs = params.joinToString("&") { (k, v) -> "$k=$v" }
        return api.get("/api/admin/inventory?$qs")
    }
}
