package com.tecnotactil.smartwms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tecnotactil.smartwms.infrastructure.theme.AbellisTheme

/**
 * Shared shell only — no feature imports (Clean Architecture).
 * Apps compose feature screens outside this module.
 */
@Composable
@Preview
fun App(content: @Composable () -> Unit = { AppPlaceholder() }) {
    AbellisTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Composable
private fun AppPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("Smart WMS — provide feature content from the app module")
    }
}
