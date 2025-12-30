package com.example.open_autoglm_android.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.open_autoglm_android.data.MemorySpaceRepository
import com.example.open_autoglm_android.data.PreferencesRepository
import com.example.open_autoglm_android.data.database.AppDatabase
import com.example.open_autoglm_android.data.database.MemoryAppEntity
import com.example.open_autoglm_android.data.database.ModelConfig
import com.example.open_autoglm_android.data.database.ModelConfigRepository
import com.example.open_autoglm_android.network.ModelClient
import com.example.open_autoglm_android.network.dto.ChatMessage
import com.example.open_autoglm_android.network.dto.ContentItem
import com.example.open_autoglm_android.network.dto.ImageUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

data class MemorySpaceUiState(
    val enabled: Boolean = false,
    val entries: List<MemoryAppEntity> = emptyList(),
    val isAnalyzing: Boolean = false,
    val analysisMessage: String? = null,
    val error: String? = null,
    val plannerModelLabel: String? = null,
    val executorModelLabel: String? = null,
    val lastUpdated: Long? = null
)

class MemorySpaceViewModel(application: Application) : AndroidViewModel(application) {
    private val preferencesRepository = PreferencesRepository(application)
    private val database = AppDatabase.getDatabase(application)
    private val memorySpaceRepository = MemorySpaceRepository(database.memoryAppDao())
    private val modelConfigRepository = ModelConfigRepository(database.modelConfigDao())

    private val _uiState = MutableStateFlow(MemorySpaceUiState())
    val uiState: StateFlow<MemorySpaceUiState> = _uiState.asStateFlow()

    private val defaultPlannerModelName = "glm-4.6v"

    init {
        viewModelScope.launch {
            preferencesRepository.memorySpaceEnabled.collect { enabled ->
                _uiState.value = _uiState.value.copy(enabled = enabled)
            }
        }
        viewModelScope.launch {
            memorySpaceRepository.memoryApps.collect { entries ->
                _uiState.value = _uiState.value.copy(
                    entries = entries,
                    lastUpdated = entries.maxOfOrNull { it.updatedAt }
                )
            }
        }
        viewModelScope.launch {
            combine(
                modelConfigRepository.allModelConfigs,
                preferencesRepository.plannerModelId,
                preferencesRepository.executorModelId,
                modelConfigRepository.selectedModelConfig
            ) { configs, plannerId, executorId, selected ->
                val planner = configs.firstOrNull { it.id == plannerId } ?: selected
                val executor = configs.firstOrNull { it.id == executorId } ?: selected
                planner to executor
            }.collect { pair ->
                _uiState.value = _uiState.value.copy(
                    plannerModelLabel = pair.first?.name,
                    executorModelLabel = pair.second?.name
                )
            }
        }
    }

