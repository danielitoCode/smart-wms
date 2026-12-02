package com.tecnotactil.smartwms.infrastructure.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Floor-ops navigation keys (Navigation 3).
 * Infrastructure shell only — no feature imports.
 * Apps own entryProvider wiring to feature screens.
 */
@Serializable
data object FloorHome : NavKey

@Serializable
data object FloorReceiving : NavKey

@Serializable
data object FloorPutaway : NavKey

@Serializable
data object FloorPicking : NavKey

@Serializable
data object FloorPacking : NavKey

@Serializable
data object FloorShipping : NavKey
