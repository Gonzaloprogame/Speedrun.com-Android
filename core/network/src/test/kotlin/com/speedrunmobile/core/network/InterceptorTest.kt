package com.speedrunmobile.core.network

import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.network.interceptor.ApiKeyInterceptor
import com.speedrunmobile.core.network.interceptor.RateLimitInterceptor
import com.speedrunmobile.core.network.interceptor.RetryInterceptor
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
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

class InterceptorTest {
    private lateinit var server: MockWebServer
    private val sleeps = mutableListOf<Long>()

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After fun tearDown() = server.shutdown()

    private fun api(key: String? = "secretkey123"): SpeedrunApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(RetryInterceptor(sleeper = { sleeps += it }))
            .addInterceptor(ApiKeyInterceptor { key })
            .build()
        return Retrofit.Builder().baseUrl(server.url("/api/v1/")).client(client)
            .addConverterFactory(NetworkJson.json.asConverterFactory("application/json".toMediaType()))
            .build().create(SpeedrunApi::class.java)
    }

    private val userJson = """{"data":{"id":"abc","names":{"international":"Tester"},"weblink":"w"}}"""

    @Test fun apiKeyOnlySentToAuthenticatedEndpoints() = runTest {
        server.enqueue(MockResponse().setBody(userJson))
        server.enqueue(MockResponse().setBody(userJson))
        api().profile()
        api().user("abc")
        val auth = server.takeRequest()
        assertEquals("secretkey123", auth.getHeader(ApiHeaders.API_KEY))
        assertNull(auth.getHeader(ApiHeaders.REQUIRES_AUTH))
        val anon = server.takeRequest()
        assertNull(anon.getHeader(ApiHeaders.API_KEY))
    }

    @Test fun retriesOn420WithRetryAfter() = runTest {
        server.enqueue(MockResponse().setResponseCode(420).setHeader("Retry-After", "2"))
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(MockResponse().setBody(userJson))
        val user = api().user("abc")
        assertEquals("Tester", user.data.names.international)
        assertEquals(3, server.requestCount)
        assertEquals(2_000L, sleeps[0])
    }

    @Test fun mapsHttpErrors() = runTest {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"status":403,"message":"no key"}"""))
        val err = runCatching { apiCall { api(key = null).profile() } }.exceptionOrNull()
        assertEquals(AppError.Unauthorized, (err as com.speedrunmobile.core.common.AppException).error)

        server.enqueue(MockResponse().setResponseCode(404))
        val notFound = runCatching { apiCall { api().user("zzz") } }.exceptionOrNull() as com.speedrunmobile.core.common.AppException
        assertEquals(AppError.NotFound, notFound.error)
    }

    @Test fun givesUpAfterMaxRetries() = runTest {
        repeat(4) { server.enqueue(MockResponse().setResponseCode(500)) }
        val err = runCatching { apiCall { api().user("abc") } }.exceptionOrNull() as com.speedrunmobile.core.common.AppException
        assertEquals(AppError.Server(500), err.error)
        assertEquals(4, server.requestCount)
    }

    @Test fun rateLimiterWaitsWhenWindowIsFull() {
        var now = 0L
        val waits = mutableListOf<Long>()
        val limiter = RateLimitInterceptor(maxRequests = 2, windowMillis = 1_000, clock = { now }, sleeper = { waits += it; now += it })
        limiter.acquire(); limiter.acquire()
        now = 300
        limiter.acquire()
        assertEquals(listOf(700L), waits)
        assertTrue(now >= 1_000)
    }

    @Test fun userAgentIsSent() {
        server.enqueue(MockResponse().setBody("{}"))
        val client = OkHttpClient.Builder().addInterceptor(com.speedrunmobile.core.network.interceptor.UserAgentInterceptor("SpeedrunMobile/test")).build()
        client.newCall(Request.Builder().url(server.url("/")).build()).execute().close()
        assertEquals("SpeedrunMobile/test", server.takeRequest().getHeader("User-Agent"))
    }
}
