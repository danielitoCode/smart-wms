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
import com.tecnotactil.smartwms.feature.inventory.ui.state.CycleCountState

@Composable
fun CycleCountScreen(
    stateHolder: CycleCountState,
    onBack: () -> Unit = {},
) {
    val ui by stateHolder.state.collectAsState()
    val busy = ui.loading || ui.submitting || ui.scanning

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(onClick = onBack) { Text("← Floor home") }
        Text("Cycle count", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = ui.binIdInput,
            onValueChange = stateHolder::onBinIdChange,
            label = { Text("Bin ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
        Button(
            onClick = stateHolder::create,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Create count for bin") }

        OutlinedTextField(
            value = ui.countIdInput,
            onValueChange = stateHolder::onCountIdChange,
            label = { Text("Count ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = stateHolder::load,
                enabled = !busy,
                modifier = Modifier.weight(1f),
            ) { Text("Load") }
            OutlinedButton(
                onClick = stateHolder::clear,
                enabled = !busy,
                modifier = Modifier.weight(1f),
            ) { Text("Clear") }
        }

        if (busy) {
            CircularProgressIndicator()
        }

        ui.error?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error)
        }
        ui.message?.let { msg ->
            Text(
                msg,
                color = if (ui.queuedOffline) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }

        ui.detail?.let { detail ->
            Text(
                "Count #${detail.countId} · ${detail.binCode} · ${detail.status}",
                style = MaterialTheme.typography.titleMedium,
            )

            OutlinedTextField(
                value = ui.scanInput,
                onValueChange = stateHolder::onScanInputChange,
                label = { Text("Scan SKU / UPC") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            )
            Button(
                onClick = stateHolder::applyScan,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Apply scan (+1)") }

            detail.lines.forEach { line ->
                val isLastScanned = ui.lastScannedLineId == line.countLineId
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        buildString {
                            append(line.sku)
                            append(" — ")
                            append(line.itemName)
                            if (isLastScanned) append(" · scanned")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isLastScanned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    if (detail.showExpected) {
                        Text(
                            "Expected: ${line.expectedQuantity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedTextField(
                        value = ui.countsByLineId[line.countLineId].orEmpty(),
                        onValueChange = { stateHolder.onCountedQuantityChange(line.countLineId, it) },
                        label = { Text("Counted") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    )
                }
            }

            if (ui.unexpectedByItemId.isNotEmpty()) {
                Text(
                    "Unexpected items",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                ui.unexpectedByItemId.values.forEach { item ->
                    val isLast = ui.lastScannedUnexpectedItemId == item.itemId
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            buildString {
                                append(item.sku)
                                append(" — ")
                                append(item.itemName)
                                append(" · unexpected")
                                if (isLast) append(" · scanned")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        OutlinedTextField(
                            value = item.countedQuantity.toString(),
                            onValueChange = {
                                stateHolder.onUnexpectedQuantityChange(item.itemId, it)
                            },
                            label = { Text("Counted") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy,
                        )
                        OutlinedButton(
                            onClick = { stateHolder.removeUnexpected(item.itemId) },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Remove unexpected") }
                    }
                }
            }

            Button(
                onClick = stateHolder::submit,
                enabled = !busy && (detail.lines.isNotEmpty() || ui.unexpectedByItemId.isNotEmpty()),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Submit count") }
        }

        ui.submitResult?.let { result ->
            Text(
                "Result #${result.countId}: ${result.status} · matched ${result.linesMatched}/${result.totalLines}",
                style = MaterialTheme.typography.bodyMedium,
            )
            result.adjustments.forEach { adj ->
                Text(
                    "${adj.sku}: exp ${adj.expected} / cnt ${adj.counted} → var ${adj.variance}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
