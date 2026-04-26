@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.dayvault.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dayvault.domain.SecretKind
import com.dayvault.repository.RecordDetail
import com.dayvault.repository.RecordInput
import com.dayvault.repository.RecordSummary
import com.dayvault.repository.SecretInput
import com.dayvault.repository.SecretView
import com.dayvault.repository.VaultRepository
import com.dayvault.repository.VaultSession
import kotlinx.coroutines.launch

private sealed interface Screen {
    data object List : Screen
    data class Detail(val recordId: String?) : Screen
    data object Settings : Screen
}

@Composable
fun VaultRoot(
    repository: VaultRepository,
    session: VaultSession,
    onSessionChanged: (VaultSession?) -> Unit,
    onLogout: () -> Unit
) {
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    var refresh by remember { mutableIntStateOf(0) }

    when (val current = screen) {
        Screen.List -> VaultListScreen(
            repository = repository,
            session = session,
            refresh = refresh,
            onOpenRecord = { screen = Screen.Detail(it) },
            onAddRecord = { screen = Screen.Detail(null) },
            onSettings = { screen = Screen.Settings }
        )
        is Screen.Detail -> RecordDetailScreen(
            repository = repository,
            session = session,
            recordId = current.recordId,
            onBack = {
                refresh++
                screen = Screen.List
            }
        )
        Screen.Settings -> SettingsScreen(
            repository = repository,
            session = session,
            onBack = {
                refresh++
                screen = Screen.List
            },
            onSessionChanged = onSessionChanged,
            onLogout = onLogout
        )
    }
}

