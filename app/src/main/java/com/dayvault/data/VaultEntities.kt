package com.dayvault.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["name"], unique = true)]
)
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val salt: ByteArray,
    val vaultKeyNonce: ByteArray,
    val encryptedVaultKey: ByteArray,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "records",
    indices = [Index(value = ["accountId"])]
)
data class RecordEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val titleNonce: ByteArray,
    val encryptedTitle: ByteArray,
    val loginNonce: ByteArray,
    val encryptedLogin: ByteArray,
    val urlNonce: ByteArray,
    val encryptedUrl: ByteArray,
    val notesNonce: ByteArray,
    val encryptedNotes: ByteArray,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "secrets",
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["recordId"]),
        Index(value = ["recordId", "role"])
    ]
)
data class SecretEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val recordId: String,
    val role: String,
    val kind: String,
    val nameNonce: ByteArray,
    val encryptedName: ByteArray,
    val mimeType: String,
    val size: Long,
    val contentHash: String,
    val blobName: String,
    val blobNonce: ByteArray,
    val createdAt: Long,
    val updatedAt: Long
)
