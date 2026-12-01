package com.tecnotactil.smartwms

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.tecnotactil.smartwms.feature.receiving.di.receivingModule
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.di.infrastructureModule
import io.ktor.client.engine.cio.CIO
import org.koin.compose.KoinContext
import org.koin.core.context.startKoin

fun main() {
    startKoin {
        modules(
            infrastructureModule(
                engineFactory = CIO,
                apiConfig = ApiConfig(baseUrl = "http://127.0.0.1:5000"),
            ),
            receivingModule,
        )
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Smart WMS",
        ) {
            KoinContext {
                App()
            }
        }
    }
}
