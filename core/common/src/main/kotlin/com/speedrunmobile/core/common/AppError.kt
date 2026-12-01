package com.speedrunmobile.core.common

/**
 * Normalised error model shared by every layer. HTTP specifics are mapped once in the data layer
 * so the UI only needs to know *what* went wrong, not how.
 */
sealed interface AppError {
    /** No connectivity / timeout / DNS failure. */
    data object Network : AppError

    /** HTTP 403: missing, invalid or revoked API key. */
    data object Unauthorized : AppError

    /** HTTP 404: the resource does not exist (or an invalid filter ID was used). */
    data object NotFound : AppError

    /** HTTP 420/429: speedrun.com rate limit (100 requests/minute per IP). */
    data class RateLimited(val retryAfterSeconds: Long?) : AppError

    /** HTTP 5xx. */
    data class Server(val code: Int) : AppError

    /** Response could not be parsed. */
    data class Parsing(val detail: String?) : AppError

    /** Local validation failure (e.g. malformed import file). */
    data class Validation(val detail: String) : AppError

    data class Unknown(val detail: String?) : AppError
}

class AppException(val error: AppError, cause: Throwable? = null) :
    Exception(error.toString(), cause)

fun Throwable.toAppError(): AppError = when (this) {
    is AppException -> error
    else -> AppError.Unknown(message)
}
