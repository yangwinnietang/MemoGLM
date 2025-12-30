package com.example.open_autoglm_android.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.open_autoglm_android.data.ConversationRepository
import com.example.open_autoglm_android.data.MemorySpaceRepository
import com.example.open_autoglm_android.data.PreferencesRepository
import com.example.open_autoglm_android.data.database.AppDatabase
import com.example.open_autoglm_android.data.database.Conversation
import com.example.open_autoglm_android.data.database.ModelConfig
import com.example.open_autoglm_android.data.database.ModelConfigRepository
import com.example.open_autoglm_android.data.database.SavedChatMessage
import com.example.open_autoglm_android.domain.ActionExecutor
import com.example.open_autoglm_android.domain.AppRegistry
import com.example.open_autoglm_android.domain.ExecuteResult
import com.example.open_autoglm_android.network.ModelClient
import com.example.open_autoglm_android.network.dto.ChatMessage as NetworkChatMessage
import com.example.open_autoglm_android.service.AutoGLMAccessibilityService
import com.example.open_autoglm_android.service.FloatingWindowService
import com.example.open_autoglm_android.util.BitmapUtils
import com.example.open_autoglm_android.util.DeviceUtils
import com.example.open_autoglm_android.util.ErrorLogger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.yield

data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val thinking: String? = null,
    val action: String? = null,
    val imagePath: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageRole {
    USER, ASSISTANT
}

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val isPaused: Boolean = false,
    val error: String? = null,
    val currentApp: String? = null,
    val taskCompletedMessage: String? = null,
    val conversations: List<Conversation> = emptyList(),
    val currentConversationId: String? = null,
    val currentConversationTitle: String? = null,
    val isDrawerOpen: Boolean = false,
    val quickPhrases: List<String> = listOf(
        "打开微信并搜索会议记录",
        "整理主屏截图到记忆空间",
        "清理通知并截图"
    )
)

data class StepTiming(
    val step: Int,
    val screenshotMs: Long = 0,
    val networkMs: Long = 0,
    val executionMs: Long = 0,
    val totalMs: Long = 0
)

