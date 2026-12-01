package com.tecnotactil.smartwms.infrastructure.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Normalized HTTP / API error used across features.
 * Mirrors webapp ApiError (message / validation / network).
 */
class ApiError(
    val status: Int,
    message: String,
    val code: String = "api_error",
    val details: Any? = null,
) : Exception(message) {

    val isNetwork: Boolean
        get() = code == "network" || code == "timeout" || status == 0

    val isUnauthorized: Boolean
        get() = status == 401 || status == 403

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun fromResponse(status: Int, body: Any?): ApiError {
            when (body) {
                is Map<*, *> -> return fromMap(status, body)
                is String -> {
                    if (body.isBlank()) return ApiError(status, "Request failed ($status)")
                    val parsed = runCatching { json.parseToJsonElement(body) }.getOrNull()
                    if (parsed is JsonObject) {
                        return fromJsonObject(status, parsed)
                    }
                    return ApiError(status, body)
                }
                else -> return ApiError(status, "Request failed ($status)")
            }
        }

        private fun fromMap(status: Int, body: Map<*, *>): ApiError {
            val error = body["error"]
            val message = body["message"]
            if (error == "validation_error") {
                val details = body["details"]
                val firstMsg = when (details) {
                    is List<*> -> {
                        val first = details.firstOrNull() as? Map<*, *>
                        (first?.get("msg") ?: first?.get("message")) as? String
                    }
                    else -> null
                }
                return ApiError(
                    status = status,
                    message = firstMsg ?: "Validation error",
                    code = "validation_error",
                    details = details,
                )
            }
            val text = (message as? String)?.takeIf { it.isNotBlank() }
                ?: (error as? String)?.takeIf { it.isNotBlank() }
                ?: "Request failed ($status)"
            return ApiError(status, text, code = (error as? String) ?: "api_error", details = body)
        }

        private fun fromJsonObject(status: Int, obj: JsonObject): ApiError {
            val error = obj["error"]?.jsonPrimitive?.contentOrNull
            val message = obj["message"]?.jsonPrimitive?.contentOrNull
            if (error == "validation_error") {
                val details = obj["details"]
                val firstMsg = (details as? JsonArray)
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.let { it["msg"] ?: it["message"] }
                    ?.jsonPrimitive
                    ?.contentOrNull
                return ApiError(
                    status = status,
                    message = firstMsg ?: "Validation error",
                    code = "validation_error",
                    details = details?.toString(),
                )
            }
            val text = message?.takeIf { it.isNotBlank() }
                ?: error?.takeIf { it.isNotBlank() }
                ?: "Request failed ($status)"
            return ApiError(status, text, code = error ?: "api_error", details = obj.toString())
        }

        fun network(message: String): ApiError =
            ApiError(status = 0, message = message, code = "network")

        fun timeout(): ApiError =
            ApiError(status = 0, message = "Request timed out", code = "timeout")
    }
}

fun toUserMessage(err: Throwable, fallback: String): String =
    when (err) {
        is ApiError -> when {
            err.isNetwork && err.code == "timeout" -> "Tiempo de espera agotado. Reintenta."
            err.isNetwork -> "Error de red. Comprueba la conexión y reintenta."
            else -> err.message?.takeIf { it.isNotBlank() } ?: fallback
        }
        else -> err.message?.takeIf { it.isNotBlank() } ?: fallback
    }
