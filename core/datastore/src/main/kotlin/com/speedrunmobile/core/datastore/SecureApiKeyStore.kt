package com.speedrunmobile.core.datastore

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.UnrecoverableKeyException
import javax.crypto.AEADBadTagException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/** Encrypts/decrypts small secrets. Abstracted so the store can be tested on the JVM. */
interface SecretCipher {
    fun encrypt(plain: ByteArray): ByteArray
    fun decrypt(blob: ByteArray): ByteArray
}

/**
 * AES-256/GCM with a non-exportable key held by the Android Keystore. The ciphertext layout is
 * `iv (12 bytes) || ciphertext+tag`. The key never leaves secure hardware where available.
 */
class AndroidKeystoreCipher @Inject constructor() : SecretCipher {
    private val alias = "speedrun_mobile_api_key"

    private fun existingKey(): SecretKey? {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.secretKey
    }

    /** Only encryption may create the key: creating it while decrypting would orphan the stored blob. */
    @Synchronized
    private fun keyForEncryption(): SecretKey {
        existingKey()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    override fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keyForEncryption())
        return cipher.iv + cipher.doFinal(plain)
    }

    override fun decrypt(blob: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val key = existingKey() ?: throw KeyMissingException()
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, blob, 0, 12))
        return cipher.doFinal(blob, 12, blob.size - 12)
    }
}

/** The Keystore key that encrypted the stored blob no longer exists (data wiped, app restored elsewhere). */
class KeyMissingException : GeneralSecurityException("Keystore key missing")

/** Result of reading the stored key. */
sealed interface StoredApiKey {
    data class Present(val key: String) : StoredApiKey
    data object Absent : StoredApiKey
    /** Transient failure (e.g. Keystore busy right after boot): the stored key is kept, retry later. */
    data class Unavailable(val cause: Throwable) : StoredApiKey
}

/**
 * Stores the speedrun.com API key encrypted in its own DataStore file. The plain key only lives in
 * memory; it is never logged nor written in clear text. Excluded from backups (see app rules).
 */
@Singleton
class SecureApiKeyStore @Inject constructor(
    @SecurePrefs private val dataStore: DataStore<Preferences>,
    private val cipher: SecretCipher,
) {
    private val keyPref = stringPreferencesKey("api_key_enc")

    /**
     * Reads and decrypts the key. The stored blob is only deleted when it can never be decrypted
     * again (authentication tag mismatch, Keystore key missing or permanently invalidated, corrupt
     * data). Any other error is treated as transient and leaves the key untouched, so a temporary
     * Keystore failure never signs the user out.
     */
    suspend fun load(): StoredApiKey = withContext(Dispatchers.IO) {
        val encoded = try {
            dataStore.data.first()[keyPref]
        } catch (e: IOException) {
            return@withContext StoredApiKey.Unavailable(e)
        } ?: return@withContext StoredApiKey.Absent
        try {
            StoredApiKey.Present(String(cipher.decrypt(Base64.decode(encoded, Base64.NO_WRAP)), Charsets.UTF_8))
        } catch (e: Exception) {
            if (isPermanent(e)) {
                clear()
                StoredApiKey.Absent
            } else {
                StoredApiKey.Unavailable(e)
            }
        }
    }

    suspend fun read(): String? = (load() as? StoredApiKey.Present)?.key

    suspend fun write(apiKey: String) {
        val blob = withContext(Dispatchers.IO) { cipher.encrypt(apiKey.toByteArray(Charsets.UTF_8)) }
        dataStore.edit { it[keyPref] = Base64.encodeToString(blob, Base64.NO_WRAP) }
    }

    private fun isPermanent(e: Throwable): Boolean =
        e is AEADBadTagException || e is KeyMissingException || e is KeyPermanentlyInvalidatedException ||
            e is UnrecoverableKeyException || e is IllegalArgumentException /* corrupt base64 */

    suspend fun clear() {
        dataStore.edit { it.remove(keyPref) }
    }
}
