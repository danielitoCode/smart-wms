package com.tecnotactil.smartwms.infrastructure.cache

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import okio.Path.Companion.toPath

/**
 * Infrastructure port for lightweight key-value cache (session flags, last warehouse, etc.).
 * Not feature-specific. Features must not open DataStore files directly.
 */
interface PreferencesStore {
    suspend fun getString(key: String): String?
    suspend fun putString(key: String, value: String)
    suspend fun remove(key: String)
    suspend fun clear()
}

/**
 * DataStore-backed PreferencesStore (KMP).
 * Path is provided by the app host (Android filesDir / Desktop user home).
 */
class DataStorePreferencesStore(
    private val dataStore: DataStore<Preferences>,
) : PreferencesStore {

    override suspend fun getString(key: String): String? {
        val prefs = dataStore.data.first()
        return prefs[stringPreferencesKey(key)]
    }

    override suspend fun putString(key: String, value: String) {
        dataStore.edit { it[stringPreferencesKey(key)] = value }
    }

    override suspend fun remove(key: String) {
        dataStore.edit { it.remove(stringPreferencesKey(key)) }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    companion object {
        const val DEFAULT_FILE_NAME = "smartwms.preferences.preferences_pb"

        /**
         * Create a Preferences DataStore at [absolutePath] (full path including file name).
         * Example Android: "${context.filesDir}/$DEFAULT_FILE_NAME"
         * Example Desktop: "${System.getProperty("user.home")}/.smartwms/$DEFAULT_FILE_NAME"
         */
        fun createDataStore(absolutePath: String): DataStore<Preferences> =
            PreferenceDataStoreFactory.createWithPath(
                produceFile = { absolutePath.toPath() },
            )

        fun create(absolutePath: String): DataStorePreferencesStore =
            DataStorePreferencesStore(createDataStore(absolutePath))
    }
}

/** In-memory implementation for unit tests only. */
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
