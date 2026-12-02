package com.tecnotactil.smartwms.feature.packing.ui.screens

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
import com.tecnotactil.smartwms.feature.packing.ui.state.PackingState

@Composable
fun PackingScreen(
    stateHolder: PackingState,
    onBack: (() -> Unit)? = null,
) {
    val ui by stateHolder.state.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Packing", style = MaterialTheme.typography.titleLarge)
        if (onBack != null) {
            Button(onClick = onBack, enabled = !ui.acting) { Text("← Floor home") }
        }

        OutlinedTextField(
            value = ui.query,
            onValueChange = stateHolder::onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("SO barcode / number") },
            enabled = !ui.loading && !ui.acting,
        )
        Button(
            onClick = stateHolder::load,
            enabled = !ui.loading && !ui.acting,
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
                "Verified ${detail.itemsVerified}/${detail.totalItems} · weight ${detail.calculatedWeightLbs} lb",
                style = MaterialTheme.typography.bodySmall,
            )

            OutlinedTextField(
                value = ui.scanBarcode,
                onValueChange = stateHolder::onScanChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Scan item barcode") },
                enabled = !ui.acting,
            )
            OutlinedTextField(
                value = ui.qtyText,
                onValueChange = stateHolder::onQtyChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Quantity") },
                enabled = !ui.acting,
            )
            Button(
                onClick = stateHolder::verify,
                enabled = !ui.acting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (ui.acting) "Working…" else "Verify item")
            }
            Button(
                onClick = stateHolder::complete,
                enabled = !ui.acting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Complete packing")
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(detail.lines, key = { it.sku }) { line ->
                    Text(
                        "${line.sku} · picked ${line.quantityPicked} · packed ${line.quantityPacked}" +
                            if (line.packVerified) " · ✓" else "",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
