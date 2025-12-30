package com.example.open_autoglm_android.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.open_autoglm_android.data.PreferencesRepository
import com.example.open_autoglm_android.data.database.AppDatabase
import com.example.open_autoglm_android.data.database.ModelConfig
import com.example.open_autoglm_android.data.database.ModelConfigRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * 模型配置ViewModel，管理ModelConfigScreen的状态和逻辑
 */
class ModelConfigViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val modelConfigRepository = ModelConfigRepository(database.modelConfigDao())
    private val preferencesRepository = PreferencesRepository(application)

    data class ModelConfigUiState(
        val modelConfigs: List<ModelConfig> = emptyList(),
        val selectedModel: ModelConfig? = null,
        val plannerModelId: Long? = null,
        val executorModelId: Long? = null,
        val isLoading: Boolean = false
    )

    private val _uiState = MutableStateFlow(ModelConfigUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadModelConfigs()
    }

    private fun loadModelConfigs() {
        viewModelScope.launch {
            combine(
                modelConfigRepository.allModelConfigs,
                modelConfigRepository.selectedModelConfig,
                preferencesRepository.plannerModelId,
                preferencesRepository.executorModelId
            ) { configs, selected, plannerId, executorId ->
                ModelConfigUiState(
                    modelConfigs = configs,
                    selectedModel = selected,
                    plannerModelId = plannerId,
                    executorModelId = executorId
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun insertModelConfig(modelConfig: ModelConfig) {
        viewModelScope.launch {
            modelConfigRepository.insertModelConfig(modelConfig)
        }
    }

    fun updateModelConfig(modelConfig: ModelConfig) {
        viewModelScope.launch {
            modelConfigRepository.updateModelConfig(modelConfig)
        }
    }

    fun deleteModelConfig(modelConfig: ModelConfig) {
        viewModelScope.launch {
            modelConfigRepository.deleteModelConfig(modelConfig)
        }
    }

    fun selectModel(id: Long) {
        viewModelScope.launch {
            modelConfigRepository.selectModelById(id)
            preferencesRepository.saveExecutorModelId(id)
        }
    }

    fun selectPlanner(id: Long) {
        viewModelScope.launch {
            preferencesRepository.savePlannerModelId(id)
        }
    }

    fun selectExecutor(id: Long) {
        viewModelScope.launch {
            preferencesRepository.saveExecutorModelId(id)
            modelConfigRepository.selectModelById(id)
        }
    }

    fun getSelectedModel(): ModelConfig? {
        return _uiState.value.selectedModel
    }
}
