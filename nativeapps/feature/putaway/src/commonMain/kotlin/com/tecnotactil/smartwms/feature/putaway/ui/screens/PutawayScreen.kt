package com.tecnotactil.smartwms.feature.putaway.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.feature.putaway.ui.state.PutawayState

@Composable
fun PutawayScreen(
    stateHolder: PutawayState,
    onBack: (() -> Unit)? = null,
) {
    val ui by stateHolder.state.collectAsState()
    val busy = ui.loading || ui.confirming || ui.updatingPreferred

    LaunchedEffect(Unit) {
        stateHolder.load()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Putaway", style = MaterialTheme.typography.titleLarge)
        if (onBack != null) {
            Button(onClick = onBack, enabled = !busy) { Text("← Floor home") }
        }

        Button(
            onClick = stateHolder::load,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (ui.loading) "Loading…" else "Refresh pending")
        }

        if (busy) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        ui.successMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

        ui.selected?.let { sel ->
            Text(
                "Selected: ${sel.sku} · from ${sel.binCode}",
                style = MaterialTheme.typography.titleMedium,
            )
            ui.suggestion?.let { s ->
                val pref = s.preferredBin ?: s.suggestedBin
                if (pref != null) {
                    Text(
                        "Suggest: ${pref.binCode} (id ${pref.binId})" +
                            (pref.zoneName?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            OutlinedTextField(
                value = ui.toBinIdText,
                onValueChange = stateHolder::onToBinChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("To bin ID") },
                enabled = !busy,
            )
            OutlinedTextField(
                value = ui.qtyText,
                onValueChange = stateHolder::onQtyChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Quantity") },
                enabled = !busy,
            )
            OutlinedButton(
                onClick = stateHolder::setPreferredFromDestination,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (ui.updatingPreferred) {
                        "Updating preferred…"
                    } else {
                        "Set preferred bin (to-bin)"
                    },
                )
            }
            Button(
                onClick = stateHolder::confirmSelected,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (ui.confirming) "Confirming…" else "Confirm putaway")
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ui.items, key = { it.inventoryId }) { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !busy) { stateHolder.select(item) }
                        .padding(vertical = 6.dp),
                ) {
                    Text("${item.sku} · ${item.itemName}")
                    Text(
                        "qty ${item.quantity} · from ${item.binCode} (bin ${item.binId})" +
                            (item.lotNumber?.let { " · lot $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
