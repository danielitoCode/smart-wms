package com.tecnotactil.smartwms.feature.putaway.di

import com.tecnotactil.smartwms.feature.putaway.data.datasource.remote.PutawayRemoteDataSource
import com.tecnotactil.smartwms.feature.putaway.data.repository.PutawayRepositoryImpl
import com.tecnotactil.smartwms.feature.putaway.domain.repository.PutawayRepository
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ConfirmPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ListPendingPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.SuggestPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.UpdatePreferredBinUseCase
import org.koin.dsl.module

val putawayModule = module {
    factory { PutawayRemoteDataSource(api = get()) }
    factory<PutawayRepository> { PutawayRepositoryImpl(remote = get()) }
    factory { ListPendingPutawayUseCase(repository = get()) }
    factory { SuggestPutawayUseCase(repository = get()) }
    factory { ConfirmPutawayUseCase(repository = get()) }
    factory { UpdatePreferredBinUseCase(repository = get()) }
}
