package com.tecnotactil.smartwms.infrastructure.db

import com.tecnotactil.smartwms.infrastructure.api.ApiClient
import kotlinx.serialization.json.JsonElement

/**
 * Narrow HTTP port used only by [OutboxSyncWorker].
 * Keeps the worker free of Ktor so unit tests can fake the network.
 */
fun interface OutboxHttpTransport {
    suspend fun postJson(path: String, body: JsonElement)
}

class ApiClientOutboxTransport(
    private val api: ApiClient,
) : OutboxHttpTransport {
    override suspend fun postJson(path: String, body: JsonElement) {
        api.post<JsonElement>(path, body = body)
    }
}
