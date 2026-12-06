package com.tecnotactil.smartwms.feature.inventory.ui.screens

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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.feature.inventory.ui.state.InventoryLookupState

@Composable
fun InventoryLookupScreen(
    stateHolder: InventoryLookupState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by stateHolder.state.collectAsState()

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(onClick = onBack) { Text("← Floor home") }
        Text("Inventory lookup", style = MaterialTheme.typography.titleLarge)
        Text(
            "Escanea o escribe barcode / SKU / UPC",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = ui.query,
            onValueChange = stateHolder::onQueryChange,
            label = { Text("Barcode / SKU") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            enabled = !ui.loading,
        )

        Button(
            onClick = { stateHolder.lookup() },
            enabled = !ui.loading && ui.query.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (ui.loading) "Buscando…" else "Buscar")
        }

        if (ui.loading) {
            CircularProgressIndicator(modifier = Modifier.padding(8.dp))
        }

        ui.error?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.error)
        }

        ui.result?.let { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.itemName, style = MaterialTheme.typography.titleMedium)
                    Text("SKU: ${item.sku}")
                    Text("Item ID: ${item.itemId}")
                    item.upc?.takeIf { it.isNotBlank() }?.let { Text("UPC: $it") }
                }
            }

            Text(
                "Ubicaciones (${item.locations.size})",
                style = MaterialTheme.typography.titleSmall,
            )

            if (item.locations.isEmpty()) {
                Text(
                    "Sin stock en ubicaciones visibles",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(item.locations, key = { "${it.binId}-${it.lotNumber}" }) { loc ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    loc.binCode,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                loc.zoneName?.let { Text("Zona: $it") }
                                Text(
                                    "OH ${loc.quantityOnHand} · Alloc ${loc.quantityAllocated} · Avail ${loc.quantityAvailable}",
                                )
                                loc.lotNumber?.takeIf { it.isNotBlank() }?.let {
                                    Text("Lot: $it")
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
