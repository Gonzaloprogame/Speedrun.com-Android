package com.speedrunmobile.core.data.repository

import com.speedrunmobile.core.datastore.SecureApiKeyStore
import com.speedrunmobile.core.datastore.StoredApiKey
import com.speedrunmobile.core.network.interceptor.ApiKeyProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the decrypted API key in memory for the OkHttp interceptor (which runs on OkHttp's
 * background threads). It is loaded lazily from [SecureApiKeyStore] on first use.
 */
@Singleton
class ApiKeyHolder @Inject constructor(
    private val store: SecureApiKeyStore,
) : ApiKeyProvider {
    private val mutex = Mutex()
    @Volatile private var loaded = false
    private val _key = MutableStateFlow<String?>(null)
    val key: StateFlow<String?> = _key

    /** True once the stored key has been read (present or definitely absent). */
    val isLoaded: Boolean get() = loaded

    /**
     * Loads the stored key once per process. Transient Keystore/disk failures are retried a few
     * times and, if they persist, left "not loaded" so the next access tries again: they never
     * make the app look signed out for the rest of the session.
     */
    suspend fun ensureLoaded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            repeat(RETRIES) { attempt ->
                when (val r = store.load()) {
                    is StoredApiKey.Present -> { _key.value = r.key; loaded = true; return }
                    StoredApiKey.Absent -> { _key.value = null; loaded = true; return }
                    is StoredApiKey.Unavailable -> if (attempt < RETRIES - 1) delay(RETRY_DELAY_MS * (attempt + 1))
                }
            }
        }
    }

    suspend fun set(apiKey: String) {
        store.write(apiKey)
        _key.value = apiKey
        loaded = true
    }

    suspend fun clear() {
        store.clear()
        _key.value = null
        loaded = true
    }

    private companion object {
        const val RETRIES = 3
        const val RETRY_DELAY_MS = 250L
    }

    override fun currentApiKey(): String? {
        if (!loaded) runBlocking { ensureLoaded() }
        return _key.value
    }
}
