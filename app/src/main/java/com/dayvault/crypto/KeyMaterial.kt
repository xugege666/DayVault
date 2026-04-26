package com.dayvault.crypto

data class SecretKeyBytes(val bytes: ByteArray) {
    init {
        require(bytes.size == 32) { "AES-256 keys must be 32 bytes." }
    }

    fun copyBytes(): ByteArray = bytes.copyOf()
}

data class EncryptedPayload(
    val nonce: ByteArray,
    val ciphertext: ByteArray
)

data class Argon2ParametersConfig(
    val memoryKb: Int = 64 * 1024,
    val iterations: Int = 3,
    val parallelism: Int = 1,
    val outputBytes: Int = 32
)
