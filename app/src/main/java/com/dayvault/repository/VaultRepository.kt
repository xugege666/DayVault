package com.dayvault.repository

import android.content.Context
import android.net.Uri
import com.dayvault.crypto.CryptoEngine
import com.dayvault.crypto.EncryptedPayload
import com.dayvault.crypto.RememberedLoginStore
import com.dayvault.data.AccountEntity
import com.dayvault.data.RecordEntity
import com.dayvault.data.SecretEntity
import com.dayvault.data.VaultDao
import com.dayvault.domain.MergeEngine
import com.dayvault.domain.PasswordPolicy
import com.dayvault.domain.SecretKind
import com.dayvault.domain.VaultRecord
import com.dayvault.domain.VaultSecret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.GeneralSecurityException
import java.time.Instant
import java.util.Base64
import java.util.UUID

data class VaultSession(
    val accountId: String,
    val accountName: String,
    val vaultKey: ByteArray
)

data class SecretInput(
    val kind: SecretKind,
    val name: String,
    val mimeType: String,
    val bytes: ByteArray
)

data class RecordInput(
    val id: String? = null,
    val title: String,
    val login: String,
    val url: String,
    val notes: String,
    val currentSecret: SecretInput?
)

data class SecretView(
    val id: String,
    val kind: SecretKind,
    val name: String,
    val mimeType: String,
    val size: Long,
    val updatedAt: Long,
    val bytes: ByteArray
)

data class RecordSummary(
    val id: String,
    val title: String,
    val login: String,
    val url: String,
    val updatedAt: Long,
    val currentSecret: SecretView?
)

data class RecordDetail(
    val id: String,
    val title: String,
    val login: String,
    val url: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long,
    val currentSecret: SecretView?,
    val attachments: List<SecretView>,
    val history: List<SecretView>
)

