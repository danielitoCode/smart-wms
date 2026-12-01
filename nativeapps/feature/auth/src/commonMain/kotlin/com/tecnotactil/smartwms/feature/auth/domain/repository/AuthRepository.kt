package com.tecnotactil.smartwms.feature.auth.domain.repository

import com.tecnotactil.smartwms.feature.auth.domain.entity.Credentials
import com.tecnotactil.smartwms.feature.auth.domain.entity.LoginResult
import com.tecnotactil.smartwms.feature.auth.domain.entity.User

interface AuthRepository {
    /** POST /api/auth/login */
    suspend fun login(credentials: Credentials): LoginResult

    /** GET /api/auth/me */
    suspend fun getCurrentUser(): User

    /** POST /api/auth/refresh */
    suspend fun refreshToken(): String

    /** Clear local session (no backend call required). */
    suspend fun logout()
}
