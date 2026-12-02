package com.speedrunmobile.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.speedrunmobile.core.data.repository.AccountRepositoryImpl
import com.speedrunmobile.core.data.repository.ApiKeyHolder
import com.speedrunmobile.core.datastore.KeyMissingException
import com.speedrunmobile.core.datastore.PreferencesDataSource
import com.speedrunmobile.core.datastore.SecretCipher
import com.speedrunmobile.core.datastore.SecureApiKeyStore
import com.speedrunmobile.core.datastore.StoredApiKey
import io.mockk.mockk
import java.io.File
import java.security.KeyStoreException
import javax.crypto.AEADBadTagException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Regression tests for "the app signs out of speedrun.com after being closed for a while". */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ApiKeyPersistenceTest {
    @get:Rule val tmp = TemporaryFolder()

    /** Reversible fake cipher whose decrypt can be told to fail with a given error. */
    private class FakeCipher : SecretCipher {
        var failWith: (() -> Exception)? = null
        var failures = Int.MAX_VALUE
        override fun encrypt(plain: ByteArray) = plain.reversedArray()
        override fun decrypt(blob: ByteArray): ByteArray {
            failWith?.let { if (failures-- > 0) throw it() }
            return blob.reversedArray()
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val secureFile by lazy { File(tmp.root, "secure.preferences_pb") }
    private val prefsFile by lazy { File(tmp.root, "prefs.preferences_pb") }
    private val secureStore by lazy { PreferenceDataStoreFactory.create(scope = scope) { secureFile } }
    private val prefsStore by lazy { PreferenceDataStoreFactory.create(scope = scope) { prefsFile } }
    private val cipher = FakeCipher()
    private val key = "abcdefghij1234567890xyz"

    private fun store() = SecureApiKeyStore(secureStore, cipher)
    private fun account(holder: ApiKeyHolder) = AccountRepositoryImpl(mockk(relaxed = true), mockk(relaxed = true), holder, PreferencesDataSource(prefsStore))

    @Test fun keyStoredInAPreviousProcessIsLinkedImmediately() = runBlocking {
        ApiKeyHolder(store()).set(key)
        // New process: fresh holder and repository, nothing loaded yet.
        val repo = account(ApiKeyHolder(store()))
        assertTrue("hasApiKey must load the stored key instead of reporting signed out", repo.hasApiKey.first())
    }

    @Test fun transientKeystoreFailureNeverDeletesTheKey() = runBlocking {
        store().write(key)
        cipher.failWith = { KeyStoreException("Keystore busy") }
        assertTrue(store().load() is StoredApiKey.Unavailable)
        cipher.failWith = null
        assertEquals(StoredApiKey.Present(key), store().load())
    }

    @Test fun holderRetriesTransientFailures() = runBlocking {
        store().write(key)
        cipher.failWith = { java.security.ProviderException("Keystore not ready") }
        cipher.failures = 2 // fails twice, then works
        val holder = ApiKeyHolder(store())
        holder.ensureLoaded()
        assertEquals(key, holder.key.value)
        assertTrue(holder.isLoaded)
    }

    @Test fun persistentTransientFailureIsRetriedOnNextAccess() = runBlocking {
        store().write(key)
        cipher.failWith = { KeyStoreException("Keystore busy") }
        val holder = ApiKeyHolder(store())
        holder.ensureLoaded()
        assertNull(holder.key.value)
        assertTrue("not marked as loaded, so it is retried", !holder.isLoaded)
        cipher.failWith = null
        holder.ensureLoaded()
        assertEquals(key, holder.key.value)
    }

    @Test fun undecryptableKeyIsRemovedAndLinkedNameCleared() = runBlocking {
        ApiKeyHolder(store()).set(key)
        PreferencesDataSource(prefsStore).setLinkedUser("u1", "Nova")
        cipher.failWith = { AEADBadTagException("tag mismatch") }
        val repo = account(ApiKeyHolder(store()))
        repo.restoreSession()
        assertEquals(false, repo.hasApiKey.first())
        assertNull(PreferencesDataSource(prefsStore).preferences.first().linkedUserId)
        cipher.failWith = null
        assertEquals(StoredApiKey.Absent, store().load()) // really removed
    }

    @Test fun missingKeystoreKeyIsPermanent() = runBlocking {
        store().write(key)
        cipher.failWith = { KeyMissingException() }
        assertEquals(StoredApiKey.Absent, store().load())
    }

    @Test fun restoreSessionKeepsLinkedNameWhenKeyIsFine() = runBlocking {
        ApiKeyHolder(store()).set(key)
        PreferencesDataSource(prefsStore).setLinkedUser("u1", "Nova")
        val repo = account(ApiKeyHolder(store()))
        repo.restoreSession()
        assertTrue(repo.hasApiKey.first())
        assertEquals("Nova", PreferencesDataSource(prefsStore).preferences.first().linkedUserName)
    }
}
