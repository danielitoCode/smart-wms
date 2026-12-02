package com.tecnotactil.smartwms.feature.shipping.di

import com.tecnotactil.smartwms.feature.shipping.data.datasource.remote.ShippingRemoteDataSource
import com.tecnotactil.smartwms.feature.shipping.data.repository.ShippingRepositoryImpl
import com.tecnotactil.smartwms.feature.shipping.domain.repository.ShippingRepository
import com.tecnotactil.smartwms.feature.shipping.domain.usecase.FulfillShipmentUseCase
import com.tecnotactil.smartwms.feature.shipping.domain.usecase.LoadShippingOrderUseCase
import org.koin.dsl.module

val shippingModule = module {
    factory { ShippingRemoteDataSource(api = get()) }
    factory<ShippingRepository> { ShippingRepositoryImpl(remote = get()) }
    factory { LoadShippingOrderUseCase(repository = get()) }
    factory { FulfillShipmentUseCase(repository = get()) }
}
