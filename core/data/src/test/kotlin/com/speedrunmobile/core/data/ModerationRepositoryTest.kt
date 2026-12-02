package com.speedrunmobile.core.data

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.Outcome
import com.speedrunmobile.core.common.WallClock
import com.speedrunmobile.core.data.cache.RequestDeduplicator
import com.speedrunmobile.core.data.cache.ResponseCache
import com.speedrunmobile.core.data.repository.ApiKeyHolder
import com.speedrunmobile.core.data.repository.ModerationRepositoryImpl
import com.speedrunmobile.core.database.entity.CachedResponseEntity
import com.speedrunmobile.core.datastore.SecureApiKeyStore
import com.speedrunmobile.core.datastore.StoredApiKey
import com.speedrunmobile.core.network.ApiHeaders
import com.speedrunmobile.core.network.NetworkJson
import com.speedrunmobile.core.network.SpeedrunApi
import com.speedrunmobile.core.network.interceptor.ApiKeyInterceptor
import com.speedrunmobile.core.network.interceptor.RetryInterceptor
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ModerationRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: ModerationRepositoryImpl
    private val dao = FakeCacheDao()
    private val sleeps = mutableListOf<Long>()

    @Before fun setUp() = runTest {
        server = MockWebServer().apply { start() }
        val store = mockk<SecureApiKeyStore>(relaxed = true) { coEvery { load() } returns StoredApiKey.Present("modkey12345") }
        val holder = ApiKeyHolder(store).also { it.ensureLoaded() }
        val client = OkHttpClient.Builder()
            .addInterceptor(RetryInterceptor(sleeper = { sleeps += it }))
            .addInterceptor(ApiKeyInterceptor(holder))
            .build()
        val api = Retrofit.Builder().baseUrl(server.url("/api/v1/")).client(client)
            .addConverterFactory(NetworkJson.json.asConverterFactory("application/json".toMediaType()))
            .build().create(SpeedrunApi::class.java)
        val cache = ResponseCache(dao, NetworkJson.json, WallClock { 1_000 }, RequestDeduplicator())
        repo = ModerationRepositoryImpl(api, cache, mockk(), holder)
    }

    @After fun tearDown() = server.shutdown()

    @Test fun verifySendsDocumentedBodyWithKeyAndInvalidatesCache() = runTest {
        dao.map["run:r1"] = CachedResponseEntity("run:r1", "{}", 0)
        dao.map["lb:g1/c1/null?top=null"] = CachedResponseEntity("lb:g1/c1/null?top=null", "{}", 0)
        dao.map["lb:other/c1"] = CachedResponseEntity("lb:other/c1", "{}", 0)
        server.enqueue(MockResponse().setBody("""{"data":{"id":"r1"}}"""))

        val result = repo.verifyRun("r1", "g1")

        assertEquals(Outcome.Success(Unit), result)
        val req = server.takeRequest()
        assertEquals("PUT", req.method)
        assertEquals("/api/v1/runs/r1/status", req.path)
        assertEquals("modkey12345", req.getHeader(ApiHeaders.API_KEY))
        assertNull(req.getHeader(ApiHeaders.REQUIRES_AUTH))
        assertEquals("""{"status":{"status":"verified"}}""", req.body.readUtf8())
        assertTrue("run:r1" !in dao.map && "lb:g1/c1/null?top=null" !in dao.map)
        assertTrue("lb:other/c1" in dao.map)
    }

    @Test fun rejectRequiresReasonAndSendsIt() = runTest {
        assertTrue((repo.rejectRun("r1", "g1", "   ") as Outcome.Failure).error is AppError.Validation)
        assertEquals(0, server.requestCount)

        server.enqueue(MockResponse().setBody("""{"data":{"id":"r1"}}"""))
        repo.rejectRun("r1", "g1", "  Video is private  ")
        assertEquals("""{"status":{"status":"rejected","reason":"Video is private"}}""", server.takeRequest().body.readUtf8())
    }

    @Test fun forbiddenAndValidationErrorsAreMappedAndNeverRetried() = runTest {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"status":403,"message":"no permission"}"""))
        assertEquals(Outcome.Failure(AppError.Unauthorized), repo.verifyRun("r1", "g1"))

        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"status":400,"message":"Invalid status","errors":["[reason] is missing"]}"""))
        val v = repo.rejectRun("r1", "g1", "x") as Outcome.Failure
        assertEquals(AppError.Validation("Invalid status [reason] is missing"), v.error)

        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(Outcome.Failure(AppError.Server(503)), repo.verifyRun("r1", "g1"))
        assertEquals(3, server.requestCount) // PUT is not retried
        assertTrue(sleeps.isEmpty())
    }
}
