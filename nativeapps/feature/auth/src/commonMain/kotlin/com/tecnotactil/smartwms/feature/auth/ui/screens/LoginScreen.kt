package com.tecnotactil.smartwms.feature.auth.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.feature.auth.ui.state.LoginState

@Composable
fun LoginScreen(
    stateHolder: LoginState,
) {
    val ui by stateHolder.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Smart WMS", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Iniciar sesión",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = ui.username,
            onValueChange = stateHolder::onUsernameChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Usuario") },
            enabled = !ui.loading,
        )

        OutlinedTextField(
            value = ui.password,
            onValueChange = stateHolder::onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Contraseña") },
            enabled = !ui.loading,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )

        Button(
            onClick = stateHolder::submit,
            enabled = !ui.loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (ui.loading) "Entrando…" else "Entrar")
        }

        if (ui.loading) {
            CircularProgressIndicator()
        }

        ui.error?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.error)
        }
    }
}
