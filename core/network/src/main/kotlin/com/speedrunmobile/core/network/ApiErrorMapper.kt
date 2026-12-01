package com.speedrunmobile.core.network

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

object ApiErrorMapper {
    fun map(t: Throwable): AppError = when (t) {
        is AppException -> t.error
        is HttpException -> when (val code = t.code()) {
            401, 403 -> AppError.Unauthorized
            404 -> AppError.NotFound
            420, 429 -> AppError.RateLimited(t.response()?.headers()?.get("Retry-After")?.toLongOrNull())
            in 500..599 -> AppError.Server(code)
            else -> AppError.Unknown("HTTP $code")
        }
        is SerializationException -> AppError.Parsing(t.message?.take(200))
        is IllegalArgumentException -> AppError.Parsing(t.message?.take(200))
        is IOException -> AppError.Network
        else -> AppError.Unknown(t.message?.take(200))
    }
}

/** Executes an API call converting any failure into an [AppException]. */
suspend fun <T> apiCall(block: suspend () -> T): T = try {
    block()
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Throwable) {
    throw AppException(ApiErrorMapper.map(e), e)
}
