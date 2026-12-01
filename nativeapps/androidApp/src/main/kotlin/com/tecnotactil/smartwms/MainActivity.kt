package com.tecnotactil.smartwms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.tecnotactil.smartwms.feature.receiving.di.receivingModule
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.di.infrastructureModule
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.compose.KoinContext
import org.koin.core.context.startKoin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        startKoin {
            androidLogger()
            androidContext(applicationContext)
            modules(
                infrastructureModule(
                    engineFactory = OkHttp,
                    apiConfig = ApiConfig(
                        // Point to your Flask API host (device/emulator).
                        // Emulator → host machine: http://10.0.2.2:5000
                        baseUrl = "http://10.0.2.2:5000",
                    ),
                ),
                receivingModule,
            )
        }

        setContent {
            KoinContext {
                App()
            }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
