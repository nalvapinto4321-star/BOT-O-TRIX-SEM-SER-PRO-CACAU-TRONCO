package com.example.data

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class PlayStyle(val label: String, val subtitle: String, val promptHint: String) {
    RUSH(
        label = "Rush / Curta",
        subtitle = "MP40, M1014 e capa colado",
        promptHint = "jogador agressivo de curta distância (SMG e Doze), priorizando subida rápida e geral alta"
    ),
    EQUILIBRADO(
        label = "Equilibrado",
        subtitle = "X1, Ranqueada e 4v4",
        promptHint = "jogador completo de ranqueada e 4v4, equilibrando controle de 2X/4X e puxada limpa de capa"
    ),
    LONGO(
        label = "Médio / Longo",
        subtitle = "AR, 2X, 4X e precisão",
        promptHint = "jogador tático de média e longa distância, priorizando mira firme 2X e 4X sem passar da cabeça"
    ),
    INSTAPLAYER(
        label = "Instaplayer",
        subtitle = "Movimentação ultra rápida",
        promptHint = "instaplayer de movimentação rápida com puxada curta e seca, gelo agachando e resposta imediata"
    )
}

enum class DragOutcome(val label: String) {
    CAPA_PERFEITO("CAPA PERFEITO"),
    CAPA("CAPA!"),
    PASSOU("PASSOU DA CABEÇA"),
    PEITO("PEITO"),
    CURTO("PUXADA CURTA"),
}

data class DragSample(
    val id: Int,
    val distanceDp: Float,
    val distancePx: Float,
    val durationMs: Long,
    val peakSpeedDpPerSec: Float,
    val avgSpeedDpPerSec: Float,
    val curveAngleDeg: Float,
    val smoothnessPercent: Int,
    val outcome: DragOutcome,
    val hitScore: Int,
    val trail: List<Offset> = emptyList(),
)

@Entity(tableName = "sensitivity_profiles")
data class SensitivityProfile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val codename: String,
    val deviceLabel: String,
    val playStyle: String,
    val fireButtonSize: Int,
    val geral: Int,
    val redDot: Int,
    val mira2x: Int,
    val mira4x: Int,
    val awm: Int,
    val olhadinha: Int,
    val recommendedDpi: Int,
    val pointerSpeed: Int,
    val accuracyScore: Int,
    val aiAnalysis: String,
    val tipsSerialized: String,
    val avgDragDistanceDp: Int,
    val avgDragSpeedDpSec: Int,
    val avgDragAngleDeg: Int,
    val refreshRateHz: Int,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val tips: List<String>
        get() = tipsSerialized.split("||").map { it.trim() }.filter { it.isNotEmpty() }

    fun toShareText(): String = buildString {
        appendLine("⚡ TRICKSENSI AI — FREE FIRE 2026")
        appendLine("Perfil: $codename ($playStyle)")
        appendLine("Celular: $deviceLabel • ${refreshRateHz}Hz")
        appendLine("Precisão IA: $accuracyScore%")
        appendLine("────────────────────────")
        appendLine("• Geral: $geral")
        appendLine("• Ponto Vermelho: $redDot")
        appendLine("• Mira 2X: $mira2x")
        appendLine("• Mira 4X: $mira4x")
        appendLine("• Mira AWM: $awm")
        appendLine("• Olhadinha: $olhadinha")
        appendLine("────────────────────────")
        appendLine("• DPI Recomendada: $recommendedDpi")
        appendLine("• Botão de Atirar: $fireButtonSize%")
        appendLine("• Vel. do Ponteiro: $pointerSpeed/10")
        appendLine("────────────────────────")
        appendLine("Análise IA: $aiAnalysis")
        if (tips.isNotEmpty()) {
            appendLine("Dicas 2026:")
            tips.forEachIndexed { idx, tip -> appendLine("${idx + 1}. $tip") }
        }
    }
}

sealed interface AiGenerationState {
    data object Idle : AiGenerationState
    data class Loading(val statusMessage: String) : AiGenerationState
    data class Success(val profile: SensitivityProfile) : AiGenerationState
    data class Error(val message: String) : AiGenerationState
}

data class PreGameChecklistItem(
    val id: String,
    val title: String,
    val description: String,
    val checked: Boolean,
)

class LabChecklistStore(context: Context) {
    private val prefs = context.getSharedPreferences("trick_sensi_lab_prefs", Context.MODE_PRIVATE)

    fun isChecked(key: String): Boolean = prefs.getBoolean(key, false)

    fun setChecked(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }
}
