package com.tecnotactil.smartwms.feature.receiving.di

import com.tecnotactil.smartwms.feature.receiving.data.datasource.remote.ReceivingRemoteDataSource
import com.tecnotactil.smartwms.feature.receiving.data.repository.ReceivingRepositoryImpl
import com.tecnotactil.smartwms.feature.receiving.domain.repository.ReceivingRepository
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.CancelReceiptsUseCase
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.LookupPurchaseOrderUseCase
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.ReceiveGoodsUseCase
import org.koin.dsl.module

/**
 * Feature DI — same role as webapp receiving.dependencies.ts.
 * Uses infrastructure ApiClient singleton; does not create HTTP clients.
 */
val receivingModule = module {
    factory { ReceivingRemoteDataSource(api = get()) }
    factory<ReceivingRepository> { ReceivingRepositoryImpl(remote = get()) }
    factory { LookupPurchaseOrderUseCase(repository = get()) }
    factory { ReceiveGoodsUseCase(repository = get()) }
    factory { CancelReceiptsUseCase(repository = get()) }
}
