package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DeviceTelemetry
import com.example.core.readDeviceTelemetry
import com.example.data.AiGenerationState
import com.example.data.DragSample
import com.example.data.LabChecklistStore
import com.example.data.PlayStyle
import com.example.data.PreGameChecklistItem
import com.example.data.SensitivityProfile
import com.example.data.ai.TrickAiService
import com.example.data.local.AppDatabase
import com.example.data.local.SensiRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"
const val TARGET_DRAG_SAMPLES = 3
const val MAX_DRAG_SAMPLES = 5

enum class AppTab {
    CALIBRATOR,
    RESULT,
    SAVED,
    LAB
}

data class CalibratorUiState(
    val selectedTab: AppTab = AppTab.CALIBRATOR,
    val device: DeviceTelemetry,
    val fireButtonSize: Int = 52,
    val playStyle: PlayStyle = PlayStyle.EQUILIBRADO,
    val dragSamples: List<DragSample> = emptyList(),
    val lastSample: DragSample? = null,
    val isFullScreenArenaOpen: Boolean = false,
    val aiState: AiGenerationState = AiGenerationState.Idle,
    val activeProfile: SensitivityProfile? = null,
    val isCurrentProfileSaved: Boolean = false,
    val checklistItems: List<PreGameChecklistItem> = emptyList(),
    val snackbarMessage: String? = null,
) {
    val canGenerateWithAi: Boolean
        get() = dragSamples.isNotEmpty() && aiState !is AiGenerationState.Loading

    val capaHits: Int
        get() = dragSamples.count { it.outcome.name.startsWith("CAPA") }

    val averageHitScore: Int
        get() = if (dragSamples.isEmpty()) 0 else dragSamples.map { it.hitScore }.average().toInt()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val aiService = TrickAiService()
    private val repository = SensiRepository(AppDatabase.getInstance(application).sensiDao())
    private val checklistStore = LabChecklistStore(application)

    private val initialDevice = readDeviceTelemetry(application)

    private val _uiState = MutableStateFlow(
        CalibratorUiState(
            device = initialDevice,
            checklistItems = loadInitialChecklist(),
        )
    )
    val uiState: StateFlow<CalibratorUiState> = _uiState.asStateFlow()

    val savedProfiles: StateFlow<List<SensitivityProfile>> = repository.savedProfiles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private fun loadInitialChecklist(): List<PreGameChecklistItem> = listOf(
        PreGameChecklistItem(
            id = "refresh_rate",
            title = "Taxa de atualização no máximo",
            description = "Defina ${initialDevice.refreshRateHz}Hz fixo nas configurações de tela para menor latência de puxada.",
            checked = checklistStore.isChecked("refresh_rate"),
        ),
        PreGameChecklistItem(
            id = "animations_off",
            title = "Reduzir escalas de animação",
            description = "Em Opções do Desenvolvedor, deixe janela e transição em 0.5x para resposta mais limpa.",
            checked = checklistStore.isChecked("animations_off"),
        ),
        PreGameChecklistItem(
            id = "pointer_speed",
            title = "Ajustar velocidade do ponteiro",
            description = "Sincronize com o valor indicado pela IA após calibrar seu botão de atirar.",
            checked = checklistStore.isChecked("pointer_speed"),
        ),
        PreGameChecklistItem(
            id = "game_mode",
            title = "Ativar Modo Jogo / Prioridade CPU",
            description = "Feche apps em segundo plano e bloqueie notificações antes de puxar a ranqueada.",
            checked = checklistStore.isChecked("game_mode"),
        ),
        PreGameChecklistItem(
            id = "screen_clean",
            title = "Tela seca e luvinha opcional",
            description = "Evite toque fantasma e arrasto travado limpando o vidro antes do treino de capa.",
            checked = checklistStore.isChecked("screen_clean"),
        ),
    )

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun updateFireButtonSize(size: Int) {
        _uiState.update { it.copy(fireButtonSize = size.coerceIn(30, 100)) }
    }

    fun selectPlayStyle(style: PlayStyle) {
        _uiState.update { it.copy(playStyle = style) }
    }

    fun setFullScreenArenaOpen(open: Boolean) {
        _uiState.update { it.copy(isFullScreenArenaOpen = open) }
    }

    fun recordDragSample(sample: DragSample) {
        _uiState.update { current ->
            val updated = (current.dragSamples + sample.copy(id = current.dragSamples.size + 1))
                .takeLast(MAX_DRAG_SAMPLES)
                .mapIndexed { idx, s -> s.copy(id = idx + 1) }
            current.copy(
                dragSamples = updated,
                lastSample = updated.lastOrNull(),
                aiState = if (current.aiState is AiGenerationState.Error) AiGenerationState.Idle else current.aiState,
            )
        }
    }

    fun clearDragSamples() {
        _uiState.update {
            it.copy(
                dragSamples = emptyList(),
                lastSample = null,
                aiState = AiGenerationState.Idle,
            )
        }
    }

    fun generateSensitivityWithAi() {
        val snapshot = _uiState.value
        if (snapshot.dragSamples.isEmpty()) {
            _uiState.update {
                it.copy(snackbarMessage = "Faça pelo menos 1 puxada no botão Trick antes de gerar com IA.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isFullScreenArenaOpen = false,
                    aiState = AiGenerationState.Loading("Conectando ao motor neural TrickSensi AI...")
                )
            }

            try {
                val profile = aiService.generateSensitivity(
                    device = snapshot.device,
                    fireButtonSize = snapshot.fireButtonSize,
                    playStyle = snapshot.playStyle,
                    samples = snapshot.dragSamples,
                    onStreamingProgress = { status ->
                        _uiState.update { current ->
                            if (current.aiState is AiGenerationState.Loading) {
                                current.copy(aiState = AiGenerationState.Loading(status))
                            } else {
                                current
                            }
                        }
                    }
                )

                _uiState.update {
                    it.copy(
                        aiState = AiGenerationState.Success(profile),
                        activeProfile = profile,
                        isCurrentProfileSaved = false,
                        selectedTab = AppTab.RESULT,
                        snackbarMessage = "Sensi 2026 calibrada pela IA com ${profile.accuracyScore}% de precisão!"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI calibration timed out", e)
                _uiState.update {
                    it.copy(
                        aiState = AiGenerationState.Error(
                            "A análise da IA demorou demais. Verifique sua conexão e tente novamente."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI calibration failed (${e::class.java.simpleName}): ${e.message}", e)
                val raw = e.message.orEmpty()
                val lower = raw.lowercase()
                val userMessage = when {
                    "app check" in lower || "403" in lower || "attestation" in lower || "recaptcha" in lower ->
                        "Falha de verificação de segurança (App Check) nesta instalação. Detalhe: ${raw.take(180)}"
                    "unknownhost" in lower || "unable to resolve host" in lower || "network" in lower || "connect" in lower ->
                        "Sem conexão com a internet para consultar a IA. Verifique Wi-Fi ou dados móveis e tente novamente."
                    "429" in lower || "quota" in lower || "resource_exhausted" in lower ->
                        "Limite temporário da IA atingido. Aguarde alguns segundos e tente novamente."
                    raw.isNotBlank() -> raw.take(220)
                    else -> "Falha ao conectar à IA do Firebase. Verifique sua internet e tente novamente."
                }
                _uiState.update {
                    it.copy(aiState = AiGenerationState.Error(userMessage))
                }
            }
        }
    }

    fun dismissAiError() {
        _uiState.update {
            if (it.aiState is AiGenerationState.Error) it.copy(aiState = AiGenerationState.Idle) else it
        }
    }

    fun updateActiveProfileValue(transform: (SensitivityProfile) -> SensitivityProfile) {
        _uiState.update { current ->
            val profile = current.activeProfile ?: return@update current
            current.copy(
                activeProfile = transform(profile),
                isCurrentProfileSaved = false,
            )
        }
    }

    fun saveActiveProfile() {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            repository.saveProfile(profile)
            _uiState.update {
                it.copy(
                    isCurrentProfileSaved = true,
                    snackbarMessage = "Perfil \"${profile.codename}\" salvo nos seus registros!"
                )
            }
        }
    }

    fun openSavedProfile(profile: SensitivityProfile) {
        _uiState.update {
            it.copy(
                activeProfile = profile,
                isCurrentProfileSaved = true,
                selectedTab = AppTab.RESULT,
            )
        }
    }

    fun deleteSavedProfile(id: Int) {
        viewModelScope.launch {
            repository.deleteProfile(id)
            _uiState.update { it.copy(snackbarMessage = "Perfil removido do histórico.") }
        }
    }

    fun toggleChecklistItem(id: String) {
        _uiState.update { current ->
            val updated = current.checklistItems.map { item ->
                if (item.id == id) {
                    val newValue = !item.checked
                    checklistStore.setChecked(id, newValue)
                    item.copy(checked = newValue)
                } else {
                    item
                }
            }
            current.copy(checklistItems = updated)
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
