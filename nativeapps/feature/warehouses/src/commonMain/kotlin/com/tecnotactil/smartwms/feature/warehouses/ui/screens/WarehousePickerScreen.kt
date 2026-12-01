package com.tecnotactil.smartwms.feature.warehouses.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.feature.warehouses.ui.state.WarehousePickerState

@Composable
fun WarehousePickerScreen(
    stateHolder: WarehousePickerState,
) {
    val ui by stateHolder.state.collectAsState()

    LaunchedEffect(Unit) {
        stateHolder.load()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Almacén activo", style = MaterialTheme.typography.titleLarge)
        Text(
            "Selecciona el almacén de trabajo (scope F0.3)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (ui.loading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        ui.error?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.error)
        }

        LazyColumn(
            modifier = Modifier.weight(1f, fill = true),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(ui.warehouses, key = { it.id }) { wh ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { stateHolder.select(wh.id) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = ui.selectedId == wh.id,
                        onClick = { stateHolder.select(wh.id) },
                    )
                    Column {
                        Text("${wh.code} — ${wh.name}", style = MaterialTheme.typography.bodyLarge)
                        Text("id ${wh.id}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Button(
            onClick = stateHolder::confirm,
            enabled = !ui.loading && ui.selectedId != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Continuar")
        }
    }
}
