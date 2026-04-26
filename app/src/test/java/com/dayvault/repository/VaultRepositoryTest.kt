package com.dayvault.repository

import com.dayvault.crypto.CryptoEngine
import com.dayvault.crypto.RememberedLoginStore
import com.dayvault.data.AccountEntity
import com.dayvault.data.RecordEntity
import com.dayvault.data.SecretEntity
import com.dayvault.data.VaultDao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class VaultRepositoryTest {
    @Test
    fun loginSucceedsWhenRememberedLoginSaveFails() = runTest {
        val dao = FakeVaultDao()
        val repository = VaultRepository(
            context = null,
            dao = dao,
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )
        repository.register("admin", "12345".toCharArray(), remember = false)

        val session = repository.login("admin", "12345".toCharArray(), remember = true)

        assertEquals("admin", session.accountName)
    }

    @Test
    fun loginWithWrongPasswordReturnsFriendlyAuthError() = runTest {
        val dao = FakeVaultDao()
        val repository = VaultRepository(
            context = null,
            dao = dao,
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )
        repository.register("admin", "correct".toCharArray(), remember = false)

        val error = try {
            repository.login("admin", "wrong".toCharArray(), remember = false)
            fail("Expected wrong password to fail")
            return@runTest
        } catch (error: IllegalArgumentException) {
            error
        }

        assertEquals("账号或密码错误", error.message)
    }

    @Test
    fun loginWithEmptyPasswordReturnsFriendlyValidationError() = runTest {
        val dao = FakeVaultDao()
        val repository = VaultRepository(
            context = null,
            dao = dao,
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )
        repository.register("admin", "correct".toCharArray(), remember = false)

        val error = try {
            repository.login("admin", charArrayOf(), remember = false)
            fail("Expected empty password to fail")
            return@runTest
        } catch (error: IllegalArgumentException) {
            error
        }

        assertEquals("密码不能为空", error.message)
    }

    @Test
    fun registerWithTooLongPasswordReturnsFriendlyValidationError() = runTest {
        val repository = VaultRepository(
            context = null,
            dao = FakeVaultDao(),
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )

        val error = try {
            repository.register("admin", "abcdefghijklmn".toCharArray(), remember = false)
            fail("Expected long password to fail")
            return@runTest
        } catch (error: IllegalArgumentException) {
            error
        }

        assertEquals("密码不能超过13位", error.message)
    }

    @Test
    fun loginWithNonEnglishPasswordCharactersReturnsFriendlyValidationError() = runTest {
        val dao = FakeVaultDao()
        val repository = VaultRepository(
            context = null,
            dao = dao,
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )
        repository.register("admin", "correct".toCharArray(), remember = false)

        val error = try {
            repository.login("admin", "中文".toCharArray(), remember = false)
            fail("Expected non-English password to fail")
            return@runTest
        } catch (error: IllegalArgumentException) {
            error
        }

        assertEquals("密码只能使用英文、数字和英文符号", error.message)
    }

    @Test
    fun exportUsesIndependentExportPasswordAndStoresHint() = runTest {
        val sourceRepository = VaultRepository(
            context = null,
            dao = FakeVaultDao(),
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )
        val targetRepository = VaultRepository(
            context = null,
            dao = FakeVaultDao(),
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )
        val sourceSession = sourceRepository.register("source", "Login!1".toCharArray(), remember = false)
        val targetSession = targetRepository.register("target", "Target!1".toCharArray(), remember = false)

        val exported = sourceRepository.exportVault(
            session = sourceSession,
            exportPassword = "Export!1".toCharArray(),
            hint = "work key"
        )
        val importedSession = targetRepository.importVault(
            session = targetSession,
            exportPassword = "Export!1".toCharArray(),
            envelopeBytes = exported
        )

        assertEquals("work key", targetRepository.exportHint(exported))
        assertEquals("target", importedSession.accountName)
    }

    @Test
    fun importWithWrongExportPasswordReturnsFriendlyValidationError() = runTest {
        val sourceRepository = VaultRepository(
            context = null,
            dao = FakeVaultDao(),
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )
        val targetRepository = VaultRepository(
            context = null,
            dao = FakeVaultDao(),
            crypto = CryptoEngine(),
            rememberedLogin = FailingRememberedLoginStore()
        )
        val sourceSession = sourceRepository.register("source", "Login!1".toCharArray(), remember = false)
        val targetSession = targetRepository.register("target", "Target!1".toCharArray(), remember = false)
        val exported = sourceRepository.exportVault(
            session = sourceSession,
            exportPassword = "Export!1".toCharArray(),
            hint = ""
        )

        val error = try {
            targetRepository.importVault(
                session = targetSession,
                exportPassword = "Wrong!1".toCharArray(),
                envelopeBytes = exported
            )
            fail("Expected wrong export password to fail")
            return@runTest
        } catch (error: IllegalArgumentException) {
            error
        }

        assertEquals("导入密码错误", error.message)
    }
}

private class FailingRememberedLoginStore : RememberedLoginStore {
    override suspend fun save(accountName: String, vaultKey: ByteArray) {
        throw IllegalStateException("User not authenticated")
    }

    override suspend fun load() = null

    override suspend fun clear() = Unit
}

private class FakeVaultDao : VaultDao {
    private val accounts = linkedMapOf<String, AccountEntity>()

    override suspend fun listAccounts(): List<AccountEntity> = accounts.values.toList()

    override suspend fun accountByName(name: String): AccountEntity? = accounts.values.firstOrNull { it.name == name }

    override suspend fun accountById(id: String): AccountEntity? = accounts[id]

    override suspend fun insertAccount(account: AccountEntity) {
        require(accounts.values.none { it.name == account.name }) { "duplicate" }
        accounts[account.id] = account
    }

    override suspend fun updateAccount(account: AccountEntity) {
        accounts[account.id] = account
    }

    override suspend fun deleteAccount(accountId: String) {
        accounts.remove(accountId)
    }

    override suspend fun recordsForAccount(accountId: String): List<RecordEntity> = emptyList()

    override suspend fun recordById(recordId: String): RecordEntity? = null

    override suspend fun upsertRecord(record: RecordEntity) = Unit

    override suspend fun deleteRecord(recordId: String) = Unit

    override suspend fun deleteRecordsForAccount(accountId: String) = Unit

    override suspend fun secretsForRecord(recordId: String): List<SecretEntity> = emptyList()

    override suspend fun secretsForAccount(accountId: String): List<SecretEntity> = emptyList()

    override suspend fun secretById(secretId: String): SecretEntity? = null

    override suspend fun currentSecret(recordId: String): SecretEntity? = null

    override suspend fun upsertSecret(secret: SecretEntity) = Unit

    override suspend fun markSecretAsHistory(secretId: String, updatedAt: Long) = Unit

    override suspend fun deleteSecret(secretId: String) = Unit

    override suspend fun deleteSecretsForRecord(recordId: String) = Unit

    override suspend fun deleteSecretsForAccount(accountId: String) = Unit
}
