package com.tecnotactil.smartwms.feature.floorshell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.tecnotactil.smartwms.feature.auth.domain.usecase.LoginUseCase
import com.tecnotactil.smartwms.feature.auth.domain.usecase.LogoutUseCase
import com.tecnotactil.smartwms.feature.auth.ui.screens.LoginScreen
import com.tecnotactil.smartwms.feature.auth.ui.state.LoginState
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.CreateDirectAdjustmentUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.GetCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.LookupBarcodeUseCase
import com.tecnotactil.smartwms.feature.inventory.domain.usecase.SubmitCycleCountUseCase
import com.tecnotactil.smartwms.feature.inventory.ui.screens.CycleCountScreen
import com.tecnotactil.smartwms.feature.inventory.ui.screens.DirectAdjustmentScreen
import com.tecnotactil.smartwms.feature.inventory.ui.screens.InventoryLookupScreen
import com.tecnotactil.smartwms.feature.inventory.ui.state.CycleCountState
import com.tecnotactil.smartwms.feature.inventory.ui.state.DirectAdjustmentState
import com.tecnotactil.smartwms.feature.inventory.ui.state.InventoryLookupState
import com.tecnotactil.smartwms.feature.packing.domain.usecase.CompletePackingUseCase
import com.tecnotactil.smartwms.feature.packing.domain.usecase.LoadPackingOrderUseCase
import com.tecnotactil.smartwms.feature.packing.domain.usecase.VerifyPackItemUseCase
import com.tecnotactil.smartwms.feature.packing.ui.screens.PackingScreen
import com.tecnotactil.smartwms.feature.packing.ui.state.PackingState
import com.tecnotactil.smartwms.feature.picking.domain.usecase.CompleteBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.ConfirmPickUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.CreateBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.GetActiveBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.GetNextPickTaskUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.ShortPickUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.WaveCreateUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.WaveValidateUseCase
import com.tecnotactil.smartwms.feature.picking.ui.screens.PickingScreen
import com.tecnotactil.smartwms.feature.picking.ui.state.PickingState
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ConfirmPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.ListPendingPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.SuggestPutawayUseCase
import com.tecnotactil.smartwms.feature.putaway.domain.usecase.UpdatePreferredBinUseCase
import com.tecnotactil.smartwms.feature.putaway.ui.screens.PutawayScreen
import com.tecnotactil.smartwms.feature.putaway.ui.state.PutawayState
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.LookupPurchaseOrderUseCase
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.ReceiveGoodsUseCase
import com.tecnotactil.smartwms.feature.receiving.ui.screens.ReceivingLookupScreen
import com.tecnotactil.smartwms.feature.receiving.ui.state.ReceivingLookupState
import com.tecnotactil.smartwms.feature.shipping.domain.usecase.FulfillShipmentUseCase
import com.tecnotactil.smartwms.feature.shipping.domain.usecase.LoadShippingOrderUseCase
import com.tecnotactil.smartwms.feature.shipping.ui.screens.ShippingScreen
import com.tecnotactil.smartwms.feature.shipping.ui.state.ShippingState
import com.tecnotactil.smartwms.feature.warehouses.domain.usecase.ListWarehousesUseCase
import com.tecnotactil.smartwms.feature.warehouses.ui.screens.WarehousePickerScreen
import com.tecnotactil.smartwms.feature.warehouses.ui.state.WarehousePickerState
import com.tecnotactil.smartwms.infrastructure.auth.AuthSession
import com.tecnotactil.smartwms.infrastructure.db.OutboxRepository
import com.tecnotactil.smartwms.infrastructure.db.OutboxSyncScheduler
import com.tecnotactil.smartwms.infrastructure.db.OutboxSyncWorker
import com.tecnotactil.smartwms.infrastructure.navigation.FloorCycleCount
import com.tecnotactil.smartwms.infrastructure.navigation.FloorDirectAdjustment
import com.tecnotactil.smartwms.infrastructure.navigation.FloorHome
import com.tecnotactil.smartwms.infrastructure.navigation.FloorInventory
import com.tecnotactil.smartwms.infrastructure.navigation.FloorPacking
import com.tecnotactil.smartwms.infrastructure.navigation.FloorPicking
import com.tecnotactil.smartwms.infrastructure.navigation.FloorPutaway
import com.tecnotactil.smartwms.infrastructure.navigation.FloorReceiving
import com.tecnotactil.smartwms.infrastructure.navigation.FloorShipping
import com.tecnotactil.smartwms.infrastructure.navigation.rememberFloorNavBackStack
import com.tecnotactil.smartwms.infrastructure.warehouse.WarehouseContext
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun FloorShellApp() {
    FloorAuthGate()
}

@Composable
private fun FloorAuthGate() {
    val session: AuthSession = koinInject()
    val warehouseContext: WarehouseContext = koinInject()
    var ready by remember { mutableStateOf(false) }
    var authenticated by remember { mutableStateOf(false) }
    var warehouseReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        session.restore()
        warehouseContext.restore()
        authenticated = session.isAuthenticated()
        if (authenticated) {
            session.getUser()?.warehouseIds?.let { warehouseContext.syncFromUser(it) }
            warehouseReady = warehouseContext.activeWarehouseId != null
        }
        ready = true
    }
    if (!ready) return

    when {
        !authenticated -> {
            val login: LoginUseCase = koinInject()
            val loginState = remember(login) { LoginState(login) }
            val loginUi by loginState.state.collectAsState()
            LaunchedEffect(loginUi.loggedInUser) {
                if (loginUi.loggedInUser != null) {
                    session.getUser()?.warehouseIds?.let { warehouseContext.syncFromUser(it) }
                    authenticated = true
                    warehouseReady = warehouseContext.activeWarehouseId != null
                }
            }
            LoginScreen(stateHolder = loginState)
        }
        !warehouseReady -> {
            val listWh: ListWarehousesUseCase = koinInject()
            val pickerState = remember(listWh, warehouseContext) {
                WarehousePickerState(listWarehouses = listWh, warehouseContext = warehouseContext)
            }
            val pickerUi by pickerState.state.collectAsState()
            LaunchedEffect(pickerUi.confirmed) {
                if (pickerUi.confirmed) warehouseReady = true
            }
            WarehousePickerScreen(stateHolder = pickerState)
        }
        else -> FloorNavHost(
            warehouseId = warehouseContext.activeWarehouseId,
            userName = session.getUser()?.username,
            onLogout = {
                authenticated = false
                warehouseReady = false
            },
        )
    }
}
