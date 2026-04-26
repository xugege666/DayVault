package com.dayvault.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.dayvault.repository.VaultRepository
import com.dayvault.repository.VaultSession
import kotlinx.coroutines.launch

@Composable
fun LoginRoot(
    repository: VaultRepository,
    onLoggedIn: (VaultSession) -> Unit
) {
    val scope = rememberCoroutineScope()
    var registerMode by remember { mutableStateOf(false) }
    var accountName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberLogin by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (registerMode) "注册本地账号" else "登录 DayVault",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = accountName,
            onValueChange = { accountName = it },
            label = { Text("账号") },
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = password,
            onValueChange = { password = it },
            label = { Text("密码") },
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = rememberLogin, onCheckedChange = { rememberLogin = it })
            Text("记住密码，下次自动进入")
        }
        message?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    message = null
                    runCatching {
                        if (registerMode) {
                            repository.register(accountName, password.toCharArray(), rememberLogin)
                        } else {
                            repository.login(accountName, password.toCharArray(), rememberLogin)
                        }
                    }.onSuccess(onLoggedIn).onFailure { message = it.message ?: "操作失败" }
                }
            }
        ) {
            Text(if (registerMode) "注册并进入" else "登录")
        }
        TextButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                registerMode = !registerMode
                message = null
            }
        ) {
            Text(if (registerMode) "已有账号，去登录" else "没有账号，创建本地账号")
        }
    }
}
