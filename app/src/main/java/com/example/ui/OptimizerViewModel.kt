package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AntiLagFeatureId
import com.example.data.AntiLagFeatureState
import com.example.data.DeviceTelemetry
import com.example.data.GameAvailability
import com.example.data.GameVariant
import com.example.data.OptimizerRepository
import com.example.shizuku.ShizukuConnectionState
import com.example.shizuku.ShizukuManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface OptimizerUiEvent {
    data class ShowMessage(val message: String) : OptimizerUiEvent
    data class PromptInstallGame(val variant: GameVariant) : OptimizerUiEvent
}

data class OptimizerUiState(
    val shizuku: ShizukuConnectionState = ShizukuConnectionState(),
    val features: List<AntiLagFeatureState> = emptyList(),
    val games: List<GameAvailability> = emptyList(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val isActivatingAll: Boolean = false
)

class OptimizerViewModel(application: Application) : AndroidViewModel(application) {

    private val shizukuManager = ShizukuManager(application.applicationContext)
    private val repository = OptimizerRepository(application.applicationContext, shizukuManager)

    private val _applyingIds = MutableStateFlow<Set<AntiLagFeatureId>>(emptySet())
    private val _commandLogs = MutableStateFlow<Map<AntiLagFeatureId, List<String>>>(emptyMap())
    private val _statusTexts = MutableStateFlow<Map<AntiLagFeatureId, String?>>(emptyMap())
    private val _games = MutableStateFlow<List<GameAvailability>>(emptyList())
    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    private val _isActivatingAll = MutableStateFlow(false)

    private val _uiState = MutableStateFlow(OptimizerUiState())
    val uiState: StateFlow<OptimizerUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<OptimizerUiEvent>()
    val events: SharedFlow<OptimizerUiEvent> = _events.asSharedFlow()

    init {
        shizukuManager.registerListeners()
        refreshEnvironment()

        viewModelScope.launch {
            combine(
                shizukuManager.state,
                repository.savedFeatureStatesFlow,
                _applyingIds,
                _commandLogs,
                _statusTexts
            ) { shizukuState, savedMap, applying, logs, statuses ->
                Triple(shizukuState, buildFeatures(savedMap, applying, logs, statuses), Unit)
            }.combine(
                combine(_games, _telemetry, _isActivatingAll) { games, telemetry, activatingAll ->
                    Triple(games, telemetry, activatingAll)
                }
            ) { left, right ->
                OptimizerUiState(
                    shizuku = left.first,
                    features = left.second,
                    games = right.first,
                    telemetry = right.second,
                    isActivatingAll = right.third
                )
            }.collect { combined ->
                _uiState.value = combined
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        shizukuManager.unregisterListeners()
    }

    fun refreshEnvironment() {
        shizukuManager.refreshStatus()
        _games.value = repository.checkInstalledGames()
        viewModelScope.launch {
            _telemetry.value = repository.readDeviceTelemetry()
        }
    }

    fun requestShizukuPermission() {
        shizukuManager.requestPermission()
    }

    fun openShizukuAppOrStore() {
        shizukuManager.openShizukuAppOrStore()
    }

    fun toggleFeature(featureId: AntiLagFeatureId, enable: Boolean) {
        if (_applyingIds.value.contains(featureId)) return
        viewModelScope.launch {
            applySingleFeature(featureId, enable)
        }
    }

    fun activateAllAntiLag() {
        if (_isActivatingAll.value) return
        viewModelScope.launch {
            _isActivatingAll.value = true
            var successCount = 0
            for (featureId in AntiLagFeatureId.entries) {
                if (applySingleFeature(featureId, enable = true)) {
                    successCount++
                }
            }
            _telemetry.value = repository.readDeviceTelemetry()
            _isActivatingAll.value = false
            if (successCount == AntiLagFeatureId.entries.size) {
                _events.emit(OptimizerUiEvent.ShowMessage("Все 3 модуля Антилаг активированы"))
            } else {
                _events.emit(OptimizerUiEvent.ShowMessage("Проверьте подключение Shizuku"))
            }
        }
    }

    private suspend fun applySingleFeature(
        featureId: AntiLagFeatureId,
        enable: Boolean
    ): Boolean {
        _applyingIds.update { it + featureId }
        val result = repository.applyAntiLagFeature(featureId, enable)
        var succeeded = false
        result.onSuccess { logs ->
            succeeded = true
            repository.saveFeatureState(featureId, enable)
            _commandLogs.update { it + (featureId to logs) }
            _statusTexts.update {
                it + (featureId to if (enable) "Применено через Shizuku" else "Восстановлено по умолчанию")
            }
            _telemetry.value = repository.readDeviceTelemetry()
        }.onFailure { err ->
            val msg = err.message ?: "Ошибка выполнения через Shizuku"
            _statusTexts.update { it + (featureId to msg) }
            _events.emit(OptimizerUiEvent.ShowMessage(msg))
            shizukuManager.refreshStatus()
        }
        _applyingIds.update { it - featureId }
        return succeeded
    }

    fun onLaunchGameClicked(variant: GameVariant) {
        viewModelScope.launch {
            val launched = repository.launchGame(variant)
            if (!launched) {
                _events.emit(OptimizerUiEvent.PromptInstallGame(variant))
            }
        }
    }

    fun openGameInPlayStore(variant: GameVariant) {
        repository.openGameInPlayStore(variant)
    }

    private fun buildFeatures(
        savedMap: Map<AntiLagFeatureId, Boolean>,
        applyingIds: Set<AntiLagFeatureId>,
        logs: Map<AntiLagFeatureId, List<String>>,
        statuses: Map<AntiLagFeatureId, String?>
    ): List<AntiLagFeatureState> {
        val app = getApplication<Application>()
        return listOf(
            AntiLagFeatureState(
                id = AntiLagFeatureId.NETWORK_AND_LATENCY,
                title = app.getString(R.string.antilag_1_title),
                description = app.getString(R.string.antilag_1_desc),
                badge = "0 MS ОТКЛИК",
                isEnabled = savedMap[AntiLagFeatureId.NETWORK_AND_LATENCY] ?: false,
                isApplying = applyingIds.contains(AntiLagFeatureId.NETWORK_AND_LATENCY),
                lastStatusText = statuses[AntiLagFeatureId.NETWORK_AND_LATENCY],
                executedCommands = logs[AntiLagFeatureId.NETWORK_AND_LATENCY].orEmpty()
            ),
            AntiLagFeatureState(
                id = AntiLagFeatureId.SMOOTH_FPS_BOOST,
                title = app.getString(R.string.antilag_2_title),
                description = app.getString(R.string.antilag_2_desc),
                badge = "ПЛАВНЫЙ FPS",
                isEnabled = savedMap[AntiLagFeatureId.SMOOTH_FPS_BOOST] ?: false,
                isApplying = applyingIds.contains(AntiLagFeatureId.SMOOTH_FPS_BOOST),
                lastStatusText = statuses[AntiLagFeatureId.SMOOTH_FPS_BOOST],
                executedCommands = logs[AntiLagFeatureId.SMOOTH_FPS_BOOST].orEmpty()
            ),
            AntiLagFeatureState(
                id = AntiLagFeatureId.RAM_AND_PRIORITY,
                title = app.getString(R.string.antilag_3_title),
                description = app.getString(R.string.antilag_3_desc),
                badge = "ЧИСТАЯ ОЗУ",
                isEnabled = savedMap[AntiLagFeatureId.RAM_AND_PRIORITY] ?: false,
                isApplying = applyingIds.contains(AntiLagFeatureId.RAM_AND_PRIORITY),
                lastStatusText = statuses[AntiLagFeatureId.RAM_AND_PRIORITY],
                executedCommands = logs[AntiLagFeatureId.RAM_AND_PRIORITY].orEmpty()
            )
        )
    }
}
