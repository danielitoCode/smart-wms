package com.tecnotactil.smartwms.feature.auth.data.repository

import com.tecnotactil.smartwms.feature.auth.data.datasource.remote.AuthRemoteDataSource
import com.tecnotactil.smartwms.feature.auth.data.mapper.AuthMapper
import com.tecnotactil.smartwms.feature.auth.domain.entity.Credentials
import com.tecnotactil.smartwms.feature.auth.domain.entity.LoginResult
import com.tecnotactil.smartwms.feature.auth.domain.entity.User
import com.tecnotactil.smartwms.feature.auth.domain.repository.AuthRepository
import com.tecnotactil.smartwms.infrastructure.auth.AuthSession
import com.tecnotactil.smartwms.infrastructure.warehouse.WarehouseContext

class AuthRepositoryImpl(
    private val remote: AuthRemoteDataSource,
    private val authSession: AuthSession,
    private val warehouseContext: WarehouseContext,
) : AuthRepository {

    override suspend fun login(credentials: Credentials): LoginResult {
        val dto = remote.login(credentials.username, credentials.password)
        val user = AuthMapper.toUser(dto.user)
        if (!user.isActive) {
            error("User is inactive")
        }
        authSession.setSession(
            token = dto.token,
            user = AuthSession.AuthUser(
                userId = user.userId,
                username = user.username,
                fullName = user.fullName,
                role = user.role,
                warehouseIds = user.warehouseIds,
            ),
        )
        warehouseContext.syncFromUser(user.warehouseIds)
        return LoginResult(token = dto.token, user = user)
    }

    override suspend fun getCurrentUser(): User {
        val dto = remote.me()
        val user = AuthMapper.toUser(dto)
        val token = authSession.getToken()
        if (token != null) {
            authSession.setSession(
                token = token,
                user = AuthSession.AuthUser(
                    userId = user.userId,
                    username = user.username,
                    fullName = user.fullName,
                    role = user.role,
                    warehouseIds = user.warehouseIds,
                ),
            )
        }
        warehouseContext.syncFromUser(user.warehouseIds)
        return user
    }

    override suspend fun refreshToken(): String {
        val dto = remote.refresh()
        val current = authSession.getUser()
        authSession.setSession(
            token = dto.token,
            user = current ?: AuthSession.AuthUser(
                userId = 0,
                username = "",
                fullName = "",
                role = "",
            ),
        )
        return dto.token
    }

    override suspend fun logout() {
        authSession.clear()
        warehouseContext.clear()
    }
}
