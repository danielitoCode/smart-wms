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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.feature.inventory.ui.state.CountApprovalsState

@Composable
fun CountApprovalsScreen(
    stateHolder: CountApprovalsState,
    onBack: () -> Unit = {},
) {
    val ui by stateHolder.state.collectAsState()
    val busy = ui.loading || ui.reviewing

    LaunchedEffect(Unit) {
        stateHolder.load()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(onClick = onBack) { Text("← Floor home") }
        Text("Aprobación de conteos", style = MaterialTheme.typography.titleLarge)
        Text(
            "Ajustes PENDING (varianzas de cycle-count)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = stateHolder::load,
                enabled = !busy,
                modifier = Modifier.weight(1f),
            ) { Text("Recargar") }
            Text(
                "Total: ${ui.total}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        if (busy && ui.items.isEmpty()) {
            CircularProgressIndicator()
        }

        if (!busy && ui.items.isEmpty() && ui.error == null) {
            Text("No hay ajustes pendientes", style = MaterialTheme.typography.bodyLarge)
        }

        ui.items.forEach { adj ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "#${adj.adjustmentId} · ${adj.sku ?: "?"} · ${adj.binCode ?: "bin ${adj.binId}"}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "Δ ${adj.quantityChange}" +
                        (adj.expectedQuantity?.let { " · exp $it" } ?: "") +
                        (adj.countedQuantity?.let { " · counted $it" } ?: "") +
                        (adj.cycleCountId?.let { " · CC $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                )
                adj.adjustedBy?.let {
                    Text("Por: $it", style = MaterialTheme.typography.bodySmall)
                }
                if (ui.rejectTargetId == adj.adjustmentId) {
                    OutlinedTextField(
                        value = ui.rejectReason,
                        onValueChange = stateHolder::onRejectReasonChange,
                        label = { Text("Motivo rechazo") },
                        singleLine = false,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = stateHolder::confirmReject,
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("Confirmar rechazo") }
                        OutlinedButton(
                            onClick = stateHolder::cancelReject,
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("Cancelar") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { stateHolder.approve(adj.adjustmentId) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("Aprobar") }
                        OutlinedButton(
                            onClick = { stateHolder.beginReject(adj.adjustmentId) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("Rechazar") }
                    }
                }
            }
        }

        ui.message?.let {
            Text(it, color = MaterialTheme.colorScheme.primary)
        }
        ui.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}
