package com.speedrunmobile.core.network.interceptor

import com.speedrunmobile.core.network.ApiHeaders
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.io.InterruptedIOException
import java.util.ArrayDeque
import kotlin.math.min
import kotlin.random.Random

/** Supplies the user's API key from secure storage, or null when not linked. */
fun interface ApiKeyProvider {
    fun currentApiKey(): String?
}

/** The API asks clients to send a descriptive User-Agent. */
class UserAgentInterceptor(private val userAgent: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(
        chain.request().newBuilder()
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
            .build(),
    )
}

/**
 * Adds `X-API-Key` only to requests explicitly marked as requiring authentication, so the key is
 * never sent along with anonymous requests. The marker header is always stripped.
 */
class ApiKeyInterceptor(private val provider: ApiKeyProvider) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(ApiHeaders.REQUIRES_AUTH) == null) return chain.proceed(request)
        val builder = request.newBuilder().removeHeader(ApiHeaders.REQUIRES_AUTH)
        if (request.header(ApiHeaders.API_KEY) == null) {
            provider.currentApiKey()?.takeIf { it.isNotBlank() }?.let { builder.header(ApiHeaders.API_KEY, it) }
        }
        return chain.proceed(builder.build())
    }
}

/**
 * Client-side sliding-window limiter. speedrun.com allows 100 requests/minute per IP and answers
 * HTTP 420 beyond that; we stay below the limit ([maxRequests] per [windowMillis]) by delaying
 * requests instead of failing them.
 */
class RateLimitInterceptor(
    private val maxRequests: Int = 90,
    private val windowMillis: Long = 60_000,
    private val clock: () -> Long = System::currentTimeMillis,
    private val sleeper: (Long) -> Unit = { Thread.sleep(it) },
) : Interceptor {
    private val timestamps = ArrayDeque<Long>()
    private val lock = Any()

    override fun intercept(chain: Interceptor.Chain): Response {
        acquire()
        return chain.proceed(chain.request())
    }

    fun acquire() {
        while (true) {
            val waitMillis = synchronized(lock) {
                val now = clock()
                while (timestamps.isNotEmpty() && now - timestamps.peekFirst() >= windowMillis) timestamps.pollFirst()
                if (timestamps.size < maxRequests) {
                    timestamps.addLast(now)
                    return
                }
                windowMillis - (now - timestamps.peekFirst())
            }
            try {
                sleeper(waitMillis.coerceAtLeast(1))
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw InterruptedIOException("Interrupted while waiting for rate limit")
            }
        }
    }
}

/**
 * Retries idempotent GET requests on transient failures: rate limiting (420/429), server errors
 * (500/502/503/504) and network I/O errors, with exponential backoff and jitter. `Retry-After`
 * is honoured when present (capped at [maxDelayMillis]).
 */
class RetryInterceptor(
    private val maxRetries: Int = 3,
    private val baseDelayMillis: Long = 1_000,
    private val maxDelayMillis: Long = 30_000,
    private val sleeper: (Long) -> Unit = { Thread.sleep(it) },
    private val random: Random = Random.Default,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method != "GET") return chain.proceed(request)
        var attempt = 0
        while (true) {
            val response: Response
            try {
                response = chain.proceed(request)
            } catch (e: IOException) {
                if (chain.call().isCanceled() || attempt >= maxRetries) throw e
                backoff(attempt++, null)
                continue
            }
            if (response.code !in RETRYABLE || attempt >= maxRetries) return response
            val retryAfter = response.header("Retry-After")?.trim()?.toLongOrNull()?.times(1000)
            response.close()
            backoff(attempt++, retryAfter)
        }
    }

    private fun backoff(attempt: Int, retryAfterMillis: Long?) {
        val exp = baseDelayMillis * (1L shl min(attempt, 10))
        val jitter = (exp * 0.2 * random.nextDouble()).toLong()
        val delay = min(retryAfterMillis ?: (exp + jitter), maxDelayMillis)
        try {
            sleeper(delay)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw InterruptedIOException("Interrupted during retry backoff")
        }
    }

    companion object {
        val RETRYABLE = setOf(420, 429, 500, 502, 503, 504)
    }
}
