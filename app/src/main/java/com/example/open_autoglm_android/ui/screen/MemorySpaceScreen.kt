package com.example.open_autoglm_android.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.open_autoglm_android.data.database.MemoryAppEntity
import com.example.open_autoglm_android.ui.viewmodel.MemorySpaceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorySpaceScreen(
    modifier: Modifier = Modifier,
    viewModel: MemorySpaceViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    var showEditor by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<MemoryAppEntity?>(null) }
    var pageInput by remember { mutableStateOf("1") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? ->
            uri?.let { viewModel.processScreenshot(it, pageInput.toIntOrNull() ?: 1) }
        }
    )

    LaunchedEffect(uiState.error, uiState.analysisMessage) {
        if (uiState.error == null && uiState.analysisMessage == null) {
            showEditor = false
            editingEntry = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Memory Space", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                )
        ) {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("记忆空间", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                text = "将桌面应用与页码、位置、标签存入记忆，供规划模型引用。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "规划模型: ${uiState.plannerModelLabel ?: "未设置"} / 执行模型: ${uiState.executorModelLabel ?: "未设置"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Switch(
                                checked = uiState.enabled,
                                onCheckedChange = { viewModel.setMemorySpaceEnabled(it) }
                            )
                            Text(text = if (uiState.enabled) "已启用" else "未启用", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (uiState.error != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.error ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearStatus() }) {
                                Text("关闭", color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }

                if (uiState.analysisMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.analysisMessage ?: "",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearStatus() }) {
                                Text("知道了", color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "上传桌面截图", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "GLM-4.6V 自动识别应用并更新记忆空间。",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = pageInput,
                                    onValueChange = { pageInput = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("页码") },
                                    modifier = Modifier.width(90.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                IconButton(
                                    onClick = { imagePicker.launch("image/*") },
                                    enabled = uiState.enabled && !uiState.isAnalyzing
                                ) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = "上传截图")
                                }
                            }
                        }

                        if (uiState.isAnalyzing) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "正在识别截图...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                text = "当前记录: ${uiState.entries.size} 个" +
                                    (uiState.lastUpdated?.let {
                                        val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                                        " · 更新于 ${sdf.format(Date(it))}"
                                    } ?: ""),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "手动编辑", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "补充 / 修正记忆，支持别名、文件夹、标签和自然语言备注。",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = {
                                    editingEntry = null
                                    showEditor = true
                                },
                                enabled = uiState.enabled
                            ) {
                                Icon(Icons.Default.Memory, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("新增")
                            }
                        }

                        if (uiState.entries.isEmpty()) {
                            Text(
                                text = "暂无记录，上传截图或手动添加。",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            uiState.entries.forEach { entry ->
                                MemoryEntryRow(
                                    entry = entry,
                                    onEdit = {
                                        editingEntry = entry
                                        showEditor = true
                                    },
                                    onDelete = { viewModel.deleteEntry(entry.id) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MemoryEntryDialog(
            initial = editingEntry,
            onDismiss = { showEditor = false },
            onConfirm = { app, page, alias, folder, tags, note ->
                viewModel.addOrUpdateEntry(app, page, alias, folder, tags, note)
                showEditor = false
            }
        )
    }
}

@Composable
private fun MemoryEntryRow(
    entry: MemoryAppEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = entry.appName, style = MaterialTheme.typography.titleMedium)
                    entry.alias?.let { Text(text = "别名: $it", style = MaterialTheme.typography.bodySmall) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "编辑") }
                    IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "删除") }
                }
            }
            Text(
                text = "页码: ${entry.pageIndex}" +
                    (entry.folder?.let { " · 文件夹: $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall
            )
            entry.tags?.let { Text(text = "标签: $it", style = MaterialTheme.typography.bodySmall) }
            entry.note?.let { Text(text = "备注: $it", style = MaterialTheme.typography.bodySmall) }
            Text(
                text = "来源: ${entry.source}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MemoryEntryDialog(
    initial: MemoryAppEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String?, String?, String?, String?) -> Unit
) {
    var appName by remember { mutableStateOf(initial?.appName ?: "") }
    var pageIndexInput by remember { mutableStateOf(initial?.pageIndex?.toString() ?: "1") }
    var alias by remember { mutableStateOf(initial?.alias ?: "") }
    var folder by remember { mutableStateOf(initial?.folder ?: "") }
    var tags by remember { mutableStateOf(initial?.tags ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增记忆" else "编辑记忆") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    label = { Text("应用名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = pageIndexInput,
                    onValueChange = { pageIndexInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("所在页（从1开始）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("别名（可选）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = folder,
                    onValueChange = { folder = it },
                    label = { Text("文件夹/分组（可选）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("标签（逗号分隔，可选）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("自然语言描述 / 备注（可选）") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                if (error != null) {
                    Text(text = error ?: "", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val page = pageIndexInput.toIntOrNull()
                if (page == null || page < 1) {
                    error = "请输入正确的页码"
                    return@TextButton
                }
                val finalName = if (appName.isBlank()) {
                    if (note.isBlank()) {
                        error = "请输入应用/主题名称，或填写描述以生成名称"
                        return@TextButton
                    } else {
                        note.take(20)
                    }
                } else appName
                onConfirm(
                    finalName.trim(),
                    page,
                    alias.ifBlank { null },
                    folder.ifBlank { null },
                    tags.ifBlank { null },
                    note.ifBlank { null }
                )
            }) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("取消")
            }
        }
    )
}
