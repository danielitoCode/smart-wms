package com.tecnotactil.smartwms.feature.auth.domain.entity

/** Domain user — mirrors webapp auth entity from /api/auth/login and /api/auth/me. */
data class User(
    val userId: Int,
    val username: String,
    val fullName: String,
    val role: String,
    val warehouseId: Int?,
    val warehouseIds: List<Int>,
    val allowedFunctions: List<String>,
    val isActive: Boolean,
    val requirePacking: Boolean,
)

data class Credentials(
    val username: String,
    val password: String,
)

data class LoginResult(
    val token: String,
    val user: User,
)
