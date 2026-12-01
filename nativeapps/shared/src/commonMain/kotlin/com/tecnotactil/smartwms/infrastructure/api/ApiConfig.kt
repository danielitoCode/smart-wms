package com.tecnotactil.smartwms.infrastructure.api

/**
 * Runtime API configuration.
 * Backend remains the existing SmartWMS / SentryWMS Flask API — do not change contracts here.
 */
data class ApiConfig(
    /** Base URL without trailing slash. Empty = relative paths (device must reach host). */
    val baseUrl: String = "",
    val timeoutMs: Long = 30_000L,
) {
    companion object {
        fun default(): ApiConfig = ApiConfig(
            baseUrl = "",
            timeoutMs = 30_000L,
        )
    }
}
