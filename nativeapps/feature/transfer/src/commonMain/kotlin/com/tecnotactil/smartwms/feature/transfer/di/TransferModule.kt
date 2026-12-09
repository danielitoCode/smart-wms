package com.tecnotactil.smartwms.feature.transfer.di

import com.tecnotactil.smartwms.feature.transfer.data.datasource.remote.TransferRemoteDataSource
import com.tecnotactil.smartwms.feature.transfer.data.repository.TransferRepositoryImpl
import com.tecnotactil.smartwms.feature.transfer.domain.repository.TransferRepository
import com.tecnotactil.smartwms.feature.transfer.domain.usecase.MoveInventoryUseCase
import org.koin.dsl.module

val transferModule = module {
    factory { TransferRemoteDataSource(api = get()) }
    factory<TransferRepository> { TransferRepositoryImpl(remote = get()) }
    factory { MoveInventoryUseCase(repository = get()) }
}
