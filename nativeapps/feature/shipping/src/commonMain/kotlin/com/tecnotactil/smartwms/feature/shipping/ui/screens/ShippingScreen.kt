package com.tecnotactil.smartwms.feature.shipping.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.feature.shipping.ui.state.ShippingState

@Composable
fun ShippingScreen(
    stateHolder: ShippingState,
    onBack: (() -> Unit)? = null,
) {
    val ui by stateHolder.state.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Shipping", style = MaterialTheme.typography.titleLarge)
        if (onBack != null) {
            Button(onClick = onBack, enabled = !ui.fulfilling) { Text("← Floor home") }
        }

        OutlinedTextField(
            value = ui.query,
            onValueChange = stateHolder::onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("SO barcode / number") },
            enabled = !ui.loading && !ui.fulfilling,
        )
        Button(
            onClick = stateHolder::load,
            enabled = !ui.loading && !ui.fulfilling,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (ui.loading) "Loading…" else "Load order")
        }

        if (ui.loading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        ui.successMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

        ui.detail?.let { detail ->
            val so = detail.salesOrder
            Text(
                "SO ${so.soNumber} · ${so.status}",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "Lines ${detail.totalLines} · items ${detail.totalItems}",
                style = MaterialTheme.typography.bodySmall,
            )

            OutlinedTextField(
                value = ui.carrier,
                onValueChange = stateHolder::onCarrierChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Carrier") },
                enabled = !ui.fulfilling,
            )
            OutlinedTextField(
                value = ui.tracking,
                onValueChange = stateHolder::onTrackingChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Tracking number") },
                enabled = !ui.fulfilling,
            )
            OutlinedTextField(
                value = ui.shipMethod,
                onValueChange = stateHolder::onShipMethodChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Ship method (optional)") },
                enabled = !ui.fulfilling,
            )
            Button(
                onClick = stateHolder::fulfill,
                enabled = !ui.fulfilling,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (ui.fulfilling) "Fulfilling…" else "Fulfill shipment")
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(detail.lines, key = { it.sku }) { line ->
                    Text(
                        "${line.sku}" +
                            (line.itemName?.let { " · $it" } ?: "") +
                            " · qty ${line.quantity}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
