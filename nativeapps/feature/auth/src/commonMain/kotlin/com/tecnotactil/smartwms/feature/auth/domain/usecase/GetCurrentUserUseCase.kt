package com.tecnotactil.smartwms.feature.auth.domain.usecase

import com.tecnotactil.smartwms.feature.auth.domain.entity.User
import com.tecnotactil.smartwms.feature.auth.domain.repository.AuthRepository

class GetCurrentUserUseCase(
    private val repository: AuthRepository,
) {
    suspend fun execute(): User = repository.getCurrentUser()
}
