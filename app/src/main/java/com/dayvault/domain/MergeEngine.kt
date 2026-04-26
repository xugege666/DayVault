package com.dayvault.domain

object MergeEngine {
    fun merge(local: List<VaultRecord>, incoming: List<VaultRecord>): List<VaultRecord> {
        val result = local.associateBy { it.id }.toMutableMap()

        for (incomingRecord in incoming) {
            val existing = result[incomingRecord.id]
                ?: result.values.firstOrNull { it.duplicateKey() == incomingRecord.duplicateKey() }

            if (existing == null) {
                result[incomingRecord.id] = incomingRecord
            } else {
                val merged = mergeRecord(existing, incomingRecord)
                result.remove(existing.id)
                result[merged.id] = merged
            }
        }

        return result.values.sortedByDescending { it.updatedAt }
    }

    private fun mergeRecord(local: VaultRecord, incoming: VaultRecord): VaultRecord {
        val preferredRecord = if (incoming.updatedAt > local.updatedAt) incoming else local
        val olderRecord = if (preferredRecord === incoming) local else incoming
        val current = chooseCurrentSecret(local.currentSecret, incoming.currentSecret)
        val olderCurrent = olderCurrentSecret(local.currentSecret, incoming.currentSecret, current)
        val history = mergeSecrets(
            local.history + incoming.history + listOfNotNull(olderCurrent)
        ).sortedByDescending { it.updatedAt }
        val attachments = mergeSecrets(local.attachments + incoming.attachments)

        return preferredRecord.copy(
            id = local.id,
            title = preferredRecord.title.ifBlank { olderRecord.title },
            login = preferredRecord.login.ifBlank { olderRecord.login },
            url = preferredRecord.url.ifBlank { olderRecord.url },
            notes = preferredRecord.notes.ifBlank { olderRecord.notes },
            currentSecret = current,
            attachments = attachments,
            history = history,
            createdAt = minOf(local.createdAt, incoming.createdAt),
            updatedAt = maxOf(local.updatedAt, incoming.updatedAt)
        )
    }

    private fun chooseCurrentSecret(first: VaultSecret?, second: VaultSecret?): VaultSecret? =
        when {
            first == null -> second
            second == null -> first
            second.updatedAt > first.updatedAt -> second
            else -> first
        }

    private fun olderCurrentSecret(
        first: VaultSecret?,
        second: VaultSecret?,
        current: VaultSecret?
    ): VaultSecret? {
        if (first == null || second == null || current == null) return null
        return when (current.id) {
            first.id -> second
            second.id -> first
            else -> null
        }
    }

    private fun mergeSecrets(secrets: List<VaultSecret>): List<VaultSecret> =
        secrets
            .groupBy { it.duplicateKey() }
            .map { (_, duplicates) -> duplicates.maxBy { it.updatedAt } }
            .sortedBy { it.name.lowercase() }
}
