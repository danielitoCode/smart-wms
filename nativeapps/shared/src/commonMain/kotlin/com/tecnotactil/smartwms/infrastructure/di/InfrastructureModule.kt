package com.tecnotactil.smartwms.infrastructure.di

import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.auth.AuthSession
import com.tecnotactil.smartwms.infrastructure.auth.AuthTokenProvider
import com.tecnotactil.smartwms.infrastructure.cache.DataStorePreferencesStore
import com.tecnotactil.smartwms.infrastructure.cache.InMemoryPreferencesStore
import com.tecnotactil.smartwms.infrastructure.cache.PreferencesStore
import com.tecnotactil.smartwms.infrastructure.warehouse.WarehouseContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

/**
 * App-wide infrastructure — mirrors webapp core/infrastructure.
 * Features never create HttpClient, session, or preference stores.
 *
 * @param preferencesDataStorePath absolute path to the preferences file, or null for in-memory (tests).
 */
fun infrastructureModule(
    engineFactory: HttpClientEngineFactory<*>,
    apiConfig: ApiConfig = ApiConfig.default(),
    preferencesDataStorePath: String? = null,
): Module = module {
    single { apiConfig }
    single<PreferencesStore> {
        if (preferencesDataStorePath != null) {
            DataStorePreferencesStore.create(preferencesDataStorePath)
        } else {
            InMemoryPreferencesStore()
        }
    }
    single { AuthSession(preferences = get()) } binds arrayOf(AuthTokenProvider::class)
    single { WarehouseContext(preferences = get()) }
    single<HttpClient> {
        ApiClient.createHttpClient(
            engineFactory = engineFactory,
            config = get(),
        )
    }
    single {
        ApiClient(
            httpClient = get(),
            config = get(),
            tokenProvider = get(),
        )
    }
}
