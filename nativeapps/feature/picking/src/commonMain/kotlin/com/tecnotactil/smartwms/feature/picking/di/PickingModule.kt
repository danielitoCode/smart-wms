package com.tecnotactil.smartwms.feature.picking.di

import com.tecnotactil.smartwms.feature.picking.data.datasource.remote.PickingRemoteDataSource
import com.tecnotactil.smartwms.feature.picking.data.repository.PickingRepositoryImpl
import com.tecnotactil.smartwms.feature.picking.domain.repository.PickingRepository
import com.tecnotactil.smartwms.feature.picking.domain.usecase.CompleteBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.ConfirmPickUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.CreateBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.GetActiveBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.GetNextPickTaskUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.ShortPickUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.WaveCreateUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.WaveValidateUseCase
import org.koin.dsl.module

val pickingModule = module {
    factory { PickingRemoteDataSource(api = get()) }
    factory<PickingRepository> { PickingRepositoryImpl(remote = get()) }
    factory { GetActiveBatchUseCase(repository = get()) }
    factory { GetNextPickTaskUseCase(repository = get()) }
    factory { ConfirmPickUseCase(repository = get()) }
    factory { ShortPickUseCase(repository = get()) }
    factory { CompleteBatchUseCase(repository = get()) }
    factory { WaveValidateUseCase(repository = get()) }
    factory { WaveCreateUseCase(repository = get()) }
    factory { CreateBatchUseCase(repository = get()) }
}
