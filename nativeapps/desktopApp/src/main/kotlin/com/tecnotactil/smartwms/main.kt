package com.tecnotactil.smartwms

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.tecnotactil.smartwms.feature.floorshell.di.floorShellFeatureModules
import com.tecnotactil.smartwms.feature.floorshell.ui.FloorShellApp
import com.tecnotactil.smartwms.infrastructure.api.ApiConfig
import com.tecnotactil.smartwms.infrastructure.cache.DataStorePreferencesStore
import com.tecnotactil.smartwms.infrastructure.db.SmartWmsDatabase
import com.tecnotactil.smartwms.infrastructure.di.infrastructureModule
import io.ktor.client.engine.cio.CIO
import org.koin.compose.KoinContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import java.io.File

private fun desktopDataDir(): File {
    val dir = File(System.getProperty("user.home"), ".smartwms")
    if (!dir.exists()) dir.mkdirs()
    return dir
}

private fun desktopPreferencesPath(): String =
    File(desktopDataDir(), DataStorePreferencesStore.DEFAULT_FILE_NAME).absolutePath

private fun desktopDatabasePath(): String =
    File(desktopDataDir(), SmartWmsDatabase.DEFAULT_FILE_NAME).absolutePath

fun main() {
    if (GlobalContext.getOrNull() == null) {
        startKoin {
            modules(
                listOf(
                    infrastructureModule(
                        engineFactory = CIO,
                        apiConfig = ApiConfig(baseUrl = "http://127.0.0.1:5000"),
                        preferencesDataStorePath = desktopPreferencesPath(),
                        databasePath = desktopDatabasePath(),
                    ),
                ) + floorShellFeatureModules,
            )
        }
    }
    application {
        Window(onCloseRequest = ::exitApplication, title = "Smart WMS") {
            KoinContext {
                App { FloorShellApp() }
            }
        }
    }
}
