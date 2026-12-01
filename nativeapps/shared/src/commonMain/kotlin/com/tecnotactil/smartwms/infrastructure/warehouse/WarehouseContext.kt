package com.tecnotactil.smartwms.infrastructure.warehouse

import com.tecnotactil.smartwms.infrastructure.cache.PreferencesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Active warehouse scope — mirrors webapp F0.3 WarehouseContext rules.
 * Infrastructure-level: features read activeWarehouseId / requireWarehouseId;
 * they do not open PreferencesStore for warehouse selection.
 */
class WarehouseContext(
    private val preferences: PreferencesStore,
) {
    data class State(
        val authorizedIds: List<Int> = emptyList(),
        val activeWarehouseId: Int? = null,
        /** Bumps when active warehouse changes — features can reload. */
        val generation: Long = 0L,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    val activeWarehouseId: Int?
        get() = _state.value.activeWarehouseId

    val generation: Long
        get() = _state.value.generation

    suspend fun restore() {
        val stored = preferences.getString(KEY_ACTIVE)?.toIntOrNull()
        if (stored != null && stored > 0) {
            _state.value = _state.value.copy(activeWarehouseId = stored)
        }
    }

    /**
     * After login / me: set authorized warehouses from the user profile
     * and resolve a valid active id (stored → single grant → first grant).
     */
    suspend fun syncFromUser(authorizedWarehouseIds: List<Int>) {
        val authorized = authorizedWarehouseIds.filter { it > 0 }.distinct()
        val preferred = preferences.getString(KEY_ACTIVE)?.toIntOrNull()
        val resolved = resolveActiveWarehouseId(
            authorizedIds = authorized,
            preferredId = preferred ?: _state.value.activeWarehouseId,
        )
        val gen =
            if (resolved != _state.value.activeWarehouseId) {
                _state.value.generation + 1
            } else {
                _state.value.generation
            }
        _state.value = State(
            authorizedIds = authorized,
            activeWarehouseId = resolved,
            generation = gen,
        )
        if (resolved != null) {
            preferences.putString(KEY_ACTIVE, resolved.toString())
        } else {
            preferences.remove(KEY_ACTIVE)
        }
    }

    suspend fun setActiveWarehouseId(warehouseId: Int) {
        assertWarehouseAuthorized(warehouseId, _state.value.authorizedIds)
        if (_state.value.activeWarehouseId == warehouseId) return
        _state.value = _state.value.copy(
            activeWarehouseId = warehouseId,
            generation = _state.value.generation + 1,
        )
        preferences.putString(KEY_ACTIVE, warehouseId.toString())
    }

    fun requireWarehouseId(): Int {
        val id = _state.value.activeWarehouseId
        require(id != null && id > 0) { "warehouse context required" }
        assertWarehouseAuthorized(id, _state.value.authorizedIds)
        return id
    }

    suspend fun clear() {
        _state.value = State()
        preferences.remove(KEY_ACTIVE)
    }

    companion object {
        private const val KEY_ACTIVE = "smartwms.warehouse.active"

        fun resolveActiveWarehouseId(
            authorizedIds: List<Int>,
            preferredId: Int?,
        ): Int? {
            if (authorizedIds.isEmpty()) return null
            if (preferredId != null && preferredId in authorizedIds) return preferredId
            return authorizedIds.firstOrNull()
        }

        fun assertWarehouseAuthorized(warehouseId: Int, authorizedIds: List<Int>) {
            require(warehouseId > 0) { "warehouseId must be positive" }
            // Empty authorized list = backend did not constrain (treat as open for bootstrap)
            if (authorizedIds.isEmpty()) return
            require(warehouseId in authorizedIds) {
                "warehouse $warehouseId is not authorized for this user"
            }
        }
    }
}
