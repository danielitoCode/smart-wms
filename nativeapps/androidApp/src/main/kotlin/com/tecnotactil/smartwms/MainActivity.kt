package com.tecnotactil.smartwms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.tecnotactil.smartwms.feature.auth.di.authModule
import com.tecnotactil.smartwms.feature.auth.domain.usecase.LoginUseCase
import com.tecnotactil.smartwms.feature.auth.ui.screens.LoginScreen
import com.tecnotactil.smartwms.feature.auth.ui.state.LoginState
import com.tecnotactil.smartwms.feature.receiving.di.receivingModule
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.LookupPurchaseOrderUseCase
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.ReceiveGoodsUseCase
import com.tecnotactil.smartwms.feature.receiving.ui.screens.ReceivingLookupScreen
import com.tecnotactil.smartwms.feature.receiving.ui.state.ReceivingLookupState
import com.tecnotactil.smartwms.feature.warehouses.di.warehousesModule
import com.tecnotactil.smartwms.feature.warehouses.domain.usecase.ListWarehousesUseCase
import com.tecnotactil.smartwms.feature.warehouses.ui.screens.WarehousePickerScreen
import com.tecnotactil.smartwms.feature.warehouses.ui.state.WarehousePickerState
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.auth.AuthSession
import com.tecnotactil.smartwms.infrastructure.di.infrastructureModule
import com.tecnotactil.smartwms.infrastructure.warehouse.WarehouseContext
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.compose.KoinContext
import org.koin.compose.koinInject
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidLogger()
                androidContext(applicationContext)
                modules(
                    infrastructureModule(
                        engineFactory = OkHttp,
                        apiConfig = ApiConfig(baseUrl = "http://10.0.2.2:5000"),
                    ),
                    authModule,
                    warehousesModule,
                    receivingModule,
                )
            }
        }

        setContent {
            KoinContext {
                App { AuthGate() }
            }
        }
    }
}

@Composable
private fun AuthGate() {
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
                )
            }
            val pickerUi by pickerState.state.collectAsState()
            LaunchedEffect(pickerUi.confirmed) {
                if (pickerUi.confirmed) warehouseReady = true
            }
            WarehousePickerScreen(stateHolder = pickerState)
        }
        else -> {
            val lookup: LookupPurchaseOrderUseCase = koinInject()
            val receive: ReceiveGoodsUseCase = koinInject()
            val receivingState = remember(lookup, receive) {
                ReceivingLookupState(
                    lookupPurchaseOrder = lookup,
                    receiveGoods = receive,
                )
            }
            ReceivingLookupScreen(stateHolder = receivingState)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
