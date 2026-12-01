package com.tecnotactil.smartwms.feature.receiving.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
        Text("Receiving · PO lookup", style = MaterialTheme.typography.titleLarge)
        Text(
            "GET /api/receiving/po/{barcode}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = ui.query,
            onValueChange = stateHolder::onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Barcode / PO number") },
            enabled = !ui.loading,
        )

        Button(
            onClick = stateHolder::lookup,
            enabled = !ui.loading,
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

        ui.detail?.let { detail ->
            val po = detail.purchaseOrder
            Text("PO ${po.poNumber}", style = MaterialTheme.typography.titleMedium)
            Text("Vendor: ${po.vendorName}")
            Text("Status: ${po.status} · WH ${po.warehouseId}")
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(detail.lines, key = { it.poLineId }) { line ->
                    Text(
                        "${line.sku} · ${line.itemName}\n" +
                            "ordered ${line.quantityOrdered} · recv ${line.quantityReceived} · " +
                            "left ${line.quantityRemaining} · ${line.status}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
