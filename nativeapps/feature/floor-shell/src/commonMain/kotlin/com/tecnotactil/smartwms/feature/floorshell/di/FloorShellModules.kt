package com.tecnotactil.smartwms.feature.floorshell.di

import com.tecnotactil.smartwms.feature.auth.di.authModule
import com.tecnotactil.smartwms.feature.inventory.di.inventoryModule
import com.tecnotactil.smartwms.feature.packing.di.packingModule
import com.tecnotactil.smartwms.feature.picking.di.pickingModule
import com.tecnotactil.smartwms.feature.putaway.di.putawayModule
import com.tecnotactil.smartwms.feature.receiving.di.receivingModule
import com.tecnotactil.smartwms.feature.shipping.di.shippingModule
import com.tecnotactil.smartwms.feature.transfer.di.transferModule
import com.tecnotactil.smartwms.feature.warehouses.di.warehousesModule
import org.koin.core.module.Module

/**
 * Feature modules composed by the floor shell.
 * Apps pass [floorShellFeatureModules] together with infrastructureModule(...).
 */
val floorShellFeatureModules: List<Module> = listOf(
    authModule,
    warehousesModule,
    receivingModule,
    putawayModule,
    pickingModule,
    packingModule,
    shippingModule,
    inventoryModule,
    transferModule,
)
