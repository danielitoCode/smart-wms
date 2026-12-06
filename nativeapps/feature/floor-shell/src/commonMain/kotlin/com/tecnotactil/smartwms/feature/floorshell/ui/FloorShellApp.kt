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
import com.tecnotactil.smartwms.feature.packing.domain.usecase.CompletePackUseCase
import com.tecnotactil.smartwms.feature.packing.domain.usecase.LoadPackOrderUseCase
import com.tecnotactil.smartwms.feature.packing.domain.usecase.VerifyPackUseCase
import com.tecnotactil.smartwms.feature.packing.ui.screens.PackingScreen
import com.tecnotactil.smartwms.feature.packing.ui.state.PackingState
import com.tecnotactil.smartwms.feature.picking.domain.usecase.CompleteBatchUseCase
import com.tecnotactil.smartwms.feature.picking.domain.usecase.ConfirmPickUseCase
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

/**
 * Floor-ops composition root: login → warehouse picker → Nav3 floor graph.
 * Platform apps only bootstrap Koin + call this under theme ([App]).
 */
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
                WarehousePickerState(
                    listWarehouses = listWh,
                    warehouseContext = warehouseContext,
                    onSelected = { warehouseReady = true },
                )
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

@Composable
private fun FloorNavHost(
    warehouseId: Int?,
    userName: String?,
    onLogout: () -> Unit,
) {
    val backStack = rememberFloorNavBackStack()
    val warehouseContext: WarehouseContext = koinInject()
    val outbox: OutboxRepository = koinInject()
    val syncScheduler: OutboxSyncScheduler = koinInject()
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        syncScheduler.start(scope)
        onDispose { syncScheduler.stop() }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<FloorHome> {
                FloorHomeScreen(
                    warehouseId = warehouseId,
                    userName = userName,
                    onReceiving = { backStack.add(FloorReceiving) },
                    onPutaway = { backStack.add(FloorPutaway) },
                    onPicking = { backStack.add(FloorPicking) },
                    onPacking = { backStack.add(FloorPacking) },
                    onShipping = { backStack.add(FloorShipping) },
                    onInventory = { backStack.add(FloorInventory) },
                    onCycleCount = { backStack.add(FloorCycleCount) },
                    onDirectAdjustment = { backStack.add(FloorDirectAdjustment) },
                    onLogout = onLogout,
                )
            }
            entry<FloorReceiving> {
                val lookup: LookupPurchaseOrderUseCase = koinInject()
                val receive: ReceiveGoodsUseCase = koinInject()
                val st = remember(lookup, receive, outbox) {
                    ReceivingLookupState(
                        lookupPurchaseOrder = lookup,
                        receiveGoods = receive,
                        outbox = outbox,
                    )
                }
                Column {
                    ReceivingLookupScreen(
                        stateHolder = st,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
            }
            entry<FloorPutaway> {
                val listPending: ListPendingPutawayUseCase = koinInject()
                val suggest: SuggestPutawayUseCase = koinInject()
                val confirm: ConfirmPutawayUseCase = koinInject()
                val updatePreferred: UpdatePreferredBinUseCase = koinInject()
                val st = remember(listPending, suggest, confirm, updatePreferred, outbox, warehouseContext) {
                    PutawayState(
                        listPending = listPending,
                        suggestBin = suggest,
                        confirmPutaway = confirm,
                        updatePreferredBin = updatePreferred,
                        warehouseContext = warehouseContext,
                        outbox = outbox,
                    )
                }
                PutawayScreen(
                    stateHolder = st,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<FloorPicking> {
                val waveValidate: WaveValidateUseCase = koinInject()
                val waveCreate: WaveCreateUseCase = koinInject()
                val getActive: GetActiveBatchUseCase = koinInject()
                val getNext: GetNextPickTaskUseCase = koinInject()
                val confirmPick: ConfirmPickUseCase = koinInject()
                val shortPick: ShortPickUseCase = koinInject()
                val completeBatch: CompleteBatchUseCase = koinInject()
                val st = remember(
                    waveValidate, waveCreate, getActive, getNext,
                    confirmPick, shortPick, completeBatch, outbox, warehouseContext,
                ) {
                    PickingState(
                        waveValidate = waveValidate,
                        waveCreate = waveCreate,
                        getActiveBatch = getActive,
                        getNextPickTask = getNext,
                        confirmPick = confirmPick,
                        shortPick = shortPick,
                        completeBatch = completeBatch,
                        warehouseContext = warehouseContext,
                        outbox = outbox,
                    )
                }
                PickingScreen(
                    stateHolder = st,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<FloorPacking> {
                val load: LoadPackOrderUseCase = koinInject()
                val verify: VerifyPackUseCase = koinInject()
                val complete: CompletePackUseCase = koinInject()
                val st = remember(load, verify, complete, outbox) {
                    PackingState(
                        loadPackOrder = load,
                        verifyPack = verify,
                        completePack = complete,
                        outbox = outbox,
                    )
                }
                PackingScreen(
                    stateHolder = st,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<FloorShipping> {
                val load: LoadShippingOrderUseCase = koinInject()
                val fulfill: FulfillShipmentUseCase = koinInject()
                val st = remember(load, fulfill, outbox) {
                    ShippingState(
                        loadShippingOrder = load,
                        fulfillShipment = fulfill,
                        outbox = outbox,
                    )
                }
                ShippingScreen(
                    stateHolder = st,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<FloorInventory> {
                val lookup: LookupBarcodeUseCase = koinInject()
                val st = remember(lookup, warehouseContext) {
                    InventoryLookupState(
                        lookupBarcode = lookup,
                        warehouseContext = warehouseContext,
                    )
                }
                InventoryLookupScreen(
                    stateHolder = st,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<FloorCycleCount> {
                val createUc: CreateCycleCountUseCase = koinInject()
                val getUc: GetCycleCountUseCase = koinInject()
                val submitUc: SubmitCycleCountUseCase = koinInject()
                val lookupUc: LookupBarcodeUseCase = koinInject()
                val st = remember(createUc, getUc, submitUc, lookupUc, warehouseContext, outbox) {
                    CycleCountState(
                        createCycleCount = createUc,
                        getCycleCount = getUc,
                        submitCycleCount = submitUc,
                        lookupBarcode = lookupUc,
                        warehouseContext = warehouseContext,
                        outbox = outbox,
                    )
                }
                CycleCountScreen(
                    stateHolder = st,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<FloorDirectAdjustment> {
                val lookupUc: LookupBarcodeUseCase = koinInject()
                val createUc: CreateDirectAdjustmentUseCase = koinInject()
                val st = remember(lookupUc, createUc, outbox, warehouseContext) {
                    DirectAdjustmentState(
                        lookupBarcode = lookupUc,
                        createDirectAdjustment = createUc,
                        warehouseContext = warehouseContext,
                        outbox = outbox,
                    )
                }
                DirectAdjustmentScreen(
                    stateHolder = st,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}

@Composable
private fun FloorHomeScreen(
    warehouseId: Int?,
    userName: String?,
    onReceiving: () -> Unit,
    onPutaway: () -> Unit,
    onPicking: () -> Unit,
    onPacking: () -> Unit,
    onShipping: () -> Unit,
    onInventory: () -> Unit,
    onCycleCount: () -> Unit,
    onDirectAdjustment: () -> Unit,
    onLogout: () -> Unit,
) {
    val outbox: OutboxRepository = koinInject()
    val syncWorker: OutboxSyncWorker = koinInject()
    val logout: LogoutUseCase = koinInject()
    val scope = rememberCoroutineScope()
    var pendingCount by remember { mutableStateOf(0) }
    var syncing by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        pendingCount = outbox.countPending()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Floor operations", style = MaterialTheme.typography.titleLarge)
        Text(
            "User: ${userName ?: "—"} · WH: ${warehouseId ?: "—"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (pendingCount > 0) {
            Text(
                "Pendientes de sync: $pendingCount",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
            OutlinedButton(
                onClick = {
                    if (syncing) return@OutlinedButton
                    scope.launch {
                        syncing = true
                        syncMessage = null
                        val result = syncWorker.syncOnce()
                        syncMessage =
                            "Sync: ${result.succeeded} ok · ${result.failed} fail · " +
                                "${result.skipped} skip"
                        pendingCount = outbox.countPending()
                        syncing = false
                    }
                },
                enabled = !syncing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (syncing) "Sincronizando…" else "Sync outbox")
            }
        }
        syncMessage?.let { msg ->
            Text(msg, style = MaterialTheme.typography.bodySmall)
        }
        Button(onClick = onInventory, modifier = Modifier.fillMaxWidth()) { Text("Inventory lookup") }
        Button(onClick = onCycleCount, modifier = Modifier.fillMaxWidth()) { Text("Cycle count") }
        Button(onClick = onDirectAdjustment, modifier = Modifier.fillMaxWidth()) { Text("Ajuste inventario") }
        Button(onClick = onReceiving, modifier = Modifier.fillMaxWidth()) { Text("Receiving") }
        Button(onClick = onPutaway, modifier = Modifier.fillMaxWidth()) { Text("Putaway") }
        Button(onClick = onPicking, modifier = Modifier.fillMaxWidth()) { Text("Picking") }
        Button(onClick = onPacking, modifier = Modifier.fillMaxWidth()) { Text("Packing") }
        Button(onClick = onShipping, modifier = Modifier.fillMaxWidth()) { Text("Shipping") }
        Button(
            onClick = {
                scope.launch {
                    logout.execute()
                    onLogout()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Logout") }
    }
}
