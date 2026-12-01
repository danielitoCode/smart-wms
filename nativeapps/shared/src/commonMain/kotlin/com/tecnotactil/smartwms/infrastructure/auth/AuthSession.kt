package com.tecnotactil.smartwms.infrastructure.auth

import com.tecnotactil.smartwms.infrastructure.cache.PreferencesStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Infrastructure session holder — mirrors webapp AuthSession.
 * Implements AuthTokenProvider so ApiClient reads the live token per request.
 * Features must not touch PreferencesStore directly for tokens.
 */
class AuthSession(
    private val preferences: PreferencesStore,
) : AuthTokenProvider {

    @Serializable
    data class AuthUser(
        val userId: Int,
        val username: String,
        val fullName: String,
        val role: String,
        val warehouseIds: List<Int> = emptyList(),
    )

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var token: String? = null

    @Volatile
    private var user: AuthUser? = null

    override fun getToken(): String? = token

    fun getUser(): AuthUser? = user

    fun isAuthenticated(): Boolean = !token.isNullOrBlank()

    /** Load token/user from PreferencesStore into memory (call once at app start). */
    suspend fun restore() {
        token = preferences.getString(KEY_TOKEN)
        val rawUser = preferences.getString(KEY_USER)
        user = rawUser?.let { runCatching { json.decodeFromString<AuthUser>(it) }.getOrNull() }
    }

    suspend fun setSession(token: String, user: AuthUser) {
        this.token = token
        this.user = user
        preferences.putString(KEY_TOKEN, token)
        preferences.putString(KEY_USER, json.encodeToString(AuthUser.serializer(), user))
    }

    suspend fun clear() {
        token = null
        user = null
        preferences.remove(KEY_TOKEN)
        preferences.remove(KEY_USER)
    }

    companion object {
        private const val KEY_TOKEN = "smartwms.auth.token"
        private const val KEY_USER = "smartwms.auth.user"
    }
}
