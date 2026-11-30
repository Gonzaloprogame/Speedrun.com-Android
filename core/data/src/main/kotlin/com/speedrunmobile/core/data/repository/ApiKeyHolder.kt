package com.speedrunmobile.core.data.repository

import com.speedrunmobile.core.datastore.SecureApiKeyStore
import com.speedrunmobile.core.network.interceptor.ApiKeyProvider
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

    suspend fun ensureLoaded() {
        if (loaded) return
        mutex.withLock {
            if (!loaded) {
                _key.value = store.read()
                loaded = true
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

    override fun currentApiKey(): String? {
        if (!loaded) runBlocking { ensureLoaded() }
        return _key.value
    }
}
