@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.dayvault.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image as ImageIcon
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.dayvault.domain.PasswordPolicy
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
    var records by remember { mutableStateOf<List<RecordSummary>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(session.accountId, refresh) {
        runCatching { repository.listRecordSummaries(session) }
            .onSuccess { records = it }
            .onFailure { message = it.message }
    }

    Scaffold(
        containerColor = VaultBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "DayVault",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp,
                            color = VaultInk
                        )
                        Text(
                            text = "本地加密保险库",
                            fontSize = 12.sp,
                            color = VaultMuted
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "设置",
                            tint = VaultAccent
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VaultBackground,
                    titleContentColor = VaultInk,
                    actionIconContentColor = VaultAccent
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                containerColor = VaultAccent,
                contentColor = Color.White,
                onClick = onAddRecord
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "新增记录")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                VaultHeroCard(
                    accountName = session.accountName,
                    recordCount = records.size
                )
            }
            message?.let {
                item {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
            item {
                VaultStatsRow(recordCount = records.size)
            }
            if (records.isEmpty()) {
                item {
                    VaultEmptyState(onAddRecord = onAddRecord)
                }
            } else {
                item {
                    Text(
                        text = "全部记录",
                        color = VaultInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                items(records, key = { it.id }) { record ->
                    RecordRow(record = record, onClick = { onOpenRecord(record.id) })
                }
                item {
                    Spacer(Modifier.height(72.dp))
                }
            }
        }
    }
}

@Composable
private fun RecordRow(record: RecordSummary, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, Color(0xFFE5EBF0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecretKindBadge(record.currentSecret)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.title.ifBlank { "未命名记录" },
                    color = VaultInk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = record.login.ifBlank { "未填写账号" },
                    color = VaultMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.url.isNotBlank()) {
                    Text(
                        text = record.url,
                        color = VaultAccent,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.widthIn(min = 76.dp, max = 96.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "保存时间",
                    color = VaultMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatSavedTime(record.updatedAt),
                    color = VaultInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = VaultMuted
            )
        }
    }
}

@Composable
private fun VaultHeroCard(
    accountName: String,
    recordCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DayVaultHeroBrush)
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "本地保险库",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "账号 $accountName · 离线加密保存",
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "$recordCount",
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "条加密记录",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun VaultStatsRow(recordCount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VaultMiniStat(
            modifier = Modifier.weight(1f),
            title = "记录",
            value = recordCount.toString(),
            icon = Icons.Filled.Key
        )
        VaultMiniStat(
            modifier = Modifier.weight(1f),
            title = "存储",
            value = "本机",
            icon = Icons.Filled.Lock
        )
    }
}

@Composable
private fun VaultMiniStat(
    modifier: Modifier,
    title: String,
    value: String,
    icon: ImageVector
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, Color(0xFFE5EBF0))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = VaultAccentSoft
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VaultAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, color = VaultMuted, fontSize = 12.sp)
                Text(value, color = VaultInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VaultEmptyState(onAddRecord: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, Color(0xFFE5EBF0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.size(92.dp),
                    shape = CircleShape,
                    color = VaultAccentSoft
                ) {}
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = VaultAccent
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
            Spacer(Modifier.height(18.dp))
            Text(
                text = "还没有保存内容",
                color = VaultInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "新增一条记录后，文本、图片和文件都会在本机加密保存。",
                color = VaultMuted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onAddRecord,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("新增记录")
            }
        }
    }
}

