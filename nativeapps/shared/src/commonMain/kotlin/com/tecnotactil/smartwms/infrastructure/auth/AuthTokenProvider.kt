package com.tecnotactil.smartwms.infrastructure.auth

/**
 * Infrastructure port for the current access token.
 * Implemented by AuthSession; ApiClient reads it on each authenticated request.
 */
fun interface AuthTokenProvider {
    fun getToken(): String?
}
