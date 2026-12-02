package com.tecnotactil.smartwms.infrastructure.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val AbellisLight = lightColorScheme(
    primary = Color(0xFF004C8B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6F6),
    onPrimaryContainer = Color(0xFF012A50),

    secondary = Color(0xFF013A6B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAF2FA),      // surface-selected
    onSecondaryContainer = Color(0xFF012A50),

    tertiary = Color(0xFFE9A50B),                // gold
    onTertiary = Color(0xFF132234),              // texto oscuro sobre oro (contraste)
    tertiaryContainer = Color(0xFFF6E4B8),
    onTertiaryContainer = Color(0xFF8A5E00),

    background = Color(0xFFEDF2F8),
    onBackground = Color(0xFF132234),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF132234),
    surfaceVariant = Color(0xFFE7EEF6),
    onSurfaceVariant = Color(0xFF5C6B7D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F8FC),
    surfaceContainer = Color(0xFFF7FAFC),
    surfaceContainerHigh = Color(0xFFE7EEF6),
    surfaceContainerHighest = Color(0xFFD9E2EC),

    outline = Color(0xFFD9E2EC),
    outlineVariant = Color(0xFFE4EAF1),

    error = Color(0xFFB3322B),
    onError = Color.White,
    errorContainer = Color(0xFFFDF0EF),
    onErrorContainer = Color(0xFF5E1511),
)

val AbellisDark = darkColorScheme(
    primary = Color(0xFF8CBCEC),                 // --link en oscuro
    onPrimary = Color(0xFF07182B),
    primaryContainer = Color(0xFF17344E),
    onPrimaryContainer = Color(0xFFE6EDF6),

    secondary = Color(0xFF8FB4DA),
    onSecondary = Color(0xFF07182B),
    secondaryContainer = Color(0xFF17344E),
    onSecondaryContainer = Color(0xFFE6EDF6),

    tertiary = Color(0xFFF2B733),
    onTertiary = Color(0xFF07131F),
    tertiaryContainer = Color(0xFF3B3019),
    onTertiaryContainer = Color(0xFFF2B733),

    background = Color(0xFF07131F),
    onBackground = Color(0xFFE6EDF6),
    surface = Color(0xFF0C1D30),
    onSurface = Color(0xFFE6EDF6),
    surfaceVariant = Color(0xFF12283E),
    onSurfaceVariant = Color(0xFFA9B9CB),
    surfaceContainerLowest = Color(0xFF07131F),
    surfaceContainerLow = Color(0xFF0A1828),
    surfaceContainer = Color(0xFF0C1D30),
    surfaceContainerHigh = Color(0xFF12283E),
    surfaceContainerHighest = Color(0xFF17344E),

    outline = Color(0xFF1E334C),
    outlineVariant = Color(0xFF182B42),

    error = Color(0xFFEC7C74),
    onError = Color(0xFF3C2023),
    errorContainer = Color(0xFF3C2023),
    onErrorContainer = Color(0xFFFDF0EF),
)

@Immutable
data class AbellisExtras(
    val success: Color, val successContainer: Color,
    val warning: Color, val warningContainer: Color,
)

val ExtrasLight = AbellisExtras(
    success = Color(0xFF1E7A46), successContainer = Color(0xFFEAF5EE),
    warning = Color(0xFF9A6A00), warningContainer = Color(0xFFFFF6DF),
)

val ExtrasDark = AbellisExtras(
    success = Color(0xFF5BBE86), successContainer = Color(0xFF123A2A),
    warning = Color(0xFFE0A83A), warningContainer = Color(0xFF3B3019),
)

val LocalExtras = staticCompositionLocalOf { ExtrasLight }
