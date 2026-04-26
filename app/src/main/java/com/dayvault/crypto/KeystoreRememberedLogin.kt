package com.dayvault.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.rememberedLoginStore by preferencesDataStore(name = "remembered_login")

data class RememberedLogin(
    val accountName: String,
    val vaultKey: ByteArray
)

interface RememberedLoginStore {
    suspend fun save(accountName: String, vaultKey: ByteArray)
    suspend fun load(): RememberedLogin?
    suspend fun clear()
}

class KeystoreRememberedLogin(private val context: Context) : RememberedLoginStore {
    override suspend fun save(accountName: String, vaultKey: ByteArray) {
        runCatching {
            saveWithCurrentKey(accountName, vaultKey)
        }.getOrElse {
            deleteKey()
            saveWithCurrentKey(accountName, vaultKey)
        }
    }

    private suspend fun saveWithCurrentKey(accountName: String, vaultKey: ByteArray) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(vaultKey)

        context.rememberedLoginStore.edit { prefs ->
            prefs[ACCOUNT_NAME] = accountName
            prefs[NONCE] = encoder.encodeToString(cipher.iv)
            prefs[CIPHERTEXT] = encoder.encodeToString(encrypted)
        }
    }

    override suspend fun load(): RememberedLogin? {
        val prefs = context.rememberedLoginStore.data.first()
        val accountName = prefs[ACCOUNT_NAME] ?: return null
        val nonce = prefs[NONCE]?.let(decoder::decode) ?: return null
        val ciphertext = prefs[CIPHERTEXT]?.let(decoder::decode) ?: return null

        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, nonce))
            RememberedLogin(accountName = accountName, vaultKey = cipher.doFinal(ciphertext))
        }.getOrNull()
    }

    override suspend fun clear() {
        context.rememberedLoginStore.edit { it.clear() }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let {
            return it.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)

        keyGenerator.init(builder.build())
        return keyGenerator.generateKey()
    }

    private fun deleteKey() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "dayvault.remembered.login.v2"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
        val ACCOUNT_NAME = stringPreferencesKey("account_name")
        val NONCE = stringPreferencesKey("nonce")
        val CIPHERTEXT = stringPreferencesKey("ciphertext")
        val encoder: Base64.Encoder = Base64.getEncoder()
        val decoder: Base64.Decoder = Base64.getDecoder()
    }
}
