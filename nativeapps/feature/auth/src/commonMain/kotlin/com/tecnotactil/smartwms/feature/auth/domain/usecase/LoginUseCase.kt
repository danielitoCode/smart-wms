package com.tecnotactil.smartwms.feature.auth.domain.usecase

import com.tecnotactil.smartwms.feature.auth.domain.entity.Credentials
import com.tecnotactil.smartwms.feature.auth.domain.entity.LoginResult
import com.tecnotactil.smartwms.feature.auth.domain.repository.AuthRepository

class LoginUseCase(
    private val repository: AuthRepository,
) {
    suspend fun execute(credentials: Credentials): LoginResult {
        val username = credentials.username.trim()
        val password = credentials.password
        require(username.isNotEmpty()) { "username is required" }
        require(password.isNotEmpty()) { "password is required" }
        return repository.login(Credentials(username, password))
    }
}
