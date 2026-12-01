package com.tecnotactil.smartwms.feature.auth.domain.usecase

import com.tecnotactil.smartwms.feature.auth.domain.repository.AuthRepository

class LogoutUseCase(
    private val repository: AuthRepository,
) {
    suspend fun execute() {
        repository.logout()
    }
}
