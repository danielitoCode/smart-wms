package com.tecnotactil.smartwms.feature.receiving.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.tecnotactil.smartwms.feature.receiving.ui.state.ReceivingLookupState

@Composable
fun ReceivingLookupScreen(
    stateHolder: ReceivingLookupState,
) {
    val ui by stateHolder.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Receiving", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = ui.query,
            onValueChange = stateHolder::onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Barcode / PO number") },
            enabled = !ui.loading && !ui.receiving,
        )

        Button(
            onClick = stateHolder::lookup,
            enabled = !ui.loading && !ui.receiving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (ui.loading) "Looking up…" else "Lookup")
        }

        if (ui.loading) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
            }
        }

        ui.error?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.error)
        }

        ui.successMessage?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.primary)
        }

        ui.detail?.let { detail ->
            val po = detail.purchaseOrder
            Text("PO ${po.poNumber}", style = MaterialTheme.typography.titleMedium)
            Text("Vendor: ${po.vendorName}")
            Text("Status: ${po.status} · WH ${po.warehouseId}")

            OutlinedTextField(
                value = ui.binIdText,
                onValueChange = stateHolder::onBinIdChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Bin ID (destino)") },
                enabled = !ui.receiving,
            )

            Button(
                onClick = stateHolder::receiveAllRemaining,
                enabled = !ui.loading && !ui.receiving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (ui.receiving) "Receiving…" else "Receive lines")
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(detail.lines, key = { it.poLineId }) { line ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${line.sku} · ${line.itemName}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "ordered ${line.quantityOrdered} · recv ${line.quantityReceived} · " +
                                "left ${line.quantityRemaining} · ${line.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = ui.lineQtyTexts[line.itemId] ?: "",
                                onValueChange = { stateHolder.onLineQtyChange(line.itemId, it) },
                                modifier = Modifier.width(120.dp),
                                singleLine = true,
                                label = { Text("Qty") },
                                enabled = !ui.receiving && line.quantityRemaining > 0,
                            )
                        }
                    }
                }
            }
        }
    }
}
