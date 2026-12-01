package com.tecnotactil.smartwms.infrastructure.di

import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.auth.AuthTokenProvider
import com.tecnotactil.smartwms.infrastructure.auth.EmptyAuthTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * App-wide infrastructure: one ApiConfig, one token provider, one HttpClient, one ApiClient.
 * Features must not create their own clients.
 */
fun infrastructureModule(
    engineFactory: HttpClientEngineFactory<*>,
    apiConfig: ApiConfig = ApiConfig.default(),
): Module = module {
    single { apiConfig }
    single<AuthTokenProvider> { EmptyAuthTokenProvider() }
    single<HttpClient> {
        ApiClient.createHttpClient(
            engineFactory = engineFactory,
            config = get(),
            tokenProvider = get(),
        )
    }
    single { ApiClient(httpClient = get(), config = get()) }
}