data class PlannerPlan(
    val planText: String,
    val reasoning: String? = null
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    
    private val preferencesRepository = PreferencesRepository(application)
    private val conversationRepository = ConversationRepository(application)
    private val modelConfigRepository = ModelConfigRepository(AppDatabase.getDatabase(application).modelConfigDao())
    private val memorySpaceRepository = MemorySpaceRepository(AppDatabase.getDatabase(application).memoryAppDao())
    
    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()
    
    private var plannerClient: ModelClient? = null
    private var executorClient: ModelClient? = null
    private var actionExecutor: ActionExecutor? = null
    private var currentTaskJob: Job? = null
    
    // 维护对话上下文（消息历史，仅在运行时有效，包含图片等大数据）
    private val messageContext = mutableListOf<NetworkChatMessage>()
    // 维护每一步的耗时信息
    private val stepTimings = mutableListOf<StepTiming>()
    
    init {
        setupFloatingWindowListeners()
        viewModelScope.launch {
            // 初始化 ModelClient
            val selectedModel = modelConfigRepository.getSelectedModelConfigSync()
            val baseUrl = selectedModel?.baseUrl ?: "https://open.bigmodel.cn/api/paas/v4"
            val apiKey = selectedModel?.apiKey ?: "EMPTY"
            executorClient = ModelClient(getApplication(), baseUrl, apiKey)
            plannerClient = ModelClient(getApplication(), baseUrl, apiKey)
            
            // 初始化 ActionExecutor
            AutoGLMAccessibilityService.getInstance()?.let { service ->
                actionExecutor = ActionExecutor(service)
            }
            
            // 监听对话列表变化
            launch {
                conversationRepository.conversations.collect { conversations ->
                    _uiState.value = _uiState.value.copy(conversations = conversations)
                }
            }
            
            // 监听当前对话变化
            launch {
                conversationRepository.currentConversationId.collect { conversationId ->
                    _uiState.value = _uiState.value.copy(currentConversationId = conversationId)
                    // 加载对话历史
                    loadConversationMessages(conversationId)
                }
            }
            
            // 监听选中模型变化
            launch {
                modelConfigRepository.selectedModelConfig.collect { selectedModel ->
                    if (selectedModel != null) {
                        // 更新ModelClient
                        executorClient = ModelClient(getApplication(), selectedModel.baseUrl, selectedModel.apiKey)
                        plannerClient = ModelClient(getApplication(), selectedModel.baseUrl, selectedModel.apiKey)
                    }
                }
            }

            launch {
                conversationRepository.currentConversationTitle.collect { conversationTitle ->
                    _uiState.value = _uiState.value.copy(currentConversationTitle = conversationTitle)
                }
            }
            
            // 监听当前应用变化 (UI 实时展示)
            launch {
                AutoGLMAccessibilityService.getInstance()?.currentApp?.collect { app ->
                    _uiState.value = _uiState.value.copy(currentApp = app)
                }
            }
            
            // 如果没有对话，创建一个默认对话
            val initialConversations = conversationRepository.conversations.first()
            if (initialConversations.isEmpty()) {
                conversationRepository.createConversation()
            }
        }
    }

    private fun setupFloatingWindowListeners() {
        FloatingWindowService.onStopClickListener = {
            stopTask()
        }
        FloatingWindowService.onPauseResumeClickListener = {
            togglePause()
        }
    }
    
    private fun loadConversationMessages(conversationId: String?) {
        if (conversationId == null) {
            _uiState.value = _uiState.value.copy(messages = emptyList())
            return
        }
        
        viewModelScope.launch {
            val conversationWithMessages = conversationRepository.getCurrentConversation()
            if (conversationWithMessages != null) {
                val messages = conversationWithMessages.messages.map { saved ->
                    ChatMessage(
                        id = saved.id,
                        role = if (saved.role == "USER") MessageRole.USER else MessageRole.ASSISTANT,
                        content = saved.content,
                        thinking = saved.thinking,
                        action = saved.action,
                        imagePath = saved.imagePath,
                        timestamp = saved.timestamp
                    )
                }
                _uiState.value = _uiState.value.copy(messages = messages)
            }
        }
    }
    
    private suspend fun saveCurrentMessages() {
        val conversationId = _uiState.value.currentConversationId ?: return
        val savedMessages = _uiState.value.messages.map { msg ->
            SavedChatMessage(
                id = msg.id,
                conversationId = conversationId,
                role = msg.role.name,
                content = msg.content,
                thinking = msg.thinking,
                action = msg.action,
                imagePath = msg.imagePath,
                timestamp = msg.timestamp
            )
        }
        conversationRepository.updateConversationMessages(conversationId, savedMessages)
    }
    
    /**
     * 创建新对话
     */
    fun createNewConversation() {
        viewModelScope.launch {
            conversationRepository.createConversation()
            messageContext.clear()
            stepTimings.clear()
        }
    }
    
    /**
     * 切换对话
     */
    fun switchConversation(conversationId: String,conversationTitle:String) {
        conversationRepository.switchConversation(conversationId)
        messageContext.clear()
        stepTimings.clear()
        _uiState.value = _uiState.value.copy(isDrawerOpen = false, currentConversationTitle = conversationTitle)
    }
    
    /**
     * 删除对话
     */
    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            conversationRepository.deleteConversation(conversationId)
            messageContext.clear()
            stepTimings.clear()
        }
    }
    
    /**
     * 打开/关闭侧边栏
     */
    fun toggleDrawer() {
        _uiState.value = _uiState.value.copy(isDrawerOpen = !_uiState.value.isDrawerOpen)
    }

    fun openDrawer(){
        _uiState.value =  _uiState.value.copy(isDrawerOpen = true)
    }
    
    fun closeDrawer() {
        _uiState.value = _uiState.value.copy(isDrawerOpen = false)
    }
    
    fun addQuickPhrase(phrase: String) {
        if (phrase.isBlank()) return
        val current = _uiState.value.quickPhrases.toMutableList()
        if (!current.contains(phrase)) {
            current.add(phrase)
            _uiState.value = _uiState.value.copy(quickPhrases = current)
        }
    }

    fun sendQuickPhrase(phrase: String) {
        sendMessage(phrase)
    }
    
    fun sendMessage(userInput: String) {
        if (userInput.isBlank() || _uiState.value.isLoading) return
        
        val accessibilityService = AutoGLMAccessibilityService.getInstance()
        if (accessibilityService == null) {
            _uiState.value = _uiState.value.copy(
                error = "Accessibility service is not enabled. Please enable it first."
            )
            return
        }
        
        _uiState.value = _uiState.value.copy(
            messages = emptyList(),
            taskCompletedMessage = null,
            error = null,
            isPaused = false
        )
        FloatingWindowService.getInstance()?.updatePauseStatus(false)
        
        val userMessage = ChatMessage(
            id = System.currentTimeMillis().toString(),
            role = MessageRole.USER,
            content = userInput
        )
        
        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages + userMessage,
            isLoading = true,
            error = null
        )
        
        currentTaskJob = viewModelScope.launch {
            try {
                AppRegistry.initialize(getApplication())

                val plannerConfig = resolvePlannerConfig()
                val executorConfig = resolveExecutorConfig()
                if (plannerConfig == null || executorConfig == null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Please configure and select planner/executor models first."
                    )
                    return@launch
                }

                if (executorConfig.apiKey.isBlank() || executorConfig.apiKey == "EMPTY") {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Please fill the executor model API Key in model settings."
                    )
                    return@launch
                }

                if (plannerConfig.apiKey.isBlank() || plannerConfig.apiKey == "EMPTY") {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Please fill the planner model API Key in model settings."
                    )
                    return@launch
                }

                val executorModelName = executorConfig.modelName.ifBlank { "autoglm-phone-9b" }
                val plannerModelName = plannerConfig.modelName.ifBlank { "glm-4.6v" }

                executorClient = ModelClient(getApplication(), executorConfig.baseUrl, executorConfig.apiKey)
                plannerClient = ModelClient(getApplication(), plannerConfig.baseUrl, plannerConfig.apiKey)
                actionExecutor = ActionExecutor(accessibilityService)

                val memorySummary = buildMemorySummary()

                messageContext.clear()
                stepTimings.clear()

                saveCurrentMessages()

                executeTaskLoop(userInput, executorModelName, plannerModelName, memorySummary)
                
            } catch (e: kotlinx.coroutines.CancellationException) {
                Log.d("ChatViewModel", "Task cancelled")
                FloatingWindowService.getInstance()?.updateStatus("Paused", 0, "User stopped")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error: ${e.message}"
                )
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
                currentTaskJob = null
            }
        }
    }

    fun stopTask() {
        currentTaskJob?.cancel()
        currentTaskJob = null
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            isPaused = false,
            error = "任务已手动停止"
        )
        FloatingWindowService.getInstance()?.updatePauseStatus(false)
    }

    /**
     * 暂停/继续任务
     */
    fun togglePause() {
        val newState = !_uiState.value.isPaused
        _uiState.value = _uiState.value.copy(isPaused = newState)
        FloatingWindowService.getInstance()?.updatePauseStatus(newState)
    }
    private suspend fun executeTaskLoop(userPrompt: String, executorModelName: String, plannerModelName: String, memorySummary: String) {
        val accessibilityService = AutoGLMAccessibilityService.getInstance() ?: return
        val client = executorClient ?: return
        val planner = plannerClient
        val executor = actionExecutor ?: return

        var stepCount = 0
        val maxSteps = 50
        var retryCount = 0
        var currentPlan: PlannerPlan? = null

        val compressionEnabled = preferencesRepository.getImageCompressionEnabledSync()
        val compressionLevel = if (compressionEnabled) preferencesRepository.getImageCompressionLevelSync() else 80

        while (stepCount < maxSteps) {
            val stepStartTime = System.currentTimeMillis()
            
            while (_uiState.value.isPaused) {
                delay(500)
                yield()
            }

            FloatingWindowService.getInstance()?.updateStatus("执行中", stepCount, "准备截屏并理解界面...")

            val currentApp = accessibilityService.safeCurrentApp
            val myPackageName = getApplication<Application>().packageName
            val isAutoGLMForeground = currentApp == myPackageName

            if (isAutoGLMForeground && stepCount > 0) {
                FloatingWindowService.getInstance()?.updateStatus("执行中", stepCount, "等待切回目标应用...")
                delay(2000)
                continue
            }

            val screenshotStartTime = System.currentTimeMillis()
            val screenshot = if (isAutoGLMForeground) {
                null
            } else {
                accessibilityService.takeScreenshotSuspend()
            }
            val screenshotDuration = System.currentTimeMillis() - screenshotStartTime

            if (screenshot == null && !isAutoGLMForeground) {
                val androidVersion = android.os.Build.VERSION.SDK_INT
                val errorMessage = if (androidVersion < android.os.Build.VERSION_CODES.R) {
                    "截屏失败：当前系统低于 Android 11(API 30)，请升级或手动授权截屏。当前版本: Android ${android.os.Build.VERSION.RELEASE} (API $androidVersion)"
                } else {
                    "截屏失败：请检查截屏权限是否已授予。"
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = errorMessage
                )
                return
            }

            if (screenshot != null) {
                val isEmulator = DeviceUtils.isEmulator()
                if (BitmapUtils.isBitmapBlack(screenshot)) {
                    if (!isEmulator) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "截屏内容为空或全黑，请检查权限或稍后重试。"
                        )
                        return
                    }
                }
            }

            if (stepCount == 0 && planner != null) {
                try {
                    currentPlan = generatePlannerPlan(planner, plannerModelName, userPrompt, memorySummary, screenshot, currentApp)
                    currentPlan?.let { plan ->
                        val planMessage = ChatMessage(
                            id = "plan_${System.currentTimeMillis()}",
                            role = MessageRole.ASSISTANT,
                            content = "[Planner]\n${plan.planText}",
                            thinking = plan.reasoning,
                            action = "Planner plan"
                        )
                        _uiState.value = _uiState.value.copy(messages = _uiState.value.messages + planMessage)
                        saveCurrentMessages()
                    }
                } catch (e: Exception) {
                    ErrorLogger.log(getApplication(), "ChatViewModel", "Planner plan failed: ${e.message}")
                }
            }

            if (stepCount == 0) {
                if (messageContext.isEmpty()) {
                    messageContext.add(client.createSystemMessage())
                }
                val enrichedPrompt = buildString {
                    append(userPrompt)
                    if (memorySummary.isNotBlank()) {
                        append("\n[memory_space]\n")
                        append(memorySummary)
                    }
                    currentPlan?.let {
                        append("\n[planner_plan]\n")
                        append(it.planText)
                    }
                }
                messageContext.add(client.createUserMessage(enrichedPrompt, screenshot, currentApp, compressionLevel))
            } else {
                messageContext.add(client.createScreenInfoMessage(screenshot, currentApp, compressionLevel))
            }

            FloatingWindowService.getInstance()?.updateStatus("执行中", stepCount, "等待模型生成指令...")

            val networkStartTime = System.currentTimeMillis()
            val messagesList: List<NetworkChatMessage> = messageContext.toList()
            val response = client.request(
                messages = messagesList,
                modelName = executorModelName
            )
            val networkDuration = System.currentTimeMillis() - networkStartTime
            
            messageContext.add(client.createAssistantMessage(response.thinking, response.action))

            if (messageContext.size >= 2) {
                val lastUserMessageIndex = messageContext.size - 2
                val lastUserMessage = messageContext[lastUserMessageIndex]
                if (lastUserMessage.role == "user") {
                    messageContext[lastUserMessageIndex] = client.removeImagesFromMessage(lastUserMessage)
                }
            }

            val isFinishAction = response.action.contains("\"_metadata\":\"finish\"") ||
                response.action.contains("\"_metadata\": \"finish\"") ||
                response.action.lowercase().contains("finish(")

            FloatingWindowService.getInstance()?.updateStatus("执行中", stepCount, "正在执行指令...")

            val executionStartTime = System.currentTimeMillis()
            val displayMetrics = getApplication<Application>().resources.displayMetrics
            val result = executor.execute(
                response.action,
                screenshot?.width ?: displayMetrics.widthPixels,
                screenshot?.height ?: displayMetrics.heightPixels
            )
            val executionDuration = System.currentTimeMillis() - executionStartTime

            val stepTotalDuration = System.currentTimeMillis() - stepStartTime
            stepTimings.add(
                StepTiming(
                    step = stepCount,
                    screenshotMs = screenshotDuration,
                    networkMs = networkDuration,
                    executionMs = executionDuration,
                    totalMs = stepTotalDuration
                )
            )

            var savedImagePath: String? = null
            if (result.success && screenshot != null && result.actionDetail != null) {
                val detail = result.actionDetail
                var markedBitmap: Bitmap? = null
                
                when (detail.type) {
                    "tap", "longpress", "doubletap", "type" -> {
                        if (detail.x1 != null && detail.y1 != null) {
                            markedBitmap = BitmapUtils.drawTapMarker(screenshot, detail.x1, detail.y1)
                        }
                    }
                    "swipe" -> {
                        if (detail.x1 != null && detail.y1 != null && detail.x2 != null && detail.y2 != null) {
                            markedBitmap = BitmapUtils.drawSwipeMarker(screenshot, detail.x1, detail.y1, detail.x2, detail.y2)
                        }
                    }
                }
                
                if (markedBitmap != null) {
                    savedImagePath = BitmapUtils.saveBitmap(getApplication(), markedBitmap)
                    markedBitmap.recycle()
                } else {
                    savedImagePath = BitmapUtils.saveBitmap(getApplication(), screenshot)
                }
            }

            val assistantMessage = ChatMessage(
                id = "${System.currentTimeMillis()}_${stepCount}",
                role = MessageRole.ASSISTANT,
                content = response.action,
                thinking = response.thinking,
                action = response.action,
                imagePath = savedImagePath
            )

            _uiState.value = _uiState.value.copy(
                messages = _uiState.value.messages + assistantMessage
            )
            
            saveCurrentMessages()

            if (isFinishAction) {
                val completionMessage = extractFinishMessage(response.action) ?: result.message ?: resultMessageFallback(response.action)
                FloatingWindowService.getInstance()?.updateStatus("完成", stepCount, completionMessage)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    taskCompletedMessage = completionMessage
                )
                executor.bringAppToForeground()
                return
            }

            val isFinished = result.message != null && (result.message!!.contains("完成") ||
                result.message!!.lowercase().contains("finish"))

            if (isFinished) {
                val completionMessage = result.message ?: "任务已完成"
                FloatingWindowService.getInstance()?.updateStatus("完成", stepCount, completionMessage)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    taskCompletedMessage = completionMessage
                )
                executor.bringAppToForeground()
                return
            }

            if (!result.success) {
                ErrorLogger.log(getApplication(), "ChatViewModel", "Action failed: ${result.message}")
                val isNonRetryableError = result.message?.contains("权限") == true ||
                                         result.message?.contains("denied", ignoreCase = true) == true ||
                                         result.message?.contains("forbid", ignoreCase = true) == true
                
                if (isNonRetryableError) {
                    val errorMessage = result.message ?: "当前操作权限不足，请检查设置。"
                    FloatingWindowService.getInstance()?.updateStatus("失败", stepCount, errorMessage)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = errorMessage
                    )
                    val errorTimestamp = System.currentTimeMillis()
                    val errorMsg = ChatMessage(
                        id = "error_${errorTimestamp}",
                        role = MessageRole.ASSISTANT,
                        content = errorMessage,
                        timestamp = errorTimestamp
                    )
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages + errorMsg
                    )
                    executor.bringAppToForeground()
                    return
                }

                val parseError = result.message?.contains("JSON", ignoreCase = true) == true
                if (parseError) {
                    val feedbackText = buildString {
                        appendLine("指令解析失败，请严格输出 JSON 或函数格式：")
                        appendLine("只允许：")
                        appendLine("1) do(action=\"...\", ...)")
                        appendLine("2) finish(message=\"...\")")
                        appendLine("不要输出多条指令或非 JSON 文本。")
                        appendLine()
                        append("收到的内容：")
                        append(response.action.take(200))
                    }
                    messageContext.add(
                        NetworkChatMessage(
                            role = "user",
                            content = listOf(
                                com.example.open_autoglm_android.network.dto.ContentItem(
                                    type = "text",
                                    text = feedbackText
                                )
                            )
                        )
                    )
                }

                planner?.let { plannerClient ->
                    try {
                        val recoveryPlan = generateRecoveryPlan(plannerClient, plannerModelName, userPrompt, memorySummary, screenshot, result.message ?: response.action)
                        if (recoveryPlan != null) {
                            currentPlan = recoveryPlan
                            val recoveryText = "Last failure: ${result.message ?: "unknown"}\\nNew plan:\\n${recoveryPlan.planText}"
                            messageContext.add(
                                NetworkChatMessage(
                                    role = "user",
                                    content = listOf(
                                        com.example.open_autoglm_android.network.dto.ContentItem(
                                            type = "text",
                                            text = recoveryText
                                        )
                                    )
                                )
                            )
                            _uiState.value = _uiState.value.copy(
                                messages = _uiState.value.messages + ChatMessage(
                                    id = "plan_update_${System.currentTimeMillis()}",
                                    role = MessageRole.ASSISTANT,
                                    content = recoveryPlan.planText,
                                    thinking = recoveryPlan.reasoning,
                                    action = "Updated plan after failure"
                                )
                            )
                            saveCurrentMessages()
                        }
                    } catch (e: Exception) {
                        ErrorLogger.log(getApplication(), "ChatViewModel", "Recovery planning failed: ${e.message}")
                    }
                }

                retryCount++
                if (retryCount >= 10) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = result.message ?: "尝试多次后仍失败，请检查当前界面或权限。"
                    )
                    executor.bringAppToForeground()
                    return
                }
                delay(800)
                continue
            } else {
                retryCount = 0
            }

            delay(1000)
            stepCount++
        }
        
        FloatingWindowService.getInstance()?.updateStatus("终止", stepCount, "Reached max step limit")
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            error = "Reached maximum step limit"
        )
        executor.bringAppToForeground()
    }

    private suspend fun resolvePlannerConfig(): ModelConfig? {
        val plannerId = preferencesRepository.getPlannerModelIdSync()
        return if (plannerId != null) {
            modelConfigRepository.getModelConfigById(plannerId)
        } else {
            modelConfigRepository.getSelectedModelConfigSync()
        }
    }

    private suspend fun resolveExecutorConfig(): ModelConfig? {
        val executorId = preferencesRepository.getExecutorModelIdSync()
        return if (executorId != null) {
            modelConfigRepository.getModelConfigById(executorId)
        } else {
            modelConfigRepository.getSelectedModelConfigSync()
        }
    }

    private suspend fun buildMemorySummary(): String {
        val enabled = preferencesRepository.isMemorySpaceEnabledSync()
        if (!enabled) return "memory_space disabled"
        val entries = memorySpaceRepository.getAllOnce()
        if (entries.isEmpty()) return "memory_space empty"
        return entries.joinToString(separator = "; ") { entry ->
            buildString {
                append("${entry.appName}@page ${entry.pageIndex}")
                entry.folder?.let { folder -> append(" folder:$folder") }
                entry.tags?.let { tag -> append(" tags:$tag") }
                entry.note?.let { note -> append(" note:${note.take(40)}") }
            }
        }
    }

    private suspend fun generatePlannerPlan(
        planner: ModelClient,
        plannerModelName: String,
        userPrompt: String,
        memorySummary: String,
        screenshot: Bitmap?,
        currentApp: String?
    ): PlannerPlan? {
        val systemPrompt = """
            你是规划模型，请基于截图、用户目标和 memory_space 生成执行计划。
            输出 JSON: {"plan":[{"step":"...", "expect":"..."}],"next_action_hint":"...","summary":"..."}
            计划请精炼、中文描述。
        """.trimIndent()
        val userText = buildString {
            appendLine("用户目标: $userPrompt")
            appendLine("memory_space: $memorySummary")
            appendLine("如果有截图，请结合界面给出下一步操作。")
        }
        val messages = listOf(
            com.example.open_autoglm_android.network.dto.ChatMessage(
                role = "system",
                content = listOf(com.example.open_autoglm_android.network.dto.ContentItem(type = "text", text = systemPrompt))
            ),
            planner.createUserMessage(userText, screenshot, currentApp, 80)
        )
        val raw = planner.requestRaw(messages, plannerModelName, maxTokens = 900, temperature = 0.2)
        val planJson = extractJsonBlock(raw) ?: raw
        return PlannerPlan(planText = planJson, reasoning = raw.take(500))
    }

    private suspend fun generateRecoveryPlan(
        planner: ModelClient,
        plannerModelName: String,
        userPrompt: String,
        memorySummary: String,
        screenshot: Bitmap?,
        failureReason: String
    ): PlannerPlan? {
        val systemPrompt = """
            你是恢复规划模型，需要根据失败原因生成修正后的操作计划。
            输出 JSON: {"plan":[{"step":"...", "expect":"..."}],"next_action_hint":"...","summary":"..."}
        """.trimIndent()
        val userText = buildString {
            appendLine("用户目标: $userPrompt")
            appendLine("memory_space: $memorySummary")
            appendLine("失败原因: $failureReason")
            appendLine("请给出新的执行路径。")
        }
        val messages = listOf(
            com.example.open_autoglm_android.network.dto.ChatMessage(
                role = "system",
                content = listOf(com.example.open_autoglm_android.network.dto.ContentItem(type = "text", text = systemPrompt))
            ),
            planner.createUserMessage(userText, screenshot, null, 70)
        )
        val raw = planner.requestRaw(messages, plannerModelName, maxTokens = 700, temperature = 0.2)
        val planJson = extractJsonBlock(raw) ?: raw
        return PlannerPlan(planText = planJson, reasoning = raw.take(400))
    }

    private fun extractJsonBlock(content: String): String? {
        val trimmed = content.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        if (trimmed.startsWith("{") && trimmed.contains("}")) {
            return trimmed.substring(0, trimmed.lastIndexOf("}") + 1)
        }
        var startIndex = -1
        var braceCount = 0
        content.forEachIndexed { index, c ->
            when (c) {
                '{' -> {
                    if (startIndex == -1) startIndex = index
                    braceCount++
                }
                '}' -> {
                    braceCount--
                    if (braceCount == 0 && startIndex != -1) {
                        return content.substring(startIndex, index + 1)
                    }
                }
            }
        }
        return null
    }

    fun getFullPromptLog(): String {
        // 如果内存中有完整的上下文（带截图信息的），优先展示
        if (messageContext.isNotEmpty()) {
            return formatMessageContext(messageContext)
        }

        // 如果内存上下文为空，尝试从 UI 消息历史（持久化的）中恢复简版日志
        val messages = _uiState.value.messages
        if (messages.isNotEmpty()) {
            return buildString {
                append("--- 从历史消息恢复的日志 (不含图片详情) ---\n\n")
                messages.forEach { msg ->
                    append("[${msg.role}]:\n")
                    if (!msg.thinking.isNullOrBlank()) {
                        append("<thinking>\n${msg.thinking}\n</thinking>\n")
                    }
                    if (!msg.action.isNullOrBlank()) {
                        append("<action>\n${msg.action}\n</action>\n")
                    }
                    append(msg.content)
                    append("\n\n" + "-".repeat(20) + "\n\n")
                }
            }
        }

        return ""
    }

    private fun formatMessageContext(context: List<NetworkChatMessage>): String {
        val result = StringBuilder()
        var assistantCount = 0
        
        context.forEachIndexed { index, msg ->
            val role = msg.role.uppercase()
            val content = msg.content.joinToString("\n") { item ->
                if (item.type == "text") item.text ?: ""
                else "[IMAGE CONTENT]"
            }
            
            result.append("[$role]:\n$content")
            
            // 如果是助手消息，尝试关联耗时信息
            if (role == "ASSISTANT") {
                if (assistantCount < stepTimings.size) {
                    val timing = stepTimings[assistantCount]
                    result.append("\n\n[TIMING INFO - Step ${timing.step}]:")
                    result.append("\n- Screenshot: ${timing.screenshotMs}ms")
                    result.append("\n- Network (LLM): ${timing.networkMs}ms")
                    result.append("\n- Action Execution: ${timing.executionMs}ms")
                    result.append("\n- Step Total: ${timing.totalMs}ms")
                }
                assistantCount++
            }
            
            if (index < context.size - 1) {
                result.append("\n\n" + "-".repeat(20) + "\n\n")
            }
        }
        
        return result.toString()
    }
    
    /**
     * 从模型返回的 finish 动作中提取 message
     */
    private fun extractFinishMessage(action: String): String? {
        // JSON 形式: {"_metadata":"finish","message":"xxx"}
        val jsonPattern = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"")
        val jsonMatch = jsonPattern.find(action)
        if (jsonMatch != null) return jsonMatch.groupValues[1]
        
        // 函数形式: finish(message="xxx") 或 finish(message='xxx')
        val funcPattern = Regex("finish\\s*\\(\\s*message\\s*=\\s*['\"]([^'\"]+)['\"]\\s*\\)", RegexOption.IGNORE_CASE)
        val funcMatch = funcPattern.find(action)
        if (funcMatch != null) return funcMatch.groupValues[1]
        
        return null
    }
    
    private fun resultMessageFallback(action: String): String {
        // 默认兜底，保留部分动作文本
        return if (action.length > 80) action.take(80) + "..." else action.ifBlank { "任务已完成" }
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun clearTaskCompletedMessage() {
        _uiState.value = _uiState.value.copy(taskCompletedMessage = null)
    }
    
    /**
     * 清理对话历史，开始新的会话
     */
    fun clearMessages() {
        viewModelScope.launch {
            // 清空消息列表
            _uiState.value = _uiState.value.copy(
                messages = emptyList(),
                error = null,
                taskCompletedMessage = null
            )
            // 清空消息上下文
            messageContext.clear()
            stepTimings.clear()
            // 保存空消息
            saveCurrentMessages()
            Log.d("ChatViewModel", "已清理对话历史，开始新会话")
        }
    }
    
    fun refreshModelClient() {
        viewModelScope.launch {
            val executorConfig = resolveExecutorConfig() ?: return@launch
            executorClient = ModelClient(getApplication(), executorConfig.baseUrl, executorConfig.apiKey)
            val plannerConfig = resolvePlannerConfig()
            if (plannerConfig != null) {
                plannerClient = ModelClient(getApplication(), plannerConfig.baseUrl, plannerConfig.apiKey)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // 清理资源
        currentTaskJob?.cancel()
        conversationRepository.cleanup()
    }
}
