package com.tecnotactil.smartwms.feature.picking.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.feature.picking.ui.state.PickingState

@Composable
fun PickingScreen(
    stateHolder: PickingState,
    onBack: (() -> Unit)? = null,
) {
    val ui by stateHolder.state.collectAsState()

    LaunchedEffect(Unit) {
        stateHolder.load()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Picking", style = MaterialTheme.typography.titleLarge)
        if (onBack != null) {
            Button(onClick = onBack, enabled = !ui.acting) { Text("← Floor home") }
        }

        Button(
            onClick = stateHolder::load,
            enabled = !ui.loading && !ui.acting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (ui.loading) "Loading…" else "Refresh active batch")
        }

        if (ui.loading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        ui.successMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

        ui.batch?.let { batch ->
            Text(
                "Batch ${batch.batchId ?: "—"} · " +
                    "${batch.completedPicks}/${batch.totalPicks} picks · " +
                    "${batch.totalOrders} orders",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        ui.task?.let { task ->
            Text("${task.sku} · ${task.itemName}", style = MaterialTheme.typography.titleMedium)
            Text(
                "Bin ${task.binCode ?: "—"} · qty ${task.quantityToPick} · ${task.status}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = ui.barcode,
                onValueChange = stateHolder::onBarcodeChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Scanned barcode") },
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = stateHolder::confirm,
                    enabled = !ui.acting,
                    modifier = Modifier.weight(1f),
                ) { Text("Confirm") }
                Button(
                    onClick = stateHolder::short,
                    enabled = !ui.acting,
                    modifier = Modifier.weight(1f),
                ) { Text("Short") }
            }
        }

        if (ui.done || (ui.batch?.active == true && ui.task == null && !ui.loading)) {
            Button(
                onClick = stateHolder::complete,
                enabled = !ui.acting && ui.batch?.batchId != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Complete batch")
            }
        }
    }
}
