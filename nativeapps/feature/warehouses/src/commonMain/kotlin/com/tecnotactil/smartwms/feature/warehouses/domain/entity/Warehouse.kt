package com.tecnotactil.smartwms.feature.warehouses.domain.entity

data class Warehouse(
    val id: Int,
    val code: String,
    val name: String,
    val active: Boolean,
)
