package com.speedrunmobile.core.common

/** Where a piece of data came from. Shown in the UI so users know if data is live or cached. */
enum class DataOrigin { NETWORK, CACHE }

/**
 * A value together with its provenance.
 *
 * @param fetchedAtMillis wall-clock time when the data was obtained from the API.
 * @param isStale true when the cache was older than its time-to-live and refreshing failed.
 * @param refreshError the error that prevented a refresh (data is then served from cache).
 */
data class Resource<out T>(
    val data: T,
    val origin: DataOrigin,
    val fetchedAtMillis: Long,
    val isStale: Boolean = false,
    val refreshError: AppError? = null,
) {
    fun <R> map(transform: (T) -> R): Resource<R> =
        Resource(transform(data), origin, fetchedAtMillis, isStale, refreshError)
}

/** Result type used across use cases. */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>
}

suspend fun <T> runCatchingApp(block: suspend () -> T): Outcome<T> = try {
    Outcome.Success(block())
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Throwable) {
    Outcome.Failure(e.toAppError())
}