class VaultRepository(
    private val context: Context?,
    private val dao: VaultDao,
    private val crypto: CryptoEngine,
    private val rememberedLogin: RememberedLoginStore
) {
    suspend fun register(accountName: String, password: CharArray, remember: Boolean): VaultSession =
        withContext(Dispatchers.IO) {
            val trimmedAccount = accountName.trim()
            require(trimmedAccount.isNotEmpty()) { "账号不能为空" }
            PasswordPolicy.requireValid(password)
            require(dao.accountByName(trimmedAccount) == null) { "账号已存在" }

            val accountId = newId()
            val salt = crypto.randomBytes(16)
            val loginKey = crypto.deriveKey(password, salt, trimmedAccount).bytes
            val vaultKey = crypto.randomBytes(32)
            val wrappedVaultKey = crypto.encryptAesGcm(
                key = loginKey,
                plaintext = vaultKey,
                aad = aad("vault-key", accountId, trimmedAccount)
            )
            val now = now()
            dao.insertAccount(
                AccountEntity(
                    id = accountId,
                    name = trimmedAccount,
                    salt = salt,
                    vaultKeyNonce = wrappedVaultKey.nonce,
                    encryptedVaultKey = wrappedVaultKey.ciphertext,
                    createdAt = now,
                    updatedAt = now
                )
            )
            val session = VaultSession(accountId, trimmedAccount, vaultKey)
            saveRememberedLoginIfRequested(session, remember)
            session
        }

    suspend fun login(accountName: String, password: CharArray, remember: Boolean): VaultSession =
        withContext(Dispatchers.IO) {
            val trimmedAccount = accountName.trim()
            PasswordPolicy.requireValid(password)
            val account = dao.accountByName(trimmedAccount) ?: throw authError()
            val loginKey = crypto.deriveKey(password, account.salt, trimmedAccount).bytes
            val vaultKey = try {
                crypto.decryptAesGcm(
                    key = loginKey,
                    encryptedPayload = EncryptedPayload(account.vaultKeyNonce, account.encryptedVaultKey),
                    aad = aad("vault-key", account.id, trimmedAccount)
                )
            } catch (error: GeneralSecurityException) {
                throw authError(error)
            }
            val session = VaultSession(account.id, account.name, vaultKey)
            saveRememberedLoginIfRequested(session, remember)
            session
        }

    suspend fun tryRememberedLogin(): VaultSession? = withContext(Dispatchers.IO) {
        val remembered = runCatching { rememberedLogin.load() }.getOrNull() ?: return@withContext null
        val account = dao.accountByName(remembered.accountName)
        if (account == null) {
            rememberedLogin.clear()
            null
        } else {
            VaultSession(account.id, account.name, remembered.vaultKey)
        }
    }

    suspend fun clearActiveSession() {
        // The active session only lives in Compose state. Nothing is persisted here.
    }

    suspend fun clearRememberedLogin() {
        rememberedLogin.clear()
    }

    suspend fun listAccounts(): List<String> = withContext(Dispatchers.IO) {
        dao.listAccounts().map { it.name }
    }

    suspend fun listRecordSummaries(session: VaultSession): List<RecordSummary> = withContext(Dispatchers.IO) {
        dao.recordsForAccount(session.accountId).map { record ->
            val current = dao.currentSecret(record.id)?.let { decryptSecretView(session, it) }
            RecordSummary(
                id = record.id,
                title = decryptString(session.vaultKey, record.titleNonce, record.encryptedTitle, aad("record-title", record.id)),
                login = decryptString(session.vaultKey, record.loginNonce, record.encryptedLogin, aad("record-login", record.id)),
                url = decryptString(session.vaultKey, record.urlNonce, record.encryptedUrl, aad("record-url", record.id)),
                updatedAt = record.updatedAt,
                currentSecret = current
            )
        }
    }

    suspend fun recordDetail(session: VaultSession, recordId: String): RecordDetail = withContext(Dispatchers.IO) {
        val record = dao.recordById(recordId) ?: error("记录不存在")
        val secrets = dao.secretsForRecord(recordId)
        RecordDetail(
            id = record.id,
            title = decryptString(session.vaultKey, record.titleNonce, record.encryptedTitle, aad("record-title", record.id)),
            login = decryptString(session.vaultKey, record.loginNonce, record.encryptedLogin, aad("record-login", record.id)),
            url = decryptString(session.vaultKey, record.urlNonce, record.encryptedUrl, aad("record-url", record.id)),
            notes = decryptString(session.vaultKey, record.notesNonce, record.encryptedNotes, aad("record-notes", record.id)),
            createdAt = record.createdAt,
            updatedAt = record.updatedAt,
            currentSecret = secrets.firstOrNull { it.role == Role.CURRENT.value }?.let { decryptSecretView(session, it) },
            attachments = secrets.filter { it.role == Role.ATTACHMENT.value }.map { decryptSecretView(session, it) },
            history = secrets.filter { it.role == Role.HISTORY.value }.map { decryptSecretView(session, it) }
        )
    }

    suspend fun saveRecord(session: VaultSession, input: RecordInput): String = withContext(Dispatchers.IO) {
        val recordId = input.id ?: newId()
        val existing = dao.recordById(recordId)
        val now = now()
        val title = encryptString(session.vaultKey, input.title, aad("record-title", recordId))
        val login = encryptString(session.vaultKey, input.login, aad("record-login", recordId))
        val url = encryptString(session.vaultKey, input.url, aad("record-url", recordId))
        val notes = encryptString(session.vaultKey, input.notes, aad("record-notes", recordId))
        dao.upsertRecord(
            RecordEntity(
                id = recordId,
                accountId = session.accountId,
                titleNonce = title.nonce,
                encryptedTitle = title.ciphertext,
                loginNonce = login.nonce,
                encryptedLogin = login.ciphertext,
                urlNonce = url.nonce,
                encryptedUrl = url.ciphertext,
                notesNonce = notes.nonce,
                encryptedNotes = notes.ciphertext,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )

        input.currentSecret?.let { secret ->
            dao.currentSecret(recordId)?.let { dao.markSecretAsHistory(it.id, now) }
            saveSecret(session, recordId, Role.CURRENT, secret, now)
        }
        recordId
    }

    suspend fun addAttachment(session: VaultSession, recordId: String, input: SecretInput) = withContext(Dispatchers.IO) {
        saveSecret(session, recordId, Role.ATTACHMENT, input, now())
    }

    suspend fun deleteSecret(secretId: String) = withContext(Dispatchers.IO) {
        dao.secretById(secretId)?.let {
            blobFile(it.accountId, it.blobName).delete()
            dao.deleteSecret(secretId)
        }
    }

    suspend fun deleteRecord(recordId: String) = withContext(Dispatchers.IO) {
        dao.secretsForRecord(recordId).forEach { blobFile(it.accountId, it.blobName).delete() }
        dao.deleteRecordWithSecrets(recordId)
    }

    suspend fun deleteAccount(session: VaultSession) = withContext(Dispatchers.IO) {
        dao.secretsForAccount(session.accountId).forEach { blobFile(it.accountId, it.blobName).delete() }
        accountBlobDir(session.accountId).deleteRecursively()
        dao.deleteAccountVault(session.accountId)
        rememberedLogin.clear()
    }

    suspend fun exportVault(session: VaultSession, exportPassword: CharArray, hint: String): ByteArray =
        withContext(Dispatchers.IO) {
            PasswordPolicy.requireValid(exportPassword)
            val payload = ExportPayload(
                sourceAccountName = session.accountName,
                records = loadDomainRecords(session).map { it.toExportRecord() },
                exportedAt = now()
            )
            val payloadBytes = json.encodeToString(payload).toByteArray()
            val salt = crypto.randomBytes(16)
            val exportKey = crypto.deriveKey(exportPassword, salt, EXPORT_V2_KEY_CONTEXT).bytes
            val encrypted = crypto.encryptAesGcm(exportKey, payloadBytes, aad(EXPORT_V2_AAD))
            json.encodeToString(
                ExportEnvelope(
                    version = 2,
                    hint = hint.trim(),
                    salt = b64(salt),
                    nonce = b64(encrypted.nonce),
                    ciphertext = b64(encrypted.ciphertext)
                )
            ).toByteArray()
        }

    suspend fun exportVault(session: VaultSession, accountName: String, password: CharArray): ByteArray =
        exportVault(session, password, hint = "")

    suspend fun writeExportToUri(session: VaultSession, exportPassword: CharArray, hint: String, uri: Uri) =
        withContext(Dispatchers.IO) {
            val bytes = exportVault(session, exportPassword, hint)
            requireContext().contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("无法写入导出文件")
        }

    suspend fun writeExportToUri(session: VaultSession, accountName: String, password: CharArray, uri: Uri) =
        writeExportToUri(session, password, hint = "", uri)

    fun exportHint(envelopeBytes: ByteArray): String? {
        val envelope = json.decodeFromString<ExportEnvelope>(envelopeBytes.decodeToString())
        return envelope.hint.takeIf { it.isNotBlank() }
    }

    suspend fun importVault(session: VaultSession, exportPassword: CharArray, uri: Uri): VaultSession =
        withContext(Dispatchers.IO) {
            val envelopeBytes = requireContext().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("无法读取导入文件")
            importVault(session, exportPassword, envelopeBytes)
        }

    suspend fun importVault(session: VaultSession, exportPassword: CharArray, envelopeBytes: ByteArray): VaultSession =
        withContext(Dispatchers.IO) {
            PasswordPolicy.requireValid(exportPassword)
            val envelope = json.decodeFromString<ExportEnvelope>(envelopeBytes.decodeToString())
            val payload = decryptExportPayload(
                envelope = envelope,
                exportPassword = exportPassword,
                legacyAccountName = session.accountName
            )
            val currentRecords = loadDomainRecords(session)
            val incomingRecords = payload.records.map { it.toVaultRecord(session.vaultKey) }
            val merged = MergeEngine.merge(currentRecords, incomingRecords)
            replaceVault(session, merged)
            session
        }

    suspend fun importVault(accountName: String, password: CharArray, uri: Uri): VaultSession =
        withContext(Dispatchers.IO) {
            val envelopeBytes = requireContext().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("无法读取导入文件")
            importVault(accountName, password, envelopeBytes)
        }

    suspend fun importVault(accountName: String, password: CharArray, envelopeBytes: ByteArray): VaultSession =
        withContext(Dispatchers.IO) {
            val trimmedAccount = accountName.trim()
            PasswordPolicy.requireValid(password)
            val envelope = json.decodeFromString<ExportEnvelope>(envelopeBytes.decodeToString())
            val payload = decryptExportPayload(
                envelope = envelope,
                exportPassword = password,
                legacyAccountName = trimmedAccount
            )
            val session = if (dao.accountByName(trimmedAccount) == null) {
                register(trimmedAccount, password, remember = false)
            } else {
                login(trimmedAccount, password, remember = false)
            }

            val currentRecords = loadDomainRecords(session)
            val incomingRecords = payload.records.map { it.toVaultRecord(session.vaultKey) }
            val merged = MergeEngine.merge(currentRecords, incomingRecords)
            replaceVault(session, merged)
            session
        }

    private suspend fun replaceVault(session: VaultSession, records: List<VaultRecord>) {
        dao.secretsForAccount(session.accountId).forEach { blobFileOrNull(it.accountId, it.blobName)?.delete() }
        accountBlobDirOrNull(session.accountId)?.deleteRecursively()
        dao.deleteSecretsForAccount(session.accountId)
        dao.deleteRecordsForAccount(session.accountId)
        records.forEach { writeDomainRecord(session, it) }
    }

    private suspend fun writeDomainRecord(session: VaultSession, record: VaultRecord) {
        val recordId = record.id
        val title = encryptString(session.vaultKey, record.title, aad("record-title", recordId))
        val login = encryptString(session.vaultKey, record.login, aad("record-login", recordId))
        val url = encryptString(session.vaultKey, record.url, aad("record-url", recordId))
        val notes = encryptString(session.vaultKey, record.notes, aad("record-notes", recordId))
        dao.upsertRecord(
            RecordEntity(
                id = recordId,
                accountId = session.accountId,
                titleNonce = title.nonce,
                encryptedTitle = title.ciphertext,
                loginNonce = login.nonce,
                encryptedLogin = login.ciphertext,
                urlNonce = url.nonce,
                encryptedUrl = url.ciphertext,
                notesNonce = notes.nonce,
                encryptedNotes = notes.ciphertext,
                createdAt = record.createdAt,
                updatedAt = record.updatedAt
            )
        )
        record.currentSecret?.let { saveVaultSecret(session, recordId, Role.CURRENT, it) }
        record.attachments.forEach { saveVaultSecret(session, recordId, Role.ATTACHMENT, it) }
        record.history.forEach { saveVaultSecret(session, recordId, Role.HISTORY, it) }
    }

    private suspend fun loadDomainRecords(session: VaultSession): List<VaultRecord> {
        return dao.recordsForAccount(session.accountId).map { record ->
            val secrets = dao.secretsForRecord(record.id)
            VaultRecord(
                id = record.id,
                title = decryptString(session.vaultKey, record.titleNonce, record.encryptedTitle, aad("record-title", record.id)),
                login = decryptString(session.vaultKey, record.loginNonce, record.encryptedLogin, aad("record-login", record.id)),
                url = decryptString(session.vaultKey, record.urlNonce, record.encryptedUrl, aad("record-url", record.id)),
                notes = decryptString(session.vaultKey, record.notesNonce, record.encryptedNotes, aad("record-notes", record.id)),
                currentSecret = secrets.firstOrNull { it.role == Role.CURRENT.value }?.let { decryptVaultSecret(session, it) },
                attachments = secrets.filter { it.role == Role.ATTACHMENT.value }.map { decryptVaultSecret(session, it) },
                history = secrets.filter { it.role == Role.HISTORY.value }.map { decryptVaultSecret(session, it) },
                createdAt = record.createdAt,
                updatedAt = record.updatedAt
            )
        }
    }

    private suspend fun saveSecret(session: VaultSession, recordId: String, role: Role, input: SecretInput, timestamp: Long) {
        saveVaultSecret(
            session = session,
            recordId = recordId,
            role = role,
            secret = VaultSecret(
                id = newId(),
                kind = input.kind,
                name = input.name,
                mimeType = input.mimeType,
                contentHash = contentHash(session.vaultKey, input.bytes),
                size = input.bytes.size.toLong(),
                updatedAt = timestamp,
                bytes = input.bytes
            )
        )
    }

    private suspend fun saveVaultSecret(session: VaultSession, recordId: String, role: Role, secret: VaultSecret) {
        val namePayload = encryptString(session.vaultKey, secret.name, aad("secret-name", secret.id))
        val blobPayload = crypto.encryptAesGcm(session.vaultKey, secret.bytes, aad("secret-bytes", secret.id))
        val blobName = "${secret.id}.blob"
        val blobFile = blobFile(session.accountId, blobName)
        blobFile.parentFile?.mkdirs()
        blobFile.writeBytes(blobPayload.ciphertext)
        dao.upsertSecret(
            SecretEntity(
                id = secret.id,
                accountId = session.accountId,
                recordId = recordId,
                role = role.value,
                kind = secret.kind.name,
                nameNonce = namePayload.nonce,
                encryptedName = namePayload.ciphertext,
                mimeType = secret.mimeType,
                size = secret.size,
                contentHash = contentHash(session.vaultKey, secret.bytes),
                blobName = blobName,
                blobNonce = blobPayload.nonce,
                createdAt = secret.updatedAt,
                updatedAt = secret.updatedAt
            )
        )
    }

    private fun decryptSecretView(session: VaultSession, entity: SecretEntity): SecretView {
        val secret = decryptVaultSecret(session, entity)
        return SecretView(
            id = secret.id,
            kind = secret.kind,
            name = secret.name,
            mimeType = secret.mimeType,
            size = secret.size,
            updatedAt = secret.updatedAt,
            bytes = secret.bytes
        )
    }

    private fun decryptVaultSecret(session: VaultSession, entity: SecretEntity): VaultSecret {
        val name = decryptString(session.vaultKey, entity.nameNonce, entity.encryptedName, aad("secret-name", entity.id))
        val bytes = crypto.decryptAesGcm(
            session.vaultKey,
            EncryptedPayload(entity.blobNonce, blobFile(entity.accountId, entity.blobName).readBytes()),
            aad("secret-bytes", entity.id)
        )
        return VaultSecret(
            id = entity.id,
            kind = SecretKind.valueOf(entity.kind),
            name = name,
            mimeType = entity.mimeType,
            contentHash = entity.contentHash,
            size = entity.size,
            updatedAt = entity.updatedAt,
            bytes = bytes
        )
    }

    private fun encryptString(key: ByteArray, value: String, aad: ByteArray): EncryptedPayload =
        crypto.encryptAesGcm(key, value.toByteArray(), aad)

    private fun decryptString(key: ByteArray, nonce: ByteArray, ciphertext: ByteArray, aad: ByteArray): String =
        crypto.decryptAesGcm(key, EncryptedPayload(nonce, ciphertext), aad).decodeToString()

    private fun authError(cause: Throwable? = null): IllegalArgumentException =
        IllegalArgumentException("账号或密码错误", cause)

    private fun importPasswordError(cause: Throwable? = null): IllegalArgumentException =
        IllegalArgumentException("导入密码错误", cause)

    private fun decryptExportPayload(
        envelope: ExportEnvelope,
        exportPassword: CharArray,
        legacyAccountName: String
    ): ExportPayload {
        val salt = unb64(envelope.salt)
        val keyContext = when (envelope.version) {
            1 -> legacyAccountName
            2 -> EXPORT_V2_KEY_CONTEXT
            else -> error("不支持的导出文件版本")
        }
        val payloadAad = when (envelope.version) {
            1 -> aad("dayvault-export-v1", legacyAccountName)
            2 -> aad(EXPORT_V2_AAD)
            else -> error("不支持的导出文件版本")
        }
        val exportKey = crypto.deriveKey(exportPassword, salt, keyContext).bytes
        val decryptedPayload = try {
            crypto.decryptAesGcm(
                exportKey,
                EncryptedPayload(unb64(envelope.nonce), unb64(envelope.ciphertext)),
                payloadAad
            )
        } catch (error: GeneralSecurityException) {
            throw importPasswordError(error)
        }
        return json.decodeFromString(decryptedPayload.decodeToString())
    }

    private fun contentHash(key: ByteArray, bytes: ByteArray): String = b64(crypto.hmacSha256(key, bytes))

    private suspend fun saveRememberedLoginIfRequested(session: VaultSession, remember: Boolean) {
        if (!remember) return
        runCatching {
            rememberedLogin.save(session.accountName, session.vaultKey)
        }
    }

    private fun requireContext(): Context = context ?: error("此操作需要 Android Context")

    private fun accountBlobDir(accountId: String): File = File(requireContext().filesDir, "vault_blobs/$accountId")

    private fun accountBlobDirOrNull(accountId: String): File? =
        context?.let { File(it.filesDir, "vault_blobs/$accountId") }

    private fun blobFile(accountId: String, blobName: String): File = File(accountBlobDir(accountId), blobName)

    private fun blobFileOrNull(accountId: String, blobName: String): File? =
        accountBlobDirOrNull(accountId)?.let { File(it, blobName) }

    private fun aad(vararg parts: String): ByteArray = parts.joinToString(":").toByteArray()

    private fun now(): Long = Instant.now().toEpochMilli()

    private fun newId(): String = UUID.randomUUID().toString()

    private fun b64(bytes: ByteArray): String = encoder.encodeToString(bytes)

    private fun unb64(value: String): ByteArray = decoder.decode(value)

    private fun VaultRecord.toExportRecord(): ExportRecord = ExportRecord(
        id = id,
        title = title,
        login = login,
        url = url,
        notes = notes,
        currentSecret = currentSecret?.toExportSecret(),
        attachments = attachments.map { it.toExportSecret() },
        history = history.map { it.toExportSecret() },
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun VaultSecret.toExportSecret(): ExportSecret = ExportSecret(
        id = id,
        kind = kind.name,
        name = name,
        mimeType = mimeType,
        size = size,
        updatedAt = updatedAt,
        bytes = b64(bytes)
    )

    private fun ExportRecord.toVaultRecord(vaultKey: ByteArray): VaultRecord = VaultRecord(
        id = id,
        title = title,
        login = login,
        url = url,
        notes = notes,
        currentSecret = currentSecret?.toVaultSecret(vaultKey),
        attachments = attachments.map { it.toVaultSecret(vaultKey) },
        history = history.map { it.toVaultSecret(vaultKey) },
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ExportSecret.toVaultSecret(vaultKey: ByteArray): VaultSecret {
        val decodedBytes = unb64(bytes)
        return VaultSecret(
            id = id,
            kind = SecretKind.valueOf(kind),
            name = name,
            mimeType = mimeType,
            contentHash = contentHash(vaultKey, decodedBytes),
            size = size,
            updatedAt = updatedAt,
            bytes = decodedBytes
        )
    }

    private enum class Role(val value: String) {
        CURRENT("CURRENT"),
        HISTORY("HISTORY"),
        ATTACHMENT("ATTACHMENT")
    }

    private companion object {
        const val EXPORT_V2_KEY_CONTEXT = "dayvault-export-v2"
        const val EXPORT_V2_AAD = "dayvault-export-v2"
        val encoder: Base64.Encoder = Base64.getEncoder()
        val decoder: Base64.Decoder = Base64.getDecoder()
        val json: Json = Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }
    }
}

@Serializable
private data class ExportEnvelope(
    val version: Int,
    val hint: String = "",
    val salt: String,
    val nonce: String,
    val ciphertext: String
)

@Serializable
private data class ExportPayload(
    val sourceAccountName: String = "",
    val records: List<ExportRecord>,
    val exportedAt: Long
)

@Serializable
private data class ExportRecord(
    val id: String,
    val title: String,
    val login: String,
    val url: String,
    val notes: String,
    val currentSecret: ExportSecret?,
    val attachments: List<ExportSecret>,
    val history: List<ExportSecret>,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
private data class ExportSecret(
    val id: String,
    val kind: String,
    val name: String,
    val mimeType: String,
    val size: Long,
    val updatedAt: Long,
    val bytes: String
)
