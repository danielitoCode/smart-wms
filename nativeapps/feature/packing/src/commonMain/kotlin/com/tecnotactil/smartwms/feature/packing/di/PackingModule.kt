package com.tecnotactil.smartwms.feature.packing.di

import com.tecnotactil.smartwms.feature.packing.data.datasource.remote.PackingRemoteDataSource
import com.tecnotactil.smartwms.feature.packing.data.repository.PackingRepositoryImpl
import com.tecnotactil.smartwms.feature.packing.domain.repository.PackingRepository
import com.tecnotactil.smartwms.feature.packing.domain.usecase.CompletePackingUseCase
import com.tecnotactil.smartwms.feature.packing.domain.usecase.LoadPackingOrderUseCase
import com.tecnotactil.smartwms.feature.packing.domain.usecase.VerifyPackItemUseCase
import org.koin.dsl.module

val packingModule = module {
    factory { PackingRemoteDataSource(api = get()) }
    factory<PackingRepository> { PackingRepositoryImpl(remote = get()) }
    factory { LoadPackingOrderUseCase(repository = get()) }
    factory { VerifyPackItemUseCase(repository = get()) }
    factory { CompletePackingUseCase(repository = get()) }
}
