package com.dayvault.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MergeEngineTest {
    @Test
    fun sameIdKeepsNewerSecretAndMovesOlderSecretToHistory() {
        val local = record(
            id = "record-1",
            title = "Email",
            updatedAt = 10,
            current = secret(id = "old", text = "old-password", updatedAt = 10)
        )
        val incoming = record(
            id = "record-1",
            title = "Email",
            updatedAt = 20,
            current = secret(id = "new", text = "new-password", updatedAt = 20)
        )

        val result = MergeEngine.merge(listOf(local), listOf(incoming)).single()

        assertEquals("new", result.currentSecret?.id)
        assertEquals(listOf("old"), result.history.map { it.id })
    }

    @Test
    fun sameTitleUrlAndLoginMergesAsDuplicateEvenWhenIdsDiffer() {
        val local = record(
            id = "local-id",
            title = "Bank",
            login = "me",
            url = "https://bank.example",
            updatedAt = 30,
            current = secret(id = "newer-local", text = "new", updatedAt = 30)
        )
        val incoming = record(
            id = "incoming-id",
            title = "Bank",
            login = "me",
            url = "https://bank.example",
            updatedAt = 15,
            current = secret(id = "older-incoming", text = "old", updatedAt = 15)
        )

        val result = MergeEngine.merge(listOf(local), listOf(incoming)).single()

        assertEquals("local-id", result.id)
        assertEquals("newer-local", result.currentSecret?.id)
        assertEquals(listOf("older-incoming"), result.history.map { it.id })
    }

    @Test
    fun mergeDoesNotDeleteLocalOnlyRecords() {
        val localOnly = record(id = "local-only", title = "Local")
        val incomingOnly = record(id = "incoming-only", title = "Incoming")

        val result = MergeEngine.merge(listOf(localOnly), listOf(incomingOnly))

        assertEquals(setOf("local-only", "incoming-only"), result.map { it.id }.toSet())
    }

    @Test
    fun attachmentsAreDeduplicatedByHashNameAndSize() {
        val attachment = secret(
            id = "attachment-local",
            kind = SecretKind.FILE,
            name = "key.txt",
            contentHash = "hash-1",
            size = 12,
            updatedAt = 5
        )
        val duplicate = attachment.copy(id = "attachment-imported")
        val local = record(id = "record-1", attachments = listOf(attachment))
        val incoming = record(id = "record-1", attachments = listOf(duplicate))

        val result = MergeEngine.merge(listOf(local), listOf(incoming)).single()

        assertEquals(1, result.attachments.size)
        assertTrue(result.attachments.first().id in setOf("attachment-local", "attachment-imported"))
    }

    private fun record(
        id: String,
        title: String = "Title",
        login: String = "user",
        url: String = "https://example.test",
        notes: String = "",
        current: VaultSecret? = null,
        attachments: List<VaultSecret> = emptyList(),
        history: List<VaultSecret> = emptyList(),
        updatedAt: Long = 1
    ): VaultRecord = VaultRecord(
        id = id,
        title = title,
        login = login,
        url = url,
        notes = notes,
        currentSecret = current,
        attachments = attachments,
        history = history,
        createdAt = updatedAt,
        updatedAt = updatedAt
    )

    private fun secret(
        id: String,
        text: String = "",
        kind: SecretKind = SecretKind.TEXT,
        name: String = "secret",
        contentHash: String = id,
        size: Long = text.toByteArray().size.toLong(),
        updatedAt: Long
    ): VaultSecret = VaultSecret(
        id = id,
        kind = kind,
        name = name,
        mimeType = "text/plain",
        contentHash = contentHash,
        size = size,
        updatedAt = updatedAt,
        bytes = text.toByteArray()
    )
}
