package com.tecnotactil.smartwms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.tecnotactil.smartwms.feature.receiving.di.receivingModule
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.LookupPurchaseOrderUseCase
import com.tecnotactil.smartwms.feature.receiving.ui.screens.ReceivingLookupScreen
import com.tecnotactil.smartwms.feature.receiving.ui.state.ReceivingLookupState
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.di.infrastructureModule
import io.ktor.client.engine.cio.CIO
import org.koin.compose.KoinContext
import org.koin.compose.koinInject
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

fun main() {
    if (GlobalContext.getOrNull() == null) {
        startKoin {
            modules(
                infrastructureModule(
                    engineFactory = CIO,
                    apiConfig = ApiConfig(baseUrl = "http://127.0.0.1:5000"),
                ),
                receivingModule,
            )
        }
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Smart WMS",
        ) {
            KoinContext {
                App {
                    ReceivingRoot()
                }
            }
        }
    }
}

@Composable
private fun ReceivingRoot() {
    val lookup: LookupPurchaseOrderUseCase = koinInject()
    val stateHolder = remember(lookup) { ReceivingLookupState(lookup) }
    ReceivingLookupScreen(stateHolder = stateHolder)
}
