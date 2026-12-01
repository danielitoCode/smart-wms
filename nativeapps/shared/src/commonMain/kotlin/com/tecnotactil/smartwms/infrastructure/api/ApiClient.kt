package com.tecnotactil.smartwms.infrastructure.api

import com.tecnotactil.smartwms.infrastructure.auth.AuthTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.takeFrom
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Shared HTTP client for all features (equivalent to webapp ApiClient).
 * Single instance at infrastructure level — features receive it via DI.
 */
class ApiClient(
    private val httpClient: HttpClient,
    private val config: ApiConfig,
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
        try {
            val response = httpClient.request {
                this.method = method
                url {
                    val base = config.baseUrl.trimEnd('/')
                    if (base.isNotEmpty()) {
                        takeFrom(base)
                    }
                    val cleanPath = if (path.startsWith("/")) path else "/$path"
                    // append path segments preserving encoded barcode paths
                    encodedPath = if (encodedPath == "/") cleanPath else encodedPath.trimEnd('/') + cleanPath
                }
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
                if (!anonymous) {
                    // Token attached via defaultRequest in factory when provider has one;
                    // also allow per-call override later.
                }
            }

            if (response.status.value >= 400) {
                val text = runCatching { response.bodyAsText() }.getOrNull()
                val parsed: Any? = text?.let {
                    runCatching {
                        Json { ignoreUnknownKeys = true }.decodeFromString<
                            Map<String, kotlinx.serialization.json.JsonElement>
                        >(it)
                    }.getOrElse { text }
                }
                throw ApiError.fromResponse(response.status.value, parsed ?: text)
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
        fun createHttpClient(
            engineFactory: io.ktor.client.engine.HttpClientEngineFactory<*>,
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
                    level = LogLevel.BASIC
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
