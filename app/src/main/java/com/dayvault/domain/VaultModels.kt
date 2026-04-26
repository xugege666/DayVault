package com.dayvault.domain

enum class SecretKind {
    TEXT,
    IMAGE,
    FILE
}

data class VaultSecret(
    val id: String,
    val kind: SecretKind,
    val name: String,
    val mimeType: String,
    val contentHash: String,
    val size: Long,
    val updatedAt: Long,
    val bytes: ByteArray
) {
    fun duplicateKey(): String = listOf(kind.name, name, contentHash, size.toString()).joinToString("|")
}

data class VaultRecord(
    val id: String,
    val title: String,
    val login: String,
    val url: String,
    val notes: String,
    val currentSecret: VaultSecret?,
    val attachments: List<VaultSecret>,
    val history: List<VaultSecret>,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun duplicateKey(): String = listOf(
        title.trim().lowercase(),
        url.trim().lowercase(),
        login.trim().lowercase()
    ).joinToString("|")
}

data class MergeResult(
    val records: List<VaultRecord>
)
