package com.tecnotactil.smartwms.feature.inventory.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentType
import com.tecnotactil.smartwms.feature.inventory.ui.state.DirectAdjustmentState

@Composable
fun DirectAdjustmentScreen(
    stateHolder: DirectAdjustmentState,
    onBack: () -> Unit = {},
) {
    val ui by stateHolder.state.collectAsState()
    val busy = ui.lookingUp || ui.submitting

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(onClick = onBack) { Text("← Floor home") }
        Text("Ajuste de inventario", style = MaterialTheme.typography.titleLarge)
        Text(
            "Escanea item → elige bin → ADD/REMOVE",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = ui.scanInput,
            onValueChange = stateHolder::onScanInputChange,
            label = { Text("SKU / UPC") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
        Button(
            onClick = stateHolder::lookup,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Resolver item") }

        if (busy) {
            CircularProgressIndicator()
        }

        ui.lookup?.let { item ->
            Text(
                "${item.sku} · ${item.itemName} (id ${item.itemId})",
                style = MaterialTheme.typography.titleMedium,
            )
            if (item.locations.isEmpty()) {
                Text(
                    "Sin ubicaciones en almacén activo — introduce bin manualmente vía selección si aplica",
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text("Ubicaciones", style = MaterialTheme.typography.labelLarge)
                item.locations.forEach { loc ->
                    val selected = ui.selectedBinId == loc.binId
                    val label =
                        "${loc.binCode} · OH ${loc.quantityOnHand.toInt()} · " +
                            "avail ${loc.quantityAvailable.toInt()}" +
                            if (selected) " ✓" else ""
                    OutlinedButton(
                        onClick = { stateHolder.selectLocation(loc) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(label) }
                }
            }
            ui.selectedBinCode?.let { code ->
                Text("Bin seleccionado: $code", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val addSelected = ui.type == InventoryAdjustmentType.ADD
            val removeSelected = ui.type == InventoryAdjustmentType.REMOVE
            if (addSelected) {
                Button(
                    onClick = { stateHolder.setType(InventoryAdjustmentType.ADD) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) { Text("ADD") }
            } else {
                OutlinedButton(
                    onClick = { stateHolder.setType(InventoryAdjustmentType.ADD) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) { Text("ADD") }
            }
            if (removeSelected) {
                Button(
                    onClick = { stateHolder.setType(InventoryAdjustmentType.REMOVE) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) { Text("REMOVE") }
            } else {
                OutlinedButton(
                    onClick = { stateHolder.setType(InventoryAdjustmentType.REMOVE) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) { Text("REMOVE") }
            }
        }

        OutlinedTextField(
            value = ui.quantityInput,
            onValueChange = stateHolder::onQuantityChange,
            label = { Text("Cantidad") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
        OutlinedTextField(
            value = ui.reason,
            onValueChange = stateHolder::onReasonChange,
            label = { Text("Motivo") },
            singleLine = false,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )

        Button(
            onClick = stateHolder::submit,
            enabled = !busy && ui.lookup != null && ui.selectedBinId != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Aplicar ajuste") }

        OutlinedButton(
            onClick = stateHolder::clear,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Limpiar") }

        ui.message?.let {
            Text(
                it,
                color = if (ui.queuedOffline) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }
        ui.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        ui.lastResult?.let { r ->
            Text(
                "Último: #${r.adjustmentId} status=${r.status} Δ=${r.quantityChange}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
