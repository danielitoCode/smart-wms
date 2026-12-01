package com.tecnotactil.smartwms.infrastructure.cache

/**
 * Infrastructure port for lightweight key-value cache (session flags, last warehouse, etc.).
 * Not feature-specific — implemented with DataStore Preferences in platform modules later.
 * Features must not open DataStore files directly.
 */
interface PreferencesStore {
    suspend fun getString(key: String): String?
    suspend fun putString(key: String, value: String)
    suspend fun remove(key: String)
    suspend fun clear()
}

/** In-memory bootstrap implementation until DataStore is wired. */
class InMemoryPreferencesStore : PreferencesStore {
    private val map = mutableMapOf<String, String>()

    override suspend fun getString(key: String): String? = map[key]

    override suspend fun putString(key: String, value: String) {
        map[key] = value
    }

    override suspend fun remove(key: String) {
        map.remove(key)
    }

    override suspend fun clear() {
        map.clear()
    }
}
