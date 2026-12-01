package com.tecnotactil.smartwms.infrastructure.auth

/**
 * Infrastructure port for the current access token.
 * Feature modules must not read storage directly; AuthSession will implement this later.
 */
fun interface AuthTokenProvider {
    fun getToken(): String?
}

/** Dev / bootstrap provider with no session. */
class EmptyAuthTokenProvider : AuthTokenProvider {
    override fun getToken(): String? = null
}
