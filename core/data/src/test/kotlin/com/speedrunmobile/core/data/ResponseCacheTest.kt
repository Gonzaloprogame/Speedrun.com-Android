package com.speedrunmobile.core.data

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.AppException
import com.speedrunmobile.core.common.DataOrigin
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.data.cache.RequestDeduplicator
import com.speedrunmobile.core.data.cache.ResponseCache
import com.speedrunmobile.core.database.dao.CacheDao
import com.speedrunmobile.core.database.entity.CachedResponseEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class FakeCacheDao : CacheDao {
    val map = mutableMapOf<String, CachedResponseEntity>()
    override suspend fun get(key: String) = map[key]
    override suspend fun put(entity: CachedResponseEntity) { map[entity.key] = entity }
    override suspend fun clear() = map.clear()
    override suspend fun deleteOlderThan(olderThan: Long) { map.values.removeIf { it.fetchedAtMillis < olderThan } }
    override suspend fun deleteByPrefix(prefix: String) { map.keys.removeIf { it.startsWith(prefix) } }
    override suspend fun count() = map.size
}

class ResponseCacheTest {
    private var now = 1_000_000L
    private val dao = FakeCacheDao()
    private val cache = ResponseCache(dao, Json, WallClock { now }, RequestDeduplicator())
    private var calls = 0

    private suspend fun load(force: Boolean = false, fail: AppError? = null) =
        cache.get("k", 10.minutes, String.serializer(), force) {
            calls++
            if (fail != null) throw AppException(fail)
            "value$calls"
        }

    @Test fun servesFreshCacheWithoutNetwork() = runTest {
        val first = load()
        assertEquals(DataOrigin.NETWORK, first.origin)
        now += 5.minutes.inWholeMilliseconds
        val second = load()
        assertEquals(DataOrigin.CACHE, second.origin)
        assertEquals("value1", second.data)
        assertEquals(1, calls)
    }

    @Test fun refreshesWhenExpiredOrForced() = runTest {
        load()
        now += 11.minutes.inWholeMilliseconds
        assertEquals("value2", load().data)
        assertEquals("value3", load(force = true).data)
    }

    @Test fun fallsBackToStaleCacheOnNetworkError() = runTest {
        load()
        now += 60.minutes.inWholeMilliseconds
        val r = load(fail = AppError.Network)
        assertEquals(DataOrigin.CACHE, r.origin)
        assertTrue(r.isStale)
        assertEquals(AppError.Network, r.refreshError)
        assertEquals("value1", r.data)
    }

    @Test fun notFoundIsNotMaskedByCache() = runTest {
        load()
        try {
            load(force = true, fail = AppError.NotFound)
            fail("expected exception")
        } catch (e: AppException) {
            assertEquals(AppError.NotFound, e.error)
        }
    }

    @Test fun errorWithoutCachePropagates() = runTest {
        try {
            load(fail = AppError.RateLimited(5))
            fail("expected exception")
        } catch (e: AppException) {
            assertEquals(AppError.RateLimited(5), e.error)
        }
    }

    @Test fun corruptedEntryIsIgnored() = runTest {
        dao.map["k"] = CachedResponseEntity("k", "{not json", now)
        val r = load()
        assertEquals(DataOrigin.NETWORK, r.origin)
        assertFalse(r.isStale)
    }

    @Test fun deduplicatesConcurrentRequests() = runTest {
        val dedupe = RequestDeduplicator()
        val gate = CompletableDeferred<Unit>()
        var executions = 0
        val a = async { dedupe.dedupe("x") { executions++; gate.await(); 42 } }
        testScheduler.runCurrent() // `a` is now suspended inside the in-flight call
        val b = async { dedupe.dedupe("x") { executions++; 0 } }
        testScheduler.runCurrent() // `b` joins the in-flight call
        gate.complete(Unit)
        assertEquals(42, a.await())
        assertEquals(42, b.await())
        assertEquals(1, executions)
    }
}
