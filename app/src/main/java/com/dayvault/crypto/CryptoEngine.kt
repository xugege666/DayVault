package com.dayvault.crypto

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class CryptoEngine(
    private val secureRandom: SecureRandom = SecureRandom()
) {
    fun randomBytes(size: Int): ByteArray {
        require(size > 0) { "Random byte size must be positive." }
        return ByteArray(size).also { secureRandom.nextBytes(it) }
    }

    fun deriveKey(
        password: CharArray,
        salt: ByteArray,
        associatedData: String,
        config: Argon2ParametersConfig = Argon2ParametersConfig()
    ): SecretKeyBytes {
        require(salt.size >= 16) { "Argon2id salt must be at least 16 bytes." }
        val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withSalt(salt)
            .withMemoryAsKB(config.memoryKb)
            .withIterations(config.iterations)
            .withParallelism(config.parallelism)
            .build()
        val generator = Argon2BytesGenerator()
        val output = ByteArray(config.outputBytes)
        val contextualPassword = (associatedData + "\u0000" + password.concatToString()).toCharArray()

        try {
            generator.init(params)
            generator.generateBytes(contextualPassword, output)
            return SecretKeyBytes(output)
        } finally {
            contextualPassword.fill('\u0000')
        }
    }

    fun encryptAesGcm(
        key: ByteArray,
        plaintext: ByteArray,
        aad: ByteArray = ByteArray(0)
    ): EncryptedPayload {
        require(key.size == 32) { "AES-256-GCM requires a 32 byte key." }
        val nonce = randomBytes(GCM_NONCE_BYTES)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        if (aad.isNotEmpty()) {
            cipher.updateAAD(aad)
        }
        return EncryptedPayload(
            nonce = nonce,
            ciphertext = cipher.doFinal(plaintext)
        )
    }

    fun decryptAesGcm(
        key: ByteArray,
        encryptedPayload: EncryptedPayload,
        aad: ByteArray = ByteArray(0)
    ): ByteArray {
        require(key.size == 32) { "AES-256-GCM requires a 32 byte key." }
        require(encryptedPayload.nonce.size == GCM_NONCE_BYTES) { "AES-GCM nonce must be 12 bytes." }
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, encryptedPayload.nonce)
        )
        if (aad.isNotEmpty()) {
            cipher.updateAAD(aad)
        }
        return cipher.doFinal(encryptedPayload.ciphertext)
    }

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

    fun constantTimeEquals(first: ByteArray, second: ByteArray): Boolean =
        MessageDigest.isEqual(first, second)

    companion object {
        private const val AES_GCM = "AES/GCM/NoPadding"
        private const val GCM_NONCE_BYTES = 12
        private const val GCM_TAG_BITS = 128
    }
}
