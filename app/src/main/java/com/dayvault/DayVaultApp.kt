package com.dayvault

import android.content.Context
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.room.Room
import com.dayvault.crypto.CryptoEngine
import com.dayvault.crypto.KeystoreRememberedLogin
import com.dayvault.data.VaultDatabase
import com.dayvault.repository.VaultRepository
import com.dayvault.repository.VaultSession
import com.dayvault.ui.LoginRoot
import com.dayvault.ui.VaultRoot
import kotlinx.coroutines.launch

@Composable
fun DayVaultApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { createRepository(context.applicationContext) }
    var session by remember { mutableStateOf<VaultSession?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(repository) {
        session = repository.tryRememberedLogin()
        loading = false
    }

    Surface {
        when {
            loading -> CircularProgressIndicator()
            session == null -> LoginRoot(
                repository = repository,
                onLoggedIn = { session = it }
            )
            else -> VaultRoot(
                repository = repository,
                session = session!!,
                onSessionChanged = { session = it },
                onLogout = {
                    scope.launch {
                        repository.clearActiveSession()
                        session = null
                    }
                }
            )
        }
    }
}

private fun createRepository(context: Context): VaultRepository {
    val database = Room.databaseBuilder(
        context,
        VaultDatabase::class.java,
        "dayvault.db"
    ).fallbackToDestructiveMigration().build()
    return VaultRepository(
        context = context,
        dao = database.vaultDao(),
        crypto = CryptoEngine(),
        rememberedLogin = KeystoreRememberedLogin(context)
    )
}