    fun setMemorySpaceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveMemorySpaceEnabled(enabled)
        }
    }

    fun clearStatus() {
        _uiState.value = _uiState.value.copy(error = null, analysisMessage = null)
    }

    fun addOrUpdateEntry(
        appName: String,
        pageIndex: Int,
        alias: String?,
        folder: String?,
        tags: String?,
        note: String?
    ) {
        viewModelScope.launch {
            memorySpaceRepository.addOrUpdate(
                appName.trim(),
                pageIndex,
                alias,
                folder,
                tags,
                note,
                source = "manual"
            )
            _uiState.value = _uiState.value.copy(
                analysisMessage = "已保存 $appName 的记录",
                error = null,
                lastUpdated = System.currentTimeMillis()
            )
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            memorySpaceRepository.deleteEntry(id)
        }
    }

    fun processScreenshot(uri: Uri, pageIndex: Int) {
        if (_uiState.value.isAnalyzing) return
        viewModelScope.launch {
            if (!_uiState.value.enabled) {
                _uiState.value = _uiState.value.copy(error = "请先开启 memory_space 再上传截图")
                return@launch
            }
            _uiState.value = _uiState.value.copy(isAnalyzing = true, analysisMessage = null, error = null)
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    loadBitmapFromUri(uri)
                } ?: run {
                    _uiState.value = _uiState.value.copy(
                        error = "无法读取截图文件"
                    )
                    return@launch
                }

                val plannerConfig = resolvePlannerConfig()
                if (plannerConfig == null) {
                    _uiState.value = _uiState.value.copy(
                        error = "未找到可用的规划模型配置，请先在“模型配置”中新增 GLM-4.6V 配置并选择为规划模型。"
                    )
                    return@launch
                }

                val extracted = withContext(Dispatchers.IO) {
                    analyzeScreenshot(bitmap, plannerConfig, pageIndex)
                }

                memorySpaceRepository.replaceAll(extracted)
                _uiState.value = _uiState.value.copy(
                    analysisMessage = "已识别 ${extracted.size} 个应用并同步到 memory_space",
                    error = null,
                    lastUpdated = System.currentTimeMillis()
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "识别失败: ${e.message}"
                )
            } finally {
                _uiState.value = _uiState.value.copy(isAnalyzing = false)
            }
        }
    }

    private suspend fun resolvePlannerConfig(): ModelConfig? {
        val plannerId = preferencesRepository.getPlannerModelIdSync()
        return if (plannerId != null) {
            modelConfigRepository.getModelConfigById(plannerId)
        } else {
            modelConfigRepository.getSelectedModelConfigSync()
        }
    }

    private suspend fun analyzeScreenshot(bitmap: Bitmap, config: ModelConfig, pageIndexOverride: Int): List<MemoryAppEntity> {
        val snapshot = memorySpaceRepository.getAllOnce()
        val memorySummary = if (snapshot.isEmpty()) {
            "当前 memory_space 为空，请直接识别截图中的应用及所在页码。"
        } else {
            snapshot.joinToString("; ") { "${it.appName}@${it.pageIndex}" }
        }

        val systemPrompt = """
            你是手机桌面解析助手，任务是从截图里识别应用图标并给出所在页码。
            只输出 JSON，格式为 {"apps":[{"appName":"应用名称","pageIndex":页码,"folder":"文件夹(可选)","tags":"标签,逗号分隔","alias":"别名","note":"备注"}]}，页码从1开始。
            不要添加额外文字或解释。
        """.trimIndent()

        val userPrompt = """
            当前截图所在页码：$pageIndexOverride。若模型无法推断，以此页码为准。
            请识别这张手机主页面截图上的全部应用图标，并标记所在页码（从1开始），若有文件夹请标记文件夹名，若有别名/标签/备注也可填入。
            如果同一应用在已有 memory_space 里存在，请覆盖为最新信息。
            已有记忆: $memorySummary
        """.trimIndent()

        val base64Image = encodeBitmap(bitmap, quality = 80)
        val client = ModelClient(getApplication(), config.baseUrl, config.apiKey)
        val messages = listOf(
            ChatMessage(
                role = "system",
                content = listOf(ContentItem(type = "text", text = systemPrompt))
            ),
            ChatMessage(
                role = "user",
                content = listOf(
                    ContentItem(
                        type = "image_url",
                        imageUrl = ImageUrl(url = "data:image/jpeg;base64,$base64Image")
                    ),
                    ContentItem(
                        type = "text",
                        text = userPrompt
                    )
                )
            )
        )

        val raw = client.requestRaw(
            messages = messages,
            modelName = config.modelName.ifBlank { defaultPlannerModelName },
            maxTokens = 800
        )
        val parsed = parseAppsFromResponse(raw, pageIndexOverride)
        return parsed.ifEmpty { snapshot }
    }

    private fun parseAppsFromResponse(raw: String, pageIndexOverride: Int): List<MemoryAppEntity> {
        val cleaned = extractJson(raw) ?: return emptyList()
        val result = mutableListOf<MemoryAppEntity>()
        val json = JSONObject(cleaned)
        val apps = json.optJSONArray("apps") ?: return emptyList()
        for (i in 0 until apps.length()) {
            val obj = apps.optJSONObject(i) ?: continue
            val name = obj.optString("appName").ifBlank { obj.optString("name") }
            val page = obj.optInt("pageIndex", obj.optInt("page", pageIndexOverride)).coerceAtLeast(1)
            val folder = obj.optString("folder").takeIf { it.isNotBlank() }
            val tags = obj.optString("tags").takeIf { it.isNotBlank() }
            val alias = obj.optString("alias").takeIf { it.isNotBlank() }
            val note = obj.optString("note").takeIf { it.isNotBlank() }
            if (name.isNotBlank()) {
                result.add(
                    MemoryAppEntity(
                        appName = name.trim(),
                        pageIndex = page,
                        alias = alias,
                        folder = folder,
                        tags = tags,
                        note = note,
                        source = "vision"
                    )
                )
            }
        }
        return result
    }

    private fun extractJson(content: String): String? {
        val fenced = content.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        if (fenced.startsWith("{") && fenced.contains("}")) {
            return fenced.substring(0, fenced.lastIndexOf("}") + 1)
        }
        var startIndex = -1
        var braceCount = 0
        for (i in content.indices) {
            when (content[i]) {
                '{' -> {
                    if (startIndex == -1) startIndex = i
                    braceCount++
                }
                '}' -> {
                    braceCount--
                    if (braceCount == 0 && startIndex != -1) {
                        return content.substring(startIndex, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun encodeBitmap(bitmap: Bitmap, quality: Int): String {
        return ByteArrayOutputStream().use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            val byteArray = outputStream.toByteArray()
            Base64.encodeToString(byteArray, Base64.NO_WRAP)
        }
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        val resolver = getApplication<Application>().contentResolver
        return resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        }
    }
}
