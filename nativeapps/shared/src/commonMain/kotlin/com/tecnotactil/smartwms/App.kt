package com.tecnotactil.smartwms

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.tecnotactil.smartwms.feature.receiving.domain.usecase.LookupPurchaseOrderUseCase
import com.tecnotactil.smartwms.feature.receiving.ui.screens.ReceivingLookupScreen
import com.tecnotactil.smartwms.feature.receiving.ui.state.ReceivingLookupState
import org.koin.compose.koinInject

@Composable
@Preview
fun App() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            val lookup: LookupPurchaseOrderUseCase = koinInject()
            val stateHolder = remember(lookup) { ReceivingLookupState(lookup) }
            ReceivingLookupScreen(stateHolder = stateHolder)
        }
    }
}
