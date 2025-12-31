package com.example.open_autoglm_android.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.open_autoglm_android.data.database.Conversation
import com.example.open_autoglm_android.ui.viewmodel.ChatViewModel
import com.example.open_autoglm_android.ui.viewmodel.MessageRole
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = viewModel(),
) {
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var userInput by remember { mutableStateOf("") }

    // 图片预览状态
    var previewImageIndex by remember { mutableStateOf<Int?>(null) }
    val allImageMessages =
        remember(uiState.messages) { uiState.messages.filter { it.imagePath != null } }

    // 显示任务完成 toast
    LaunchedEffect(uiState.taskCompletedMessage) {
        uiState.taskCompletedMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            // 清除消息，避免重复显示
            viewModel.clearTaskCompletedMessage()
        }
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
    ) {
        // 顶部摘要卡
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("AutoGLM 智能助手", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "规划 · 执行双模型 · 记忆驱动决策",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusPill(text = if (uiState.isPaused) "已暂停" else if (uiState.isLoading) "执行中" else "待命")
                    StatusPill(text = "实时任务")
                }
            }
        }

        // 错误提示
        uiState.error?.let { error ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.clearError() }) { Text("关闭") }
                }
            }
        }

        // 消息区域
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = RoundedCornerShape(26.dp),
            tonalElevation = 1.dp,
            color = MaterialTheme.colorScheme.background
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    ChatMessageItem(
                        message = message,
                        onImageClick = { path ->
                            val index = allImageMessages.indexOfFirst { it.imagePath == path }
                            if (index != -1) {
                                previewImageIndex = index
                            }
                        }
                    )
                }

                if (uiState.isLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Card(
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            if (uiState.isPaused)
                                                Color(0xFFFFF9C4)
                                            else
                                                MaterialTheme.colorScheme.surfaceVariant
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (uiState.isPaused) {
                                        Icon(
                                            imageVector = Icons.Default.Pause,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = Color(0xFFFBC02D)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("任务已暂停", color = Color(0xFF827717))
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "正在执行步骤 ${uiState.messages.filter { it.role == MessageRole.ASSISTANT }.size + 1}..."
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    QuickPhrasePanel(
                        categories = uiState.quickPhraseCategories.keys.toList(),
                        activeCategory = uiState.activeQuickPhraseCategory,
                        phrases = uiState.quickPhraseCategories[uiState.activeQuickPhraseCategory].orEmpty(),
                        onSelectCategory = { viewModel.setActiveQuickPhraseCategory(it) },
                        onSend = { phrase -> viewModel.sendQuickPhrase(phrase) },
                        onAddPhrase = { phrase -> viewModel.addQuickPhrase(phrase) },
                        onRemovePhrase = { phrase -> viewModel.removeQuickPhrase(phrase) },
                        onAddCategory = { viewModel.addQuickPhraseCategory(it) },
                        onRemoveCategory = { viewModel.removeQuickPhraseCategory(it) }
                    )
                }
            }
        }

        // 底部输入区
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(12.dp),
            tonalElevation = 8.dp,
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = userInput,
                    onValueChange = { userInput = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("输入任务描述，如“打开微信并搜索会议记录”") },
                    enabled = !uiState.isLoading,
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp)
                )

                if (uiState.isLoading) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledIconButton(
                            onClick = { viewModel.togglePause() },
                            colors =
                                IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                        ) {
                            Icon(
                                imageVector =
                                    if (uiState.isPaused) Icons.Default.PlayArrow
                                    else Icons.Default.Pause,
                                contentDescription = if (uiState.isPaused) "继续" else "暂停"
                            )
                        }

                        FilledIconButton(
                            onClick = { viewModel.stopTask() },
                            colors =
                                IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "停止任务"
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            viewModel.sendMessage(userInput)
                            userInput = ""
                        },
                        enabled = userInput.isNotBlank(),
                        shape = RoundedCornerShape(18.dp)
                    ) { Text("发送") }
                }
            }
        }
    }

    // 全屏图片预览
    previewImageIndex?.let { initialIndex ->
        ImagePreviewDialog(
            imageMessages = allImageMessages,
            initialIndex = initialIndex,
            onDismiss = { previewImageIndex = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImagePreviewDialog(
    imageMessages: List<com.example.open_autoglm_android.ui.viewmodel.ChatMessage>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { imageMessages.size }

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                pageSpacing = 16.dp,
                beyondViewportPageCount = 1
            ) { page ->
                val message = imageMessages[page]
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = File(message.imagePath!!),
                        contentDescription = "预览图片",
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(onClick = onDismiss),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            // 顶部信息栏
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 48.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 页码指示器
                Surface(color = Color.Black.copy(alpha = 0.5f), shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${imageMessages.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                // 关闭按钮
                IconButton(
                    onClick = onDismiss,
                    modifier =
                        Modifier.background(
                            Color.Black.copy(alpha = 0.5f),
                            RoundedCornerShape(24.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = Color.White
                    )
                }
            }

            // 底部动作信息
            val currentMessage = imageMessages[pagerState.currentPage]
            if (currentMessage.action != null) {
                Surface(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 32.dp, start = 16.dp, end = 16.dp),
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "动作执行:",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentMessage.action,
                            style =
                                MaterialTheme.typography.bodySmall.copy(
                                    fontFamily =
                                        androidx.compose.ui.text.font.FontFamily
                                            .Monospace
                                ),
                            color = Color.White,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConversationDrawer(
    conversations: List<Conversation>,
    currentConversationId: String?,
    onConversationClick: (String, String) -> Unit,
    onNewConversation: () -> Unit,
    onDeleteConversation: (String) -> Unit
) {
    ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // 标题和新建按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "对话列表",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onNewConversation) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "新建对话")
                }
            }

            HorizontalDivider()

            // 对话列表
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(conversations, key = { it.id }) { conversation ->
                    ConversationItem(
                        conversation = conversation,
                        isSelected = conversation.id == currentConversationId,
                        onClick = { onConversationClick(conversation.id, conversation.title) },
                        onDelete = { onDeleteConversation(conversation.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun ConversationItem(
    conversation: Conversation,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除对话") },
            text = { Text("确定要删除这个对话吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("取消") }
            }
        )
    }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                )
                .clickable(onClick = onClick)
                .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = conversation.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = dateFormat.format(Date(conversation.updatedAt)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "删除",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageItem(
    message: com.example.open_autoglm_android.ui.viewmodel.ChatMessage,
    onImageClick: (String) -> Unit = {}
) {
    val isUser = message.role == MessageRole.USER
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier =
                Modifier
                    .widthIn(max = 280.dp)
                    .combinedClickable(
                        onClick = { /* 点击消息暂不触发特定行为 */ },
                        onLongClick = {
                            val clipboardManager =
                                context.getSystemService<ClipboardManager>()
                            val clip =
                                ClipData.newPlainText(
                                    "message",
                                    message.content
                                )
                            clipboardManager?.setPrimaryClip(clip)
                            Toast.makeText(context, "消息已复制到剪贴板", Toast.LENGTH_SHORT)
                                .show()
                        }
                    ),
            colors =
                CardDefaults.cardColors(
                    containerColor =
                        if (isUser) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                ),
            shape = RoundedCornerShape(18.dp),
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // 思考过程（可展开）
                if (!isUser && !message.thinking.isNullOrBlank()) {
                    var expanded by remember { mutableStateOf(false) }

                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (expanded) "收起思考过程" else "展开思考过程",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    if (expanded) {
                        Text(
                            text = message.thinking,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                // 消息内容
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isUser) FontWeight.Normal else FontWeight.Medium
                )

                // 动作图片回看 (新增)
                if (message.imagePath != null) {
                    Spacer(modifier = Modifier.height(8.dp))

                    AsyncImage(
                        model = File(message.imagePath),
                        contentDescription = "动作截图",
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onImageClick(message.imagePath) },
                        contentScale = ContentScale.Crop
                    )
                }

                // 动作 JSON（如果是助手消息）
                if (!isUser && message.action != null && message.action.contains("{")) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = message.action,
                            style =
                                MaterialTheme.typography.bodySmall.copy(
                                    fontFamily =
                                        androidx.compose.ui.text.font.FontFamily
                                            .Monospace
                                ),
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun QuickPhrasePanel(
    categories: List<String>,
    activeCategory: String,
    phrases: List<String>,
    onSelectCategory: (String) -> Unit,
    onSend: (String) -> Unit,
    onAddPhrase: (String) -> Unit,
    onRemovePhrase: (String) -> Unit,
    onAddCategory: (String) -> Unit,
    onRemoveCategory: (String) -> Unit
) {
    var showPhraseDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var newPhrase by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("") }
    var pendingDeleteCategory by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("快捷短语", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { showCategoryDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "新增分类")
                }
                IconButton(onClick = { showPhraseDialog = true }) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = "添加短语")
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (category == activeCategory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .combinedClickable(
                            onClick = { onSelectCategory(category) },
                            onLongClick = {
                                if (categories.size > 1) {
                                    pendingDeleteCategory = category
                                }
                            }
                        )
                ) {
                    Text(
                        text = category,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (category == activeCategory) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            phrases.forEach { phrase ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.padding(horizontal = 0.dp, vertical = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { onSend(phrase) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = phrase, style = MaterialTheme.typography.bodyMedium)
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "删除短语",
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onRemovePhrase(phrase) },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showPhraseDialog) {
        AlertDialog(
            onDismissRequest = { showPhraseDialog = false },
            title = { Text("添加快捷短语") },
            text = {
                OutlinedTextField(
                    value = newPhrase,
                    onValueChange = { newPhrase = it },
                    placeholder = { Text("请输入常用语") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val text = newPhrase.trim()
                    if (text.isNotEmpty()) {
                        onAddPhrase(text)
                        newPhrase = ""
                        showPhraseDialog = false
                    }
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhraseDialog = false }) { Text("取消") }
            }
        )
    }

    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("新增分类") },
            text = {
                OutlinedTextField(
                    value = newCategory,
                    onValueChange = { newCategory = it },
                    placeholder = { Text("如：工作/生活/学习") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val text = newCategory.trim()
                    if (text.isNotEmpty()) {
                        onAddCategory(text)
                        newCategory = ""
                        showCategoryDialog = false
                    }
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCategoryDialog = false }) { Text("取消") }
            }
        )
    }

    pendingDeleteCategory?.let { category ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            title = { Text("删除分类") },
            text = { Text("删除后该分类下的快捷短语将一起移除：$category") },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveCategory(category)
                    pendingDeleteCategory = null
                }) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCategory = null }) { Text("取消") }
            }
        )
    }
}
