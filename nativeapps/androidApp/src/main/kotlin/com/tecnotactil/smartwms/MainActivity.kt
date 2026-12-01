package com.tecnotactil.smartwms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.tecnotactil.smartwms.feature.receiving.di.receivingModule
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.LookupPurchaseOrderUseCase
import com.tecnotactil.smartwms.feature.receiving.ui.screens.ReceivingLookupScreen
import com.tecnotactil.smartwms.feature.receiving.ui.state.ReceivingLookupState
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.di.infrastructureModule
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
                        apiConfig = ApiConfig(
                            // Emulator → host machine Flask API
                            baseUrl = "http://10.0.2.2:5000",
                        ),
                    ),
                    receivingModule,
                )
            }
        }

        setContent {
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

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
