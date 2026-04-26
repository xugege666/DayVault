package com.dayvault.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.AEADBadTagException

class CryptoEngineTest {
    private val crypto = CryptoEngine()

    @Test
    fun aesGcmRoundTripReturnsOriginalPlaintext() {
        val key = crypto.randomBytes(32)
        val plaintext = "密码内容 can contain anything \n  with spaces".toByteArray()
        val aad = "account:alice".toByteArray()

        val encrypted = crypto.encryptAesGcm(key, plaintext, aad)
        val decrypted = crypto.decryptAesGcm(key, encrypted, aad)

        assertArrayEquals(plaintext, decrypted)
        assertFalse(plaintext.contentEquals(encrypted.ciphertext))
    }

    @Test(expected = AEADBadTagException::class)
    fun aesGcmRejectsModifiedCiphertext() {
        val key = crypto.randomBytes(32)
        val encrypted = crypto.encryptAesGcm(key, "secret".toByteArray())
        val modified = encrypted.copy(ciphertext = encrypted.ciphertext.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() })

        crypto.decryptAesGcm(key, modified)
    }

    @Test
    fun argon2idDerivationIsStableForSameInputs() {
        val salt = crypto.randomBytes(16)

        val first = crypto.deriveKey(
            password = "correct horse battery staple".toCharArray(),
            salt = salt,
            associatedData = "alice"
        )
        val second = crypto.deriveKey(
            password = "correct horse battery staple".toCharArray(),
            salt = salt,
            associatedData = "alice"
        )

        assertArrayEquals(first.bytes, second.bytes)
        assertTrue(first.bytes.size == 32)
    }

    @Test
    fun argon2idDerivationChangesWithSaltAndAccount() {
        val password = "same password".toCharArray()

        val first = crypto.deriveKey(password, ByteArray(16) { 1 }, "alice")
        val second = crypto.deriveKey(password, ByteArray(16) { 2 }, "alice")
        val third = crypto.deriveKey(password, ByteArray(16) { 1 }, "bob")

        assertFalse(first.bytes.contentEquals(second.bytes))
        assertFalse(first.bytes.contentEquals(third.bytes))
    }
}
