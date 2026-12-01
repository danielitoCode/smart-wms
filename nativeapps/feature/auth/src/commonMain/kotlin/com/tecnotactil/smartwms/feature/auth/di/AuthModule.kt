package com.tecnotactil.smartwms.feature.auth.di

import com.tecnotactil.smartwms.feature.auth.data.datasource.remote.AuthRemoteDataSource
import com.tecnotactil.smartwms.feature.auth.data.repository.AuthRepositoryImpl
import com.tecnotactil.smartwms.feature.auth.domain.repository.AuthRepository
import com.tecnotactil.smartwms.feature.auth.domain.usecase.GetCurrentUserUseCase
import com.tecnotactil.smartwms.feature.auth.domain.usecase.LoginUseCase
import com.tecnotactil.smartwms.feature.auth.domain.usecase.LogoutUseCase
import org.koin.dsl.module

/** Feature DI — same role as webapp auth.dependencies.ts. */
val authModule = module {
    factory { AuthRemoteDataSource(api = get()) }
    factory<AuthRepository> {
        AuthRepositoryImpl(
            remote = get(),
            authSession = get(),
            warehouseContext = get(),
        )
    }
    factory { LoginUseCase(repository = get()) }
    factory { LogoutUseCase(repository = get()) }
    factory { GetCurrentUserUseCase(repository = get()) }
}
