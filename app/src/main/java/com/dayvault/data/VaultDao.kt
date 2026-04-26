package com.dayvault.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface VaultDao {
    @Query("SELECT * FROM accounts ORDER BY name")
    suspend fun listAccounts(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE name = :name LIMIT 1")
    suspend fun accountByName(name: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun accountById(id: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: AccountEntity)

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :accountId")
    suspend fun deleteAccount(accountId: String)

    @Query("SELECT * FROM records WHERE accountId = :accountId ORDER BY updatedAt DESC")
    suspend fun recordsForAccount(accountId: String): List<RecordEntity>

    @Query("SELECT * FROM records WHERE id = :recordId LIMIT 1")
    suspend fun recordById(recordId: String): RecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: RecordEntity)

    @Query("DELETE FROM records WHERE id = :recordId")
    suspend fun deleteRecord(recordId: String)

    @Query("DELETE FROM records WHERE accountId = :accountId")
    suspend fun deleteRecordsForAccount(accountId: String)

    @Query("SELECT * FROM secrets WHERE recordId = :recordId ORDER BY updatedAt DESC")
    suspend fun secretsForRecord(recordId: String): List<SecretEntity>

    @Query("SELECT * FROM secrets WHERE accountId = :accountId")
    suspend fun secretsForAccount(accountId: String): List<SecretEntity>

    @Query("SELECT * FROM secrets WHERE id = :secretId LIMIT 1")
    suspend fun secretById(secretId: String): SecretEntity?

    @Query("SELECT * FROM secrets WHERE recordId = :recordId AND role = 'CURRENT' LIMIT 1")
    suspend fun currentSecret(recordId: String): SecretEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecret(secret: SecretEntity)

    @Query("UPDATE secrets SET role = 'HISTORY', updatedAt = :updatedAt WHERE id = :secretId")
    suspend fun markSecretAsHistory(secretId: String, updatedAt: Long)

    @Query("DELETE FROM secrets WHERE id = :secretId")
    suspend fun deleteSecret(secretId: String)

    @Query("DELETE FROM secrets WHERE recordId = :recordId")
    suspend fun deleteSecretsForRecord(recordId: String)

    @Query("DELETE FROM secrets WHERE accountId = :accountId")
    suspend fun deleteSecretsForAccount(accountId: String)

    @Transaction
    suspend fun deleteRecordWithSecrets(recordId: String) {
        deleteSecretsForRecord(recordId)
        deleteRecord(recordId)
    }

    @Transaction
    suspend fun deleteAccountVault(accountId: String) {
        deleteSecretsForAccount(accountId)
        deleteRecordsForAccount(accountId)
        deleteAccount(accountId)
    }
}
