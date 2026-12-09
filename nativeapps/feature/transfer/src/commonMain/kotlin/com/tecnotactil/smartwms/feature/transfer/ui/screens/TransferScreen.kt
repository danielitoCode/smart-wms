package com.tecnotactil.smartwms.feature.transfer.ui.screens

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
import com.tecnotactil.smartwms.feature.transfer.ui.state.TransferState

@Composable
fun TransferScreen(
    stateHolder: TransferState,
    onBack: () -> Unit = {},
) {
    val ui by stateHolder.state.collectAsState()
    val busy = ui.lookingUp || ui.lookingUpDest || ui.submitting

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(onClick = onBack) { Text("← Floor home") }
        Text("Movimiento entre bins", style = MaterialTheme.typography.titleLarge)
        Text(
            "Mismo almacén · origen → destino",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = ui.scanInput,
            onValueChange = stateHolder::onScanInputChange,
            label = { Text("SKU / UPC / barcode") },
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = stateHolder::lookup,
            enabled = !busy && ui.scanInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (ui.lookingUp) "Buscando…" else "Buscar item")
        }

        if (ui.lookingUp || ui.lookingUpDest) {
            CircularProgressIndicator()
        }

        ui.lookup?.let { item ->
            Text(item.itemName, style = MaterialTheme.typography.titleMedium)
            Text(
                "SKU: ${item.sku} · ID ${item.itemId}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("Bin origen", style = MaterialTheme.typography.titleSmall)
            if (item.locations.isEmpty()) {
                Text(
                    "Sin ubicaciones",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                item.locations.forEach { loc ->
                    val selected = ui.fromBinId == loc.binId
                    OutlinedButton(
                        onClick = { stateHolder.selectFromLocation(loc) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            buildString {
                                append(if (selected) "✓ " else "")
                                append(loc.binCode)
                                append(" · OH ${loc.quantityOnHand}")
                                loc.lotNumber?.takeIf { it.isNotBlank() }?.let { append(" · lot $it") }
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = ui.toBinScan,
                onValueChange = stateHolder::onToBinScanChange,
                label = { Text("Bin destino (código / barcode / id)") },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = stateHolder::lookupDestBin,
                enabled = !busy && ui.toBinScan.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (ui.lookingUpDest) "Resolviendo…" else "Resolver destino")
            }
            ui.toBinId?.let { id ->
                Text(
                    "Destino: ${ui.toBinCode ?: ""} · id $id",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            OutlinedTextField(
                value = ui.quantityInput,
                onValueChange = stateHolder::onQuantityChange,
                label = { Text("Cantidad") },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ui.lotNumber,
                onValueChange = stateHolder::onLotNumberChange,
                label = { Text("Lote (opcional)") },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ui.reason,
                onValueChange = stateHolder::onReasonChange,
                label = { Text("Motivo (opcional)") },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = stateHolder::submit,
                enabled = !busy && ui.toBinId != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (ui.submitting) "Moviendo…" else "Mover")
            }
        }

        ui.message?.let {
            Text(it, color = MaterialTheme.colorScheme.primary)
        }
        ui.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = stateHolder::clear, enabled = !busy) {
                Text("Limpiar")
            }
        }
    }
}