@Composable
private fun VaultListScreen(
    repository: VaultRepository,
    session: VaultSession,
    refresh: Int,
    onOpenRecord: (String) -> Unit,
    onAddRecord: () -> Unit,
    onSettings: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var records by remember { mutableStateOf<List<RecordSummary>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(session.accountId, refresh) {
        runCatching { repository.listRecordSummaries(session) }
            .onSuccess { records = it }
            .onFailure { message = it.message }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("DayVault - ${session.accountName}") },
                actions = {
                    TextButton(onClick = onSettings) { Text("设置") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Button(modifier = Modifier.fillMaxWidth(), onClick = onAddRecord) {
                Text("新增记录")
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(12.dp))
            if (records.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无记录")
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(records, key = { it.id }) { record ->
                        RecordRow(record = record, onClick = { onOpenRecord(record.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordRow(record: RecordSummary, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(record.title.ifBlank { "未命名记录" }, style = MaterialTheme.typography.titleMedium)
        Text(record.login, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(record.url, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.secondary)
        record.currentSecret?.let { secret ->
            Spacer(Modifier.height(8.dp))
            SecretPreview(secret = secret, compact = true)
        }
    }
}

@Composable
private fun RecordDetailScreen(
    repository: VaultRepository,
    session: VaultSession,
    recordId: String?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<RecordDetail?>(null) }
    var title by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var textSecret by remember { mutableStateOf("") }
    var currentSecretInput by remember { mutableStateOf<SecretInput?>(null) }
    var secretKind by remember { mutableStateOf(SecretKind.TEXT) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<(() -> Unit)?>(null) }

    val currentFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { currentSecretInput = context.secretInputFromUri(it) }
    }
    val attachmentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            scope.launch {
                runCatching {
                    val savedRecordId = recordId ?: repository.saveRecord(
                        session,
                        RecordInput(
                            title = title,
                            login = login,
                            url = url,
                            notes = notes,
                            currentSecret = null
                        )
                    )
                    repository.addAttachment(session, savedRecordId, context.secretInputFromUri(it))
                }.onSuccess {
                    message = "附件已保存"
                }.onFailure {
                    message = it.message
                }
            }
        }
    }

    LaunchedEffect(recordId) {
        if (recordId != null) {
            runCatching { repository.recordDetail(session, recordId) }
                .onSuccess {
                    detail = it
                    title = it.title
                    login = it.login
                    url = it.url
                    notes = it.notes
                }
                .onFailure { message = it.message }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (recordId == null) "新增记录" else "记录详情") },
                navigationIcon = { TextButton(onClick = onBack) { Text("返回") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = title,
                onValueChange = { title = it },
                label = { Text("标题") }
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = login,
                onValueChange = { login = it },
                label = { Text("账号") }
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = url,
                onValueChange = { url = it },
                label = { Text("网址") }
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = notes,
                onValueChange = { notes = it },
                label = { Text("备注") },
                minLines = 2
            )

            Text("当前密码内容", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = secretKind == SecretKind.TEXT, onClick = { secretKind = SecretKind.TEXT })
                Text("文本")
                RadioButton(selected = secretKind != SecretKind.TEXT, onClick = { secretKind = SecretKind.FILE })
                Text("文件/图片")
            }
            if (secretKind == SecretKind.TEXT) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = textSecret,
                    onValueChange = { textSecret = it },
                    label = { Text("文本密码，格式不限") },
                    minLines = 3
                )
            } else {
                ElevatedButton(onClick = { currentFileLauncher.launch("*/*") }) {
                    Text(currentSecretInput?.name ?: "选择文件或图片作为当前密码")
                }
            }

            detail?.currentSecret?.let {
                Divider()
                Text("当前已保存内容", style = MaterialTheme.typography.titleMedium)
                SecretPreview(secret = it, compact = false)
                TextButton(onClick = {
                    confirmDelete = {
                        scope.launch {
                            repository.deleteSecret(it.id)
                            onBack()
                        }
                    }
                }) { Text("删除当前内容") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    scope.launch {
                        val secretInput = when {
                            secretKind == SecretKind.TEXT && textSecret.isNotEmpty() -> SecretInput(
                                kind = SecretKind.TEXT,
                                name = "文本密码",
                                mimeType = "text/plain",
                                bytes = textSecret.toByteArray()
                            )
                            secretKind != SecretKind.TEXT -> currentSecretInput
                            else -> null
                        }
                        runCatching {
                            repository.saveRecord(
                                session,
                                RecordInput(recordId, title, login, url, notes, secretInput)
                            )
                        }.onSuccess { onBack() }
                            .onFailure { message = it.message }
                    }
                }) { Text("保存") }
                Button(onClick = { attachmentLauncher.launch("*/*") }) { Text("添加附件") }
            }

            detail?.attachments?.takeIf { it.isNotEmpty() }?.let { attachments ->
                Divider()
                Text("附件", style = MaterialTheme.typography.titleMedium)
                attachments.forEach { secret ->
                    SecretPreview(secret = secret, compact = false)
                    TextButton(onClick = { confirmDelete = { scope.launch { repository.deleteSecret(secret.id); onBack() } } }) {
                        Text("删除附件")
                    }
                }
            }

            detail?.history?.takeIf { it.isNotEmpty() }?.let { history ->
                Divider()
                Text("旧密码/旧文件", style = MaterialTheme.typography.titleMedium)
                history.forEach { secret ->
                    SecretPreview(secret = secret, compact = false)
                    TextButton(onClick = { confirmDelete = { scope.launch { repository.deleteSecret(secret.id); onBack() } } }) {
                        Text("删除旧内容")
                    }
                }
            }

            if (recordId != null) {
                Divider()
                TextButton(onClick = {
                    confirmDelete = {
                        scope.launch {
                            repository.deleteRecord(recordId)
                            onBack()
                        }
                    }
                }) { Text("删除整条记录") }
            }

            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }

    confirmDelete?.let { action ->
        ConfirmDeleteDialog(
            text = "删除后不可恢复，是否确认删除？",
            onDismiss = { confirmDelete = null },
            onConfirm = {
                confirmDelete = null
                action()
            }
        )
    }
}

@Composable
private fun SettingsScreen(
    repository: VaultRepository,
    session: VaultSession,
    onBack: () -> Unit,
    onSessionChanged: (VaultSession?) -> Unit,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var accounts by remember { mutableStateOf<List<String>>(emptyList()) }
    var exportPassword by remember { mutableStateOf("") }
    var importAccount by remember { mutableStateOf("") }
    var importPassword by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let {
            scope.launch {
                runCatching { repository.writeExportToUri(session, session.accountName, exportPassword.toCharArray(), it) }
                    .onSuccess { message = "已导出加密文件" }
                    .onFailure { message = it.message }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            scope.launch {
                runCatching { repository.importVault(importAccount, importPassword.toCharArray(), it) }
                    .onSuccess {
                        onSessionChanged(it)
                        message = "导入并合并完成"
                    }
                    .onFailure { message = it.message }
            }
        }
    }

    LaunchedEffect(Unit) {
        accounts = repository.listAccounts()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = { TextButton(onClick = onBack) { Text("返回") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("当前账号：${session.accountName}", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onLogout) { Text("切换账号/退出登录") }
            Button(onClick = {
                scope.launch {
                    repository.clearRememberedLogin()
                    message = "已清除记住密码"
                }
            }) { Text("清除记住密码") }

            Divider()
            Text("本地账号", style = MaterialTheme.typography.titleMedium)
            accounts.forEach { account ->
                Text(account)
            }

            Divider()
            Text("加密导出", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = exportPassword,
                onValueChange = { exportPassword = it },
                label = { Text("输入当前账号密码") },
                visualTransformation = PasswordVisualTransformation()
            )
            Button(onClick = { exportLauncher.launch("${session.accountName}.dayvault") }) {
                Text("导出 .dayvault")
            }

            Divider()
            Text("加密导入", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = importAccount,
                onValueChange = { importAccount = it },
                label = { Text("导入账号") }
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = importPassword,
                onValueChange = { importPassword = it },
                label = { Text("导入密码") },
                visualTransformation = PasswordVisualTransformation()
            )
            Button(onClick = { importLauncher.launch(arrayOf("application/octet-stream", "application/json", "*/*")) }) {
                Text("选择 .dayvault 并导入")
            }

            Divider()
            TextButton(onClick = { confirmDeleteAccount = true }) {
                Text("删除当前账号及全部数据")
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }

    if (confirmDeleteAccount) {
        ConfirmDeleteDialog(
            text = "将永久删除当前账号、全部记录、附件和记住密码状态，是否确认？",
            onDismiss = { confirmDeleteAccount = false },
            onConfirm = {
                confirmDeleteAccount = false
                scope.launch {
                    repository.deleteAccount(session)
                    onSessionChanged(null)
                }
            }
        )
    }
}

@Composable
private fun SecretPreview(secret: SecretView, compact: Boolean) {
    var revealed by remember(secret.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("${secret.name} · ${secret.mimeType} · ${secret.size} bytes")
        if (secret.kind == SecretKind.IMAGE || secret.mimeType.startsWith("image/")) {
            val bitmap = remember(secret.id, secret.bytes) {
                BitmapFactory.decodeByteArray(secret.bytes, 0, secret.bytes.size)
            }
            bitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = secret.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 160.dp else 280.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } ?: Text("图片无法预览")
        } else if (secret.kind == SecretKind.TEXT) {
            if (revealed && !compact) {
                Text(secret.bytes.decodeToString())
            } else {
                Text("文本密码已隐藏")
            }
            if (!compact) {
                TextButton(onClick = { revealed = !revealed }) {
                    Text(if (revealed) "隐藏文本" else "查看文本")
                }
            }
        } else {
            Text("文件内容已加密保存")
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    text: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("确认删除") },
        text = { Text(text) },
        confirmButton = { Button(onClick = onConfirm) { Text("删除") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

private fun Context.secretInputFromUri(uri: Uri): SecretInput {
    val resolver = contentResolver
    val mimeType = resolver.getType(uri) ?: "application/octet-stream"
    val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
    } ?: uri.lastPathSegment ?: "file"
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
    require(bytes.size <= MAX_SECRET_BYTES) { "文件过大，当前版本限制为 50MB" }
    return SecretInput(
        kind = if (mimeType.startsWith("image/")) SecretKind.IMAGE else SecretKind.FILE,
        name = name,
        mimeType = mimeType,
        bytes = bytes
    )
}

private const val MAX_SECRET_BYTES = 50 * 1024 * 1024
