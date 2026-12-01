package com.speedrunmobile.core.ui

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.DataOrigin
import com.speedrunmobile.core.common.Resource

/** Provenance information displayed by [FreshnessBanner]. */
data class Freshness(
    val origin: DataOrigin,
    val fetchedAtMillis: Long,
    val isStale: Boolean,
    val refreshError: AppError?,
)

/** Standard screen state for remote content. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Error(val error: AppError) : LoadState<Nothing>
    data class Content<T>(val data: T, val freshness: Freshness? = null, val refreshing: Boolean = false) : LoadState<T>
}

fun <T> Resource<T>.toContent(): LoadState.Content<T> =
    LoadState.Content(data, Freshness(origin, fetchedAtMillis, isStale, refreshError))

val <T> LoadState<T>.dataOrNull: T? get() = (this as? LoadState.Content<T>)?.data

/** Accumulating list state for paginated endpoints. */
data class PagedState<T>(
    val items: List<T> = emptyList(),
    val loadingInitial: Boolean = true,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
    val error: AppError? = null,
    val freshness: Freshness? = null,
)
