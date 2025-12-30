package com.example.open_autoglm_android.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.open_autoglm_android.data.database.ModelConfig
import com.example.open_autoglm_android.ui.viewmodel.ModelConfigViewModel

private fun validateUrl(url: String): String {
    if (url.isBlank()) return "URL 不能为空"
    val urlPattern =
        "^https?://[\\w\\-]+(\\.[\\w\\-]+)+([\\w\\-\\.,@?^=%&:/~\\+#]*[\\w\\-\\@?^=%&/~\\+#])?$"
    if (!Regex(urlPattern).matches(url)) {
        return "URL 格式无效，请输入 http:// 或 https:// 开头的地址"
    }
    return ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelConfigScreen(
    modifier: Modifier = Modifier,
    viewModel: ModelConfigViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    var showEditDialog by remember { mutableStateOf(false) }
    var editingConfig by remember { mutableStateOf<ModelConfig?>(null) }

    var showAddDialog by remember { mutableStateOf(false) }
    var newConfigName by remember { mutableStateOf("") }
    var newApiKey by remember { mutableStateOf("") }
    var newBaseUrl by remember { mutableStateOf("") }
    var newModelName by remember { mutableStateOf("") }
    var newBaseUrlError by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("模型配置", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "新增模型")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("角色绑定", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            text = "规划模型: ${uiState.plannerModelId?.let { id -> uiState.modelConfigs.firstOrNull { it.id == id }?.name } ?: "未设置"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "执行模型: ${uiState.executorModelId?.let { id -> uiState.modelConfigs.firstOrNull { it.id == id }?.name } ?: uiState.selectedModel?.name ?: "未设置"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            items(uiState.modelConfigs) { config ->
                ModelConfigItem(
                    modelConfig = config,
                    onEdit = {
                        editingConfig = config
                        showEditDialog = true
                    },
                    onDelete = { viewModel.deleteModelConfig(config) },
                    onSelectExecutor = { viewModel.selectExecutor(config.id) },
                    onSelectPlanner = { viewModel.selectPlanner(config.id) },
                    isExecutorSelected = uiState.executorModelId == config.id || uiState.selectedModel?.id == config.id,
                    isPlannerSelected = uiState.plannerModelId == config.id
                )
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加新模型") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newConfigName,
                        onValueChange = { newConfigName = it },
                        label = { Text("配置名称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newApiKey,
                        onValueChange = { newApiKey = it },
                        label = { Text("API Key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newBaseUrl,
                        onValueChange = {
                            newBaseUrl = it
                            newBaseUrlError = if (it.isNotBlank()) validateUrl(it) else ""
                        },
                        label = { Text("Base URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = newBaseUrlError.isNotEmpty(),
                        supportingText = {
                            if (newBaseUrlError.isNotEmpty()) Text(newBaseUrlError)
                        }
                    )
                    OutlinedTextField(
                        value = newModelName,
                        onValueChange = { newModelName = it },
                        label = { Text("模型名称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        newBaseUrlError = validateUrl(newBaseUrl)
                        if (newBaseUrlError.isEmpty() && newConfigName.isNotBlank() && newApiKey.isNotBlank() && newModelName.isNotBlank()) {
                            viewModel.insertModelConfig(
                                ModelConfig(
                                    name = newConfigName,
                                    apiKey = newApiKey,
                                    baseUrl = newBaseUrl,
                                    modelName = newModelName
                                )
                            )
                            newConfigName = ""
                            newApiKey = ""
                            newBaseUrl = ""
                            newModelName = ""
                            newBaseUrlError = ""
                            showAddDialog = false
                        }
                    },
                    enabled = newConfigName.isNotBlank() && newApiKey.isNotBlank() && newBaseUrl.isNotBlank() && newModelName.isNotBlank() && newBaseUrlError.isEmpty()
                ) {
                    Text("添加")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("取消") }
            }
        )
    }

    if (showEditDialog && editingConfig != null) {
        val config = editingConfig!!
        var editConfigName by remember { mutableStateOf(config.name) }
        var editApiKey by remember { mutableStateOf(config.apiKey) }
        var editBaseUrl by remember { mutableStateOf(config.baseUrl) }
        var editModelName by remember { mutableStateOf(config.modelName) }
        var editBaseUrlError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("编辑模型") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editConfigName,
                        onValueChange = { editConfigName = it },
                        label = { Text("配置名称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editApiKey,
                        onValueChange = { editApiKey = it },
                        label = { Text("API Key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editBaseUrl,
                        onValueChange = {
                            editBaseUrl = it
                            editBaseUrlError = if (it.isNotBlank()) validateUrl(it) else ""
                        },
                        label = { Text("Base URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = editBaseUrlError.isNotEmpty(),
                        supportingText = { if (editBaseUrlError.isNotEmpty()) Text(editBaseUrlError) }
                    )
                    OutlinedTextField(
                        value = editModelName,
                        onValueChange = { editModelName = it },
                        label = { Text("模型名称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        editBaseUrlError = validateUrl(editBaseUrl)
                        if (editBaseUrlError.isEmpty() && editConfigName.isNotBlank() && editApiKey.isNotBlank() && editModelName.isNotBlank()) {
                            viewModel.updateModelConfig(
                                config.copy(
                                    name = editConfigName,
                                    apiKey = editApiKey,
                                    baseUrl = editBaseUrl,
                                    modelName = editModelName
                                )
                            )
                            showEditDialog = false
                        }
                    },
                    enabled = editConfigName.isNotBlank() && editApiKey.isNotBlank() && editBaseUrl.isNotBlank() && editModelName.isNotBlank() && editBaseUrlError.isEmpty()
                ) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("取消") } }
        )
    }
}

@Composable
fun ModelConfigItem(
    modelConfig: ModelConfig,
    onEdit: (ModelConfig) -> Unit,
    onDelete: (ModelConfig) -> Unit,
    onSelectExecutor: (ModelConfig) -> Unit,
    onSelectPlanner: (ModelConfig) -> Unit,
    isExecutorSelected: Boolean,
    isPlannerSelected: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (isExecutorSelected) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = modelConfig.name, style = MaterialTheme.typography.titleMedium)
                    Text(text = modelConfig.modelName, style = MaterialTheme.typography.bodySmall)
                }
                RadioButton(
                    selected = isExecutorSelected,
                    onClick = { onSelectExecutor(modelConfig) }
                )
            }
            Text(text = "Base URL: ${modelConfig.baseUrl}", style = MaterialTheme.typography.bodySmall)
            Text(text = "API Key: ${modelConfig.apiKey.take(12)}...", style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onSelectPlanner(modelConfig) }) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = null,
                            tint = if (isPlannerSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPlannerSelected) "规划模型 (当前)" else "设为规划模型")
                    }
                    if (isExecutorSelected) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("执行模型", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { onEdit(modelConfig) }) { Icon(Icons.Filled.Edit, contentDescription = "编辑") }
                    IconButton(onClick = { onDelete(modelConfig) }) { Icon(Icons.Filled.Delete, contentDescription = "删除") }
                }
            }
        }
    }
}
