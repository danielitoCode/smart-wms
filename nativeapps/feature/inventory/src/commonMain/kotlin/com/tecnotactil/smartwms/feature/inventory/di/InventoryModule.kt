package com.tecnotactil.smartwms.feature.inventory.di

import com.tecnotactil.smartwms.feature.inventory.data.datasource.remote.InventoryRemoteDataSource
import com.tecnotactil.smartwms.feature.inventory.data.repository.InventoryRepositoryImpl
import com.tecnotactil.smartwms.feature.inventory.domain.repository.InventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateDirectAdjustmentUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.GetCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.GetItemInventoryUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.ListPendingAdjustmentsUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBinUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.ReviewAdjustmentsUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.SubmitCycleCountUseCase
import org.koin.dsl.module

val inventoryModule = module {
    factory { InventoryRemoteDataSource(api = get()) }
    factory<InventoryRepository> { InventoryRepositoryImpl(remote = get()) }
    factory { LookupBarcodeUseCase(repository = get()) }
    factory { LookupBinUseCase(repository = get()) }
    factory { GetItemInventoryUseCase(repository = get()) }
    factory { CreateCycleCountUseCase(repository = get()) }
    factory { GetCycleCountUseCase(repository = get()) }
    factory { SubmitCycleCountUseCase(repository = get()) }
    factory { CreateDirectAdjustmentUseCase(repository = get()) }
    factory { ListPendingAdjustmentsUseCase(repository = get()) }
    factory { ReviewAdjustmentsUseCase(repository = get()) }
}
