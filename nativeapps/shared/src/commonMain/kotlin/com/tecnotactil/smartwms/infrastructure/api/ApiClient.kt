package com.tecnotactil.smartwms.infrastructure.api

import com.tecnotactil.smartwms.infrastructure.auth.AuthTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Shared HTTP client for all features (equivalent to webapp ApiClient).
 * Single instance at infrastructure level — features receive it via DI.
 */
class ApiClient(
    // internal: public inline get/post/request must access these (Kotlin visibility rule)
    internal val httpClient: HttpClient,
    internal val config: ApiConfig,
) {
    suspend inline fun <reified T> get(
        path: String,
        anonymous: Boolean = false,
    ): T = request(path, HttpMethod.Get, body = null, anonymous = anonymous)

    suspend inline fun <reified T> post(
        path: String,
        body: Any? = null,
        anonymous: Boolean = false,
    ): T = request(path, HttpMethod.Post, body = body, anonymous = anonymous)

    suspend inline fun <reified T> request(
        path: String,
        method: HttpMethod,
        body: Any? = null,
        anonymous: Boolean = false,
    ): T {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val absolute = buildUrl(config.baseUrl, normalizedPath)

        try {
            val response = httpClient.request {
                this.method = method
                url(absolute)
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
                // anonymous is reserved for auth: skip bearer when true (header set in defaultRequest only if provider has token;
                // full per-request override comes with AuthSession)
            }

            if (response.status.value >= 400) {
                val text = runCatching { response.bodyAsText() }.getOrNull()
                throw ApiError.fromResponse(response.status.value, text)
            }

            if (response.status == HttpStatusCode.NoContent) {
                @Suppress("UNCHECKED_CAST")
                return Unit as T
            }

            return response.body()
        } catch (e: ApiError) {
            throw e
        } catch (e: Exception) {
            val msg = e.message ?: "Network error"
            if (msg.contains("timeout", ignoreCase = true)) throw ApiError.timeout()
            throw ApiError.network(msg)
        }
    }

    companion object {
        fun buildUrl(baseUrl: String, path: String): String {
            val base = baseUrl.trimEnd('/')
            return if (base.isEmpty()) path else "$base$path"
        }

        fun createHttpClient(
            engineFactory: HttpClientEngineFactory<*>,
            config: ApiConfig,
            tokenProvider: AuthTokenProvider,
        ): HttpClient {
            return HttpClient(engineFactory) {
                expectSuccess = false
                install(HttpTimeout) {
                    requestTimeoutMillis = config.timeoutMs
                    connectTimeoutMillis = config.timeoutMs
                    socketTimeoutMillis = config.timeoutMs
                }
                install(ContentNegotiation) {
                    json(
                        Json {
                            ignoreUnknownKeys = true
                            isLenient = true
                            encodeDefaults = true
                        },
                    )
                }
                install(Logging) {
                    // Ktor 3.x: BASIC was removed; INFO is the closest default
                    level = LogLevel.INFO
                }
                defaultRequest {
                    header(HttpHeaders.Accept, "application/json")
                    tokenProvider.getToken()?.let { token ->
                        header(HttpHeaders.Authorization, "Bearer $token")
                    }
                }
            }
        }
    }
}
