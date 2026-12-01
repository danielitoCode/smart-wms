package com.tecnotactil.smartwms.infrastructure.api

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
        fun fromResponse(status: Int, body: Any?): ApiError {
            if (body is Map<*, *>) {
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
                return ApiError(status, text, code = error as? String ?: "api_error", details = body)
            }
            if (body is String && body.isNotBlank()) {
                return ApiError(status, body)
            }
            return ApiError(status, "Request failed ($status)")
        }

        fun network(message: String): ApiError =
            ApiError(status = 0, message = message, code = "network")

        fun timeout(): ApiError =
            ApiError(status = 0, message = "Request timed out", code = "timeout")
    }
}
