package com.tecnotactil.smartwms.feature.putaway.domain.entity

/** Put-away — staging → storage. Contracts match webapp putaway feature. */
data class PendingPutawayItem(
    val inventoryId: Int,
    val itemId: Int,
    val sku: String,
    val itemName: String,
    val quantity: Double,
    val binId: Int,
    val binCode: String,
    val lotNumber: String?,
)

data class SuggestedBin(
    val binId: Int,
    val binCode: String,
    val binBarcode: String?,
    val zoneName: String?,
    val priority: Int?,
)

data class PutawaySuggestion(
    val itemId: Int,
    val sku: String,
    val itemName: String,
    val preferredBin: SuggestedBin?,
    val suggestedBin: SuggestedBin?,
)

data class ConfirmPutawayInput(
    val itemId: Int,
    val fromBinId: Int,
    val toBinId: Int,
    val quantity: Double,
    val lotNumber: String? = null,
)

data class ConfirmPutawayResult(
    val message: String,
    val transferId: Int,
    val item: String,
    val fromBin: String,
    val toBin: String,
    val quantity: Double,
)

/** POST /api/putaway/update-preferred */
data class UpdatePreferredInput(
    val itemId: Int,
    val binId: Int,
    val setAsPrimary: Boolean = true,
)

data class UpdatePreferredResult(
    val message: String,
    val itemId: Int,
    val binId: Int,
    val binCode: String,
)
