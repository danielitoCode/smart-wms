package com.tecnotactil.smartwms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.tecnotactil.smartwms.feature.floorshell.di.floorShellFeatureModules
import com.tecnotactil.smartwms.feature.floorshell.ui.FloorShellApp
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.cache.DataStorePreferencesStore
import com.tecnotactil.smartwms.infrastructure.db.SmartWmsDatabase
import com.tecnotactil.smartwms.infrastructure.di.infrastructureModule
import com.tecnotactil.smartwms.outbox.OutboxNetworkMonitor
import com.tecnotactil.smartwms.outbox.OutboxWorkScheduler
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.compose.KoinContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class MainActivity : ComponentActivity() {

    private var networkMonitor: OutboxNetworkMonitor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (GlobalContext.getOrNull() == null) {
            val prefsPath =
                filesDir.resolve(DataStorePreferencesStore.DEFAULT_FILE_NAME).absolutePath
            val dbPath =
                filesDir.resolve(SmartWmsDatabase.DEFAULT_FILE_NAME).absolutePath
            startKoin {
                androidLogger()
                androidContext(applicationContext)
                modules(
                    listOf(
                        infrastructureModule(
                            engineFactory = OkHttp,
                            apiConfig = ApiConfig(baseUrl = "http://10.0.2.2:5000"),
                            preferencesDataStorePath = prefsPath,
                            databasePath = dbPath,
                        ),
                    ) + floorShellFeatureModules,
                )
            }
        }
        // Background outbox drain (15 min, network required) — complements in-process scheduler.
        OutboxWorkScheduler.ensurePeriodic(applicationContext)
        // Immediate one-shot when connectivity returns after offline.
        networkMonitor = OutboxNetworkMonitor(applicationContext).also { it.start() }

        setContent {
            KoinContext {
                App { FloorShellApp() }
            }
        }
    }

    override fun onDestroy() {
        networkMonitor?.stop()
        networkMonitor = null
        super.onDestroy()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
