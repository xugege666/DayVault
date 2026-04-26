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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            .background(AuthBackground)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandMark()
            Spacer(Modifier.height(18.dp))
            Text(
                text = if (registerMode) "创建本地账号" else "登录 DayVault",
                color = Ink,
                fontSize = 31.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(34.dp))
            AuthInput(
                value = accountName,
                onValueChange = { accountName = it },
                label = "账号"
            )
            Spacer(Modifier.height(14.dp))
            AuthInput(
                value = password,
                onValueChange = { password = it },
                label = "密码",
                isPassword = true
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = rememberLogin,
                    onCheckedChange = { rememberLogin = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = Accent,
                        uncheckedColor = Muted,
                        checkmarkColor = Color.White
                    )
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "记住密码，下次自动进入",
                    color = Ink,
                    fontSize = 18.sp,
                    lineHeight = 24.sp
                )
            }
            message?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = it,
                    color = ErrorRed,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(24.dp))
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .shadow(18.dp, RoundedCornerShape(32.dp), ambientColor = Accent.copy(alpha = 0.24f)),
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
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
                Text(
                    text = if (registerMode) "注册" else "登录",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(18.dp))
            TextButton(
                onClick = {
                    registerMode = !registerMode
                    message = null
                }
            ) {
                Text(
                    text = if (registerMode) "已有账号，去登录" else "没有账号，创建本地账号",
                    color = Accent,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun BrandMark() {
    Surface(
        modifier = Modifier.size(58.dp),
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f)),
        shadowElevation = 10.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Accent, Color(0xFF4B74E6))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "D",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp
            )
        }
    }
}

@Composable
private fun AuthInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp),
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = label,
                color = Muted,
                fontSize = 16.sp
            )
        },
        singleLine = !isPassword,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Field,
            unfocusedContainerColor = Field,
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            cursorColor = Accent,
            focusedTextColor = Ink,
            unfocusedTextColor = Ink
        )
    )
}

private val AuthBackground = Color(0xFFEFF3F6)
private val Field = Color(0xFFF8FAFC)
private val Ink = Color(0xFF1B2027)
private val Muted = Color(0xFF7E8791)
private val Accent = Color(0xFF4D70E8)
private val ErrorRed = Color(0xFFC43B2F)
