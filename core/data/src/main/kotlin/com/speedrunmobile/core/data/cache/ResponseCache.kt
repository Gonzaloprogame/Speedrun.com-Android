package com.speedrunmobile.core.data.cache

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import com.speedrunmobile.core.common.DataOrigin
import com.speedrunmobile.core.common.Resource
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.database.dao.CacheDao
import com.speedrunmobile.core.database.entity.CachedResponseEntity
import com.speedrunmobile.core.network.ApiErrorMapper
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Time-to-live per kind of data. Leaderboards change often, platforms almost never. */
object CacheTtl {
    val GAMES_LIST = 6.hours
    val GAME_DETAIL = 12.hours
    val RECORDS = 15.minutes
    val LEADERBOARD = 10.minutes
    val RUNS_FEED = 5.minutes
    val RUN_DETAIL = 30.minutes
    val USER = 1.hours
    val PERSONAL_BESTS = 15.minutes
    val STATIC = 7.days
    val PROFILE = 10.minutes
    val NOTIFICATIONS = 2.minutes
}

/**
 * Collapses concurrent identical requests into one: the second caller awaits the first call's
 * result instead of hitting the API again.
 */
@Singleton
class RequestDeduplicator @Inject constructor() {
    private val mutex = Mutex()
    private val inFlight = mutableMapOf<String, CompletableDeferred<Any?>>()

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> dedupe(key: String, block: suspend () -> T): T {
        var owner = false
        val deferred = mutex.withLock {
            inFlight[key] ?: CompletableDeferred<Any?>().also { inFlight[key] = it; owner = true }
        }
        if (!owner) return deferred.await() as T
        return try {
            val result = block()
            deferred.complete(result)
            result
        } catch (t: Throwable) {
            deferred.completeExceptionally(t)
            throw t
        } finally {
            mutex.withLock { inFlight.remove(key) }
        }
    }
}

/**
 * Offline-first cache for API results. Strategy ("stale-while-error"):
 * 1. If cached data is younger than its TTL and no refresh is forced, serve it (origin CACHE).
 * 2. Otherwise fetch from the API, store and serve (origin NETWORK).
 * 3. If the fetch fails but anything is cached, serve the cache flagged as stale with the error.
 * 4. With nothing cached the error propagates as [AppException].
 */
@Singleton
class ResponseCache @Inject constructor(
    private val dao: CacheDao,
    private val json: Json,
    private val clock: WallClock,
    private val deduplicator: RequestDeduplicator,
) {
    suspend fun <T> get(
        key: String,
        ttl: Duration,
        serializer: KSerializer<T>,
        forceRefresh: Boolean,
        fetch: suspend () -> T,
    ): Resource<T> {
        val cached = readCached(key, serializer)
        val now = clock.nowMillis()
        if (!forceRefresh && cached != null && now - cached.second < ttl.inWholeMilliseconds) {
            return Resource(cached.first, DataOrigin.CACHE, cached.second)
        }
        return try {
            val fresh = deduplicator.dedupe(key) { fetch() }
            val fetchedAt = clock.nowMillis()
            write(key, serializer, fresh, fetchedAt)
            Resource(fresh, DataOrigin.NETWORK, fetchedAt)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            val error = if (e is AppException) e.error else ApiErrorMapper.map(e)
            if (cached != null && error !is AppError.NotFound) {
                Resource(cached.first, DataOrigin.CACHE, cached.second, isStale = true, refreshError = error)
            } else {
                throw if (e is AppException) e else AppException(error, e)
            }
        }
    }

    /** Reads cached data without any network access (used for offline-only screens). */
    suspend fun <T> peek(key: String, serializer: KSerializer<T>): Resource<T>? =
        readCached(key, serializer)?.let { Resource(it.first, DataOrigin.CACHE, it.second) }

    private suspend fun <T> readCached(key: String, serializer: KSerializer<T>): Pair<T, Long>? {
        val entity = dao.get(key) ?: return null
        return try {
            json.decodeFromString(serializer, entity.json) to entity.fetchedAtMillis
        } catch (e: Exception) {
            null // schema changed between app versions: ignore the entry
        }
    }

    private suspend fun <T> write(key: String, serializer: KSerializer<T>, value: T, at: Long) {
        dao.put(CachedResponseEntity(key, json.encodeToString(serializer, value), at))
    }

    suspend fun clear() = dao.clear()
    suspend fun invalidate(prefix: String) = dao.deleteByPrefix(prefix)
    suspend fun count() = dao.count()
    suspend fun prune(maxAge: Duration = 30.days) = dao.deleteOlderThan(clock.nowMillis() - maxAge.inWholeMilliseconds)
}
