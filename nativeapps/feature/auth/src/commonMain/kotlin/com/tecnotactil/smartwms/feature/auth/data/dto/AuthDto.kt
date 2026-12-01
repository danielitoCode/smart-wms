package com.tecnotactil.smartwms.feature.auth.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    @SerialName("user_id") val userId: Int,
    @SerialName("username") val username: String,
    @SerialName("full_name") val fullName: String = "",
    @SerialName("role") val role: String = "",
    @SerialName("warehouse_id") val warehouseId: Int? = null,
    @SerialName("warehouse_ids") val warehouseIds: List<Int> = emptyList(),
    @SerialName("allowed_functions") val allowedFunctions: List<String> = emptyList(),
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("require_packing") val requirePacking: Boolean = false,
)

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String,
)

@Serializable
data class LoginResponseDto(
    val token: String,
    val user: UserDto,
)

@Serializable
data class RefreshResponseDto(
    val token: String,
)
