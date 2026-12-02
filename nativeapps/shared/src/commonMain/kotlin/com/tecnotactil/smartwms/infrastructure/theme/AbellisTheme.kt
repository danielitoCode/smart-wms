package com.tecnotactil.smartwms.infrastructure.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun AbellisTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalExtras provides if (darkTheme) ExtrasDark else ExtrasLight,
    ) {
        MaterialExpressiveTheme(
            colorScheme = if (darkTheme) AbellisDark else AbellisLight,
            typography = abellisTypography(),
            shapes = AbellisShapes,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

val MaterialTheme.extras: AbellisExtras
    @Composable get() = LocalExtras.current