package com.tecnotactil.smartwms.feature.warehouses.di

import com.tecnotactil.smartwms.feature.warehouses.data.datasource.remote.WarehouseRemoteDataSource
import com.tecnotactil.smartwms.feature.warehouses.data.repository.WarehouseRepositoryImpl
import com.tecnotactil.smartwms.feature.warehouses.domain.repository.WarehouseRepository
import com.tecnotactil.smartwms.feature.warehouses.domain.usecase.ListWarehousesUseCase
import org.koin.dsl.module

val warehousesModule = module {
    factory { WarehouseRemoteDataSource(api = get()) }
    factory<WarehouseRepository> { WarehouseRepositoryImpl(remote = get()) }
    factory { ListWarehousesUseCase(repository = get()) }
}
