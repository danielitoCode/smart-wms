package com.tecnotactil.smartwms.feature.auth.data.datasource.remote

import com.tecnotactil.smartwms.feature.auth.data.dto.LoginRequestDto
import com.tecnotactil.smartwms.feature.auth.data.dto.LoginResponseDto
import com.tecnotactil.smartwms.feature.auth.data.dto.RefreshResponseDto
import com.tecnotactil.smartwms.feature.auth.data.dto.UserDto
import com.tecnotactil.smartwms.infrastructure.api.ApiClient

class AuthRemoteDataSource(
    private val api: ApiClient,
) {
    suspend fun login(username: String, password: String): LoginResponseDto =
        api.post(
            path = "/api/auth/login",
            body = LoginRequestDto(username = username, password = password),
            anonymous = true,
        )

    suspend fun me(): UserDto =
        api.get("/api/auth/me")

    suspend fun refresh(): RefreshResponseDto =
        api.post("/api/auth/refresh")
}
