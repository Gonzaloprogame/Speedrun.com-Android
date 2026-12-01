package com.speedrunmobile.core.datastore

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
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

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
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
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return cipher.iv + cipher.doFinal(plain)
    }

    override fun decrypt(blob: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob, 0, 12))
        return cipher.doFinal(blob, 12, blob.size - 12)
    }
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

    suspend fun read(): String? {
        val encoded = dataStore.data.first()[keyPref] ?: return null
        return try {
            String(cipher.decrypt(Base64.decode(encoded, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (e: Exception) {
            // Key invalidated (e.g. restored on another device): drop the unusable blob.
            clear()
            null
        }
    }

    suspend fun write(apiKey: String) {
        val blob = cipher.encrypt(apiKey.toByteArray(Charsets.UTF_8))
        dataStore.edit { it[keyPref] = Base64.encodeToString(blob, Base64.NO_WRAP) }
    }

    suspend fun clear() {
        dataStore.edit { it.remove(keyPref) }
    }
}
