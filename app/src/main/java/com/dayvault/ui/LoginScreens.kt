package com.dayvault.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dayvault.domain.PasswordPolicy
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DayVaultColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DayVaultLayout.ScreenPadding, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DayVaultSoftBand {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandMark()
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DayVault",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "本地加密密码保险库",
                            color = Color.White.copy(alpha = 0.76f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayVaultPill(
                        text = "离线保存",
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White
                    )
                    DayVaultPill(
                        text = "AES-256",
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White
                    )
                }
            }

            DayVaultCard(
                tonalElevation = 2.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)
            ) {
                DayVaultSectionTitle(
                    title = if (registerMode) "创建本地账号" else "登录保险库",
                    subtitle = if (registerMode) {
                        "账号和密码只用于解锁本机加密数据。"
                    } else {
                        "输入本地账号密码，继续查看已保存内容。"
                    }
                )
                AuthInput(
                    value = accountName,
                    onValueChange = { accountName = it },
                    label = "账号",
                    icon = Icons.Filled.Person
                )
                AuthInput(
                    value = password,
                    onValueChange = { password = PasswordPolicy.filterForInput(it) },
                    label = "密码",
                    icon = Icons.Filled.Key,
                    isPassword = true
                )
                RememberLoginRow(
                    checked = rememberLogin,
                    onCheckedChange = { rememberLogin = it }
                )
                message?.let {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = DayVaultLayout.ControlShape,
                        color = DayVaultColors.DangerSoft
                    ) {
                        Text(
                            modifier = Modifier.padding(12.dp),
                            text = it,
                            color = DayVaultColors.Danger,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = DayVaultLayout.ControlShape,
                            ambientColor = DayVaultColors.Primary.copy(alpha = 0.18f)
                        ),
                    shape = DayVaultLayout.ControlShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DayVaultColors.Primary,
                        contentColor = Color.White
                    ),
                    onClick = {
                        scope.launch {
                            message = null
                            runCatching {
                                if (registerMode) {
                                    repository.register(accountName, password.toCharArray(), rememberLogin)
                                } else {
                                    repository.login(accountName, password.toCharArray(), rememberLogin)
                                }
                            }.onSuccess(onLoggedIn)
                                .onFailure { message = it.message ?: "操作失败" }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (registerMode) Icons.Filled.Lock else Icons.Filled.Security,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (registerMode) "注册并进入" else "解锁进入",
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        registerMode = !registerMode
                        message = null
                    }
                ) {
                    Text(
                        text = if (registerMode) "已有账号，去登录" else "没有账号，创建本地账号",
                        color = DayVaultColors.Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandMark() {
    Surface(
        modifier = Modifier.size(58.dp),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun RememberLoginRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DayVaultLayout.ControlShape,
        color = DayVaultColors.SurfaceSubtle,
        border = BorderStroke(1.dp, DayVaultColors.Outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = DayVaultColors.Primary,
                    uncheckedColor = DayVaultColors.Muted,
                    checkmarkColor = Color.White
                )
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "记住密码，下次自动进入",
                color = DayVaultColors.Ink,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun AuthInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DayVaultColors.Muted
            )
        },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        shape = DayVaultLayout.ControlShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = DayVaultColors.SurfaceSubtle,
            unfocusedContainerColor = DayVaultColors.SurfaceSubtle,
            focusedBorderColor = DayVaultColors.Primary,
            unfocusedBorderColor = DayVaultColors.Outline,
            cursorColor = DayVaultColors.Primary,
            focusedTextColor = DayVaultColors.Ink,
            unfocusedTextColor = DayVaultColors.Ink,
            focusedLabelColor = DayVaultColors.Primary,
            unfocusedLabelColor = DayVaultColors.Muted
        )
    )
}