@Composable
private fun SecretKindBadge(secret: SecretView?) {
    val (icon, tint, background) = when {
        secret == null -> Triple(Icons.Filled.Lock, VaultMuted, Color(0xFFF1F4F7))
        secret.kind == SecretKind.IMAGE || secret.mimeType.startsWith("image/") ->
            Triple(Icons.Filled.ImageIcon, Color(0xFF8B5CF6), Color(0xFFF1ECFF))
        secret.kind == SecretKind.FILE ->
            Triple(Icons.Filled.InsertDriveFile, Color(0xFF0F766E), Color(0xFFE7F7F4))
        else -> Triple(Icons.Filled.Description, VaultAccent, VaultAccentSoft)
    }
    Surface(
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = background
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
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
    var mode by remember(recordId) { mutableStateOf(initialRecordDetailMode(recordId)) }
    val isEditing = mode == RecordDetailMode.EDIT

    fun resetDraft(source: RecordDetail?) {
        title = source?.title.orEmpty()
        login = source?.login.orEmpty()
        url = source?.url.orEmpty()
        notes = source?.notes.orEmpty()
        textSecret = ""
        currentSecretInput = null
        secretKind = SecretKind.TEXT
        message = null
    }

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
        mode = initialRecordDetailMode(recordId)
        if (recordId != null) {
            runCatching { repository.recordDetail(session, recordId) }
                .onSuccess {
                    detail = it
                    resetDraft(it)
                }
                .onFailure { message = it.message }
        } else {
            detail = null
            resetDraft(null)
        }
    }

    Scaffold(
        containerColor = VaultBackground,
        topBar = {
            TopAppBar(
                title = { Text(if (recordId == null) "新增记录" else "记录详情") },
                navigationIcon = { TextButton(onClick = onBack) { Text("返回") } },
                actions = {
                    if (recordId != null) {
                        if (isEditing) {
                            TextButton(onClick = {
                                resetDraft(detail)
                                mode = RecordDetailMode.VIEW
                            }) {
                                Text("取消")
                            }
                        } else {
                            TextButton(onClick = { mode = RecordDetailMode.EDIT }) {
                                Text("编辑")
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VaultBackground,
                    titleContentColor = VaultInk,
                    navigationIconContentColor = VaultAccent,
                    actionIconContentColor = VaultAccent
                )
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
            if (!isEditing && recordId != null) {
                detail?.let { RecordDetailView(it) } ?: Text("加载中...")
            } else {
                DayVaultCard {
                    DayVaultSectionTitle("基础信息", "标题、账号、网址和备注都会加密保存")
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("标题") },
                        shape = DayVaultLayout.ControlShape
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = login,
                        onValueChange = { login = it },
                        label = { Text("账号") },
                        shape = DayVaultLayout.ControlShape
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("网址") },
                        shape = DayVaultLayout.ControlShape
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("备注") },
                        minLines = 2,
                        shape = DayVaultLayout.ControlShape
                    )
                }

                DayVaultCard {
                    DayVaultSectionTitle("当前密码内容", "可以保存文本、图片或任意文件")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = DayVaultLayout.ControlShape,
                        color = DayVaultColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, DayVaultColors.Outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = secretKind == SecretKind.TEXT, onClick = { secretKind = SecretKind.TEXT })
                            Text("文本", color = VaultInk)
                            Spacer(Modifier.width(12.dp))
                            RadioButton(selected = secretKind != SecretKind.TEXT, onClick = { secretKind = SecretKind.FILE })
                            Text("文件/图片", color = VaultInk)
                        }
                    }
                    if (secretKind == SecretKind.TEXT) {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = textSecret,
                            onValueChange = { textSecret = it },
                            label = { Text("文本密码，格式不限") },
                            minLines = 3,
                            shape = DayVaultLayout.ControlShape
                        )
                    } else {
                        ElevatedButton(
                            modifier = Modifier.fillMaxWidth(),
                            shape = DayVaultLayout.ControlShape,
                            onClick = { currentFileLauncher.launch("*/*") }
                        ) {
                            Text(currentSecretInput?.name ?: "选择文件或图片作为当前密码")
                        }
                    }
                }

                detail?.currentSecret?.let {
                    DayVaultCard {
                        DayVaultSectionTitle("当前已保存内容", "保存新内容后旧内容会进入历史")
                        SecretPreview(secret = it, compact = false)
                        TextButton(onClick = {
                            confirmDelete = {
                                scope.launch {
                                    repository.deleteSecret(it.id)
                                    onBack()
                                }
                            }
                        }) { Text("删除当前内容", color = DayVaultColors.Danger) }
                    }
                }

                DayVaultCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            modifier = Modifier.weight(1f),
                            shape = DayVaultLayout.ControlShape,
                            onClick = {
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
                            }
                        ) { Text("保存") }
                        Button(
                            modifier = Modifier.weight(1f),
                            shape = DayVaultLayout.ControlShape,
                            colors = ButtonDefaults.buttonColors(containerColor = DayVaultColors.Secondary),
                            onClick = { attachmentLauncher.launch("*/*") }
                        ) { Text("添加附件") }
                    }
                }

                detail?.attachments?.takeIf { it.isNotEmpty() }?.let { attachments ->
                    DayVaultCard {
                        DayVaultSectionTitle("附件", "图片附件可直接预览")
                        attachments.forEach { secret ->
                            SecretPreview(secret = secret, compact = false)
                            TextButton(onClick = { confirmDelete = { scope.launch { repository.deleteSecret(secret.id); onBack() } } }) {
                                Text("删除附件", color = DayVaultColors.Danger)
                            }
                        }
                    }
                }

                detail?.history?.takeIf { it.isNotEmpty() }?.let { history ->
                    DayVaultCard {
                        DayVaultSectionTitle("旧密码/旧文件", "保留替换前的历史内容")
                        history.forEach { secret ->
                            SecretPreview(secret = secret, compact = false)
                            TextButton(onClick = { confirmDelete = { scope.launch { repository.deleteSecret(secret.id); onBack() } } }) {
                                Text("删除旧内容", color = DayVaultColors.Danger)
                            }
                        }
                    }
                }

                if (recordId != null) {
                    DayVaultCard(
                        containerColor = DayVaultColors.DangerSoft,
                        borderColor = DayVaultColors.Danger.copy(alpha = 0.18f)
                    ) {
                        DayVaultSectionTitle("删除记录", "删除后不可恢复")
                        TextButton(onClick = {
                            confirmDelete = {
                                scope.launch {
                                    repository.deleteRecord(recordId)
                                    onBack()
                                }
                            }
                        }) { Text("删除整条记录", color = DayVaultColors.Danger) }
                    }
                }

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
private fun RecordDetailView(detail: RecordDetail) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DayVaultSoftBand {
            Text(
                text = detail.title.ifBlank { "未命名记录" },
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayVaultPill(
                    text = "当前记录",
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White
                )
                detail.currentSecret?.let {
                    DayVaultPill(
                        text = it.mimeType,
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White
                    )
                }
            }
        }
        DayVaultCard {
            DayVaultSectionTitle("记录信息", "账号、网址和备注在本机加密保存")
            DayVaultInfoRow(label = "账号", value = detail.login)
            DayVaultInfoRow(label = "网址", value = detail.url)
            DayVaultInfoRow(label = "备注", value = detail.notes)
        }
        DayVaultCard {
            DayVaultSectionTitle("当前密码内容", "图片可点开查看并缩放")
            detail.currentSecret?.let { SavedContentDisplay(it) } ?: Text(
                text = "暂无当前内容",
                color = VaultMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun DetailDisplayField(label: String, value: String) {
    if (value.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = VaultMuted, fontSize = 13.sp)
        Text(
            text = value,
            color = VaultInk,
            fontSize = 18.sp,
            lineHeight = 26.sp
        )
    }
}

@Composable
private fun SavedContentDisplay(secret: SecretView) {
    when {
        savedContentAction(secret) == SavedContentAction.OPEN_IMAGE_VIEWER ->
            SecretImagePreview(secret = secret, height = 280.dp, cornerRadius = 12.dp, failureColor = VaultMuted)
        secret.kind == SecretKind.TEXT -> {
            Text(
                text = secret.bytes.decodeToString(),
                color = VaultInk,
                fontSize = 20.sp,
                lineHeight = 28.sp
            )
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = secret.name.ifBlank { "已保存文件" },
                    color = VaultInk,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${secret.mimeType} · ${secret.size} bytes",
                    color = VaultMuted,
                    fontSize = 13.sp
                )
            }
        }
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
    var exportHint by remember { mutableStateOf("") }
    var importPassword by remember { mutableStateOf("") }
    var importEnvelopeBytes by remember { mutableStateOf<ByteArray?>(null) }
    var importFileHint by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let {
            scope.launch {
                runCatching { repository.writeExportToUri(session, exportPassword.toCharArray(), exportHint, it) }
                    .onSuccess { message = "已导出加密文件" }
                    .onFailure { message = it.message }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            scope.launch {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() }
                        ?: error("无法读取导入文件")
                    bytes to (repository.exportHint(bytes) ?: "未设置提示词")
                }
                    .onSuccess { (bytes, hint) ->
                        importEnvelopeBytes = bytes
                        importFileHint = hint
                        message = "已读取导入文件，请输入导出密码"
                    }
                    .onFailure { message = it.message }
            }
        }
    }

    LaunchedEffect(Unit) {
        accounts = repository.listAccounts()
    }

    Scaffold(
        containerColor = VaultBackground,
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = { TextButton(onClick = onBack) { Text("返回") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VaultBackground,
                    titleContentColor = VaultInk,
                    navigationIconContentColor = VaultAccent
                )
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
            DayVaultSoftBand {
                Text(
                    text = "设置中心",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "当前账号：${session.accountName}",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            DayVaultCard {
                DayVaultSectionTitle("账号", "切换账号或清除本机自动登录状态")
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    shape = DayVaultLayout.ControlShape,
                    colors = ButtonDefaults.buttonColors(containerColor = DayVaultColors.Primary),
                    onClick = onLogout
                ) {
                    Text("切换账号 / 退出登录")
                }
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    shape = DayVaultLayout.ControlShape,
                    colors = ButtonDefaults.buttonColors(containerColor = DayVaultColors.Secondary),
                    onClick = {
                        scope.launch {
                            repository.clearRememberedLogin()
                            message = "已清除记住密码"
                        }
                    }
                ) {
                    Text("清除记住密码")
                }
            }

            DayVaultCard {
                DayVaultSectionTitle("本地账号", "仅显示当前设备上的保险库账号")
                if (accounts.isEmpty()) {
                    Text("暂无本地账号", color = VaultMuted)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        accounts.forEach { account ->
                            DayVaultPill(
                                text = account,
                                containerColor = DayVaultColors.PrimarySoft,
                                contentColor = DayVaultColors.Primary
                            )
                        }
                    }
                }
            }

            DayVaultCard {
                DayVaultSectionTitle("加密导出", "设置独立导出密码，可填写密码提示词")
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = exportPassword,
                    onValueChange = { exportPassword = PasswordPolicy.filterForInput(it) },
                    label = { Text("导出密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = DayVaultLayout.ControlShape
                )
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = exportHint,
                    onValueChange = { exportHint = it },
                    label = { Text("提示词（可选）") },
                    singleLine = true,
                    shape = DayVaultLayout.ControlShape
                )
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    shape = DayVaultLayout.ControlShape,
                    onClick = { exportLauncher.launch("${session.accountName}.dayvault") }
                ) {
                    Text("导出 .dayvault")
                }
            }

            DayVaultCard {
                DayVaultSectionTitle("加密导入", "选择文件后显示提示词，验证导出密码即可合并")
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    shape = DayVaultLayout.ControlShape,
                    onClick = { importLauncher.launch(arrayOf("application/octet-stream", "application/json", "*/*")) }
                ) {
                    Text("选择 .dayvault")
                }
                importFileHint?.let {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = DayVaultLayout.ControlShape,
                        color = DayVaultColors.PrimarySoft
                    ) {
                        Text(
                            modifier = Modifier.padding(12.dp),
                            text = "提示词：$it",
                            color = DayVaultColors.Primary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = importPassword,
                    onValueChange = { importPassword = PasswordPolicy.filterForInput(it) },
                    label = { Text("导入密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = DayVaultLayout.ControlShape
                )
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    shape = DayVaultLayout.ControlShape,
                    onClick = {
                        val envelopeBytes = importEnvelopeBytes
                        if (envelopeBytes == null) {
                            message = "请先选择导入文件"
                            return@Button
                        }
                        scope.launch {
                            runCatching { repository.importVault(session, importPassword.toCharArray(), envelopeBytes) }
                                .onSuccess {
                                    onSessionChanged(it)
                                    message = "导入并合并完成"
                                }
                                .onFailure { message = it.message }
                        }
                    }
                ) {
                    Text("验证并导入")
                }
            }

            DayVaultCard(
                containerColor = DayVaultColors.DangerSoft,
                borderColor = DayVaultColors.Danger.copy(alpha = 0.18f)
            ) {
                DayVaultSectionTitle("危险操作", "删除后无法恢复")
                TextButton(onClick = { confirmDeleteAccount = true }) {
                    Text("删除当前账号及全部数据", color = DayVaultColors.Danger)
                }
            }
            message?.let {
                DayVaultCard(containerColor = DayVaultColors.SurfaceSubtle) {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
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
private fun SecretImagePreview(
    secret: SecretView,
    height: Dp,
    cornerRadius: Dp,
    failureColor: Color = VaultMuted
) {
    var viewingImage by remember(secret.id) { mutableStateOf(false) }
    val bitmap = remember(secret.id, secret.bytes) {
        BitmapFactory.decodeByteArray(secret.bytes, 0, secret.bytes.size)
    }
    val imageBitmap = bitmap?.let { remember(it) { it.asImageBitmap() } }

    if (imageBitmap == null) {
        Text("图片无法预览", color = failureColor)
        return
    }

    Image(
        bitmap = imageBitmap,
        contentDescription = "查看图片 ${secret.name}",
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .clickable { viewingImage = true },
        contentScale = ContentScale.Crop
    )

    if (viewingImage) {
        SecretImageViewerDialog(
            imageBitmap = imageBitmap,
            contentDescription = secret.name,
            onDismiss = { viewingImage = false }
        )
    }
}

@Composable
private fun SecretImageViewerDialog(
    imageBitmap: ImageBitmap,
    contentDescription: String,
    onDismiss: () -> Unit
) {
    var scale by remember(imageBitmap) { mutableStateOf(MIN_IMAGE_VIEWER_SCALE) }
    var offset by remember(imageBitmap) { mutableStateOf(Offset.Zero) }

    fun updateScale(nextScale: Float) {
        scale = nextScale
        if (scale == MIN_IMAGE_VIEWER_SCALE) {
            offset = Offset.Zero
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(16.dp),
            color = Color.Black
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { updateScale(imageViewerScaleAfterButton(scale, zoomIn = false)) }) {
                        Icon(
                            imageVector = Icons.Filled.ZoomOut,
                            contentDescription = "缩小图片",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "${String.format("%.1f", scale)}x",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    TextButton(onClick = { updateScale(MIN_IMAGE_VIEWER_SCALE) }) {
                        Text("1:1", color = Color.White)
                    }
                    IconButton(onClick = { updateScale(imageViewerScaleAfterButton(scale, zoomIn = true)) }) {
                        Icon(
                            imageVector = Icons.Filled.ZoomIn,
                            contentDescription = "放大图片",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "关闭图片查看",
                            tint = Color.White
                        )
                    }
                }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = contentDescription,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                        .pointerInput(imageBitmap) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = imageViewerScaleAfterGesture(scale, zoom)
                                scale = nextScale
                                offset = if (nextScale == MIN_IMAGE_VIEWER_SCALE) {
                                    Offset.Zero
                                } else {
                                    offset + pan
                                }
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        ),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
private fun SecretPreview(secret: SecretView, compact: Boolean) {
    var revealed by remember(secret.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("${secret.name} · ${secret.mimeType} · ${secret.size} bytes")
        if (savedContentAction(secret) == SavedContentAction.OPEN_IMAGE_VIEWER) {
            SecretImagePreview(
                secret = secret,
                height = if (compact) 160.dp else 280.dp,
                cornerRadius = 8.dp
            )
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

private val VaultBackground = DayVaultColors.Background
private val VaultInk = DayVaultColors.Ink
private val VaultMuted = DayVaultColors.Muted
private val VaultAccent = DayVaultColors.Primary
private val VaultAccentSoft = DayVaultColors.PrimarySoft

private const val MAX_SECRET_BYTES = 50 * 1024 * 1024
