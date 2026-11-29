package com.tecnotactil.smartwms.domain.entity

/**
 * Minimal purchase-order projection for floor receiving.
 * Expand fields as API contracts are ported from the webapp.
 */
data class PurchaseOrder(
    val id: String,
    val number: String,
    val vendorName: String? = null,
    val status: String? = null,
    val warehouseId: Int? = null,
)
