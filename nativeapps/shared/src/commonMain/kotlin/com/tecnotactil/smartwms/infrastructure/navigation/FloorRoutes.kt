package com.tecnotactil.smartwms.infrastructure.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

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

@Serializable
data object FloorInventory : NavKey

@Serializable
data object FloorCycleCount : NavKey

@Serializable
data object FloorDirectAdjustment : NavKey

@Serializable
data object FloorCountApprovals : NavKey

@Serializable
data object FloorTransfer : NavKey

/**
 * Required on non-Android targets (desktop JVM, iOS, …).
 * Android also accepts the reflection-only rememberNavBackStack overload;
 * we use the explicit config everywhere for one code path.
 */
val FloorNavSavedStateConfiguration: SavedStateConfiguration =
    SavedStateConfiguration {
        serializersModule = SerializersModule {
            polymorphic(NavKey::class) {
                subclass(FloorHome::class, FloorHome.serializer())
                subclass(FloorReceiving::class, FloorReceiving.serializer())
                subclass(FloorPutaway::class, FloorPutaway.serializer())
                subclass(FloorPicking::class, FloorPicking.serializer())
                subclass(FloorPacking::class, FloorPacking.serializer())
                subclass(FloorShipping::class, FloorShipping.serializer())
                subclass(FloorInventory::class, FloorInventory.serializer())
                subclass(FloorCycleCount::class, FloorCycleCount.serializer())
                subclass(FloorDirectAdjustment::class, FloorDirectAdjustment.serializer())
                subclass(FloorCountApprovals::class, FloorCountApprovals.serializer())
                subclass(FloorTransfer::class, FloorTransfer.serializer())
            }
        }
    }

@Composable
fun rememberFloorNavBackStack(): NavBackStack<NavKey> =
    rememberNavBackStack(FloorNavSavedStateConfiguration, FloorHome)
