package com.example.data.ai

import android.util.Log
import com.example.core.DeviceTelemetry
import com.example.data.DragSample
import com.example.data.PlayStyle
import com.example.data.SensitivityProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TAG = "TrickAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val sensitivitySchema = Schema.obj(
    properties = mapOf(
        "codename" to Schema.string(description = "Nome curto e futurista do perfil em português (2 a 3 palavras)"),
        "geral" to Schema.integer(description = "Sensibilidade Geral do Free Fire 2026 na escala de 0 a 200"),
        "redDot" to Schema.integer(description = "Sensibilidade Ponto Vermelho na escala de 0 a 200"),
        "mira2x" to Schema.integer(description = "Sensibilidade Mira 2X na escala de 0 a 200"),
        "mira4x" to Schema.integer(description = "Sensibilidade Mira 4X na escala de 0 a 200"),
        "awm" to Schema.integer(description = "Sensibilidade Mira AWM na escala de 0 a 200"),
        "olhadinha" to Schema.integer(description = "Sensibilidade Olhadinha na escala de 0 a 200"),
        "recommendedDpi" to Schema.integer(description = "DPI Android segura e recomendada entre 360 e 960"),
        "idealFireButtonSize" to Schema.integer(description = "Tamanho ideal do botão de atirar entre 32 e 80"),
        "pointerSpeed" to Schema.integer(description = "Velocidade do ponteiro do Android entre 1 e 10"),
        "accuracyScore" to Schema.integer(description = "Nota de calibração estimada entre 82 e 99"),
        "analysis" to Schema.string(description = "Análise direta e técnica em português (2 a 3 frases) sobre a puxada de capa real medida"),
        "tips" to Schema.array(
            items = Schema.string(),
            description = "Exatamente 3 dicas curtas e práticas em português para dar capa no Free Fire 2026"
        ),
    )
)

private fun buildSystemInstruction() = content {
    text(
        "Você é o motor neural de calibração TrickSensi AI especializado na atualização 2026 do Free Fire para Android. " +
            "Sua missão é analisar dados reais de toque (distância vertical em dp, velocidade de puxada em dp/s, ângulo/curva do dedo, suavidade), " +
            "tamanho do botão de atirar e hardware da tela (resolução, DPI nativa, taxa de atualização Hz) " +
            "para gerar a configuração perfeita na escala oficial de 0 a 200 (Geral, Ponto Vermelho, Mira 2X, Mira 4X, AWM, Olhadinha). " +
            "Regras: " +
            "- Sempre responda em Português do Brasil com tom gamer futurista, direto e técnico. " +
            "- Valores de sensibilidade devem fazer sentido real: se o usuário puxa muito rápido ou longo, reduza ligeiramente para evitar passar da cabeça; " +
            "se puxa curto ou devagar, eleve Geral/2X/4X para facilitar o capa. " +
            "- Nunca use valores idênticos genéricos; varie com base na telemetria real fornecida."
    )
}

class TrickAiService {
    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sensitivitySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = buildSystemInstruction(),
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = buildSystemInstruction(),
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateSensitivity(
        device: DeviceTelemetry,
        fireButtonSize: Int,
        playStyle: PlayStyle,
        samples: List<DragSample>,
        onStreamingProgress: (String) -> Unit = {},
    ): SensitivityProfile {
        val avgDist = samples.map { it.distanceDp }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
        val avgSpeed = samples.map { it.peakSpeedDpPerSec }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
        val avgAngle = samples.map { abs(it.curveAngleDeg) }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
        val avgSmooth = samples.map { it.smoothnessPercent }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
        val capaCount = samples.count { it.outcome.name.startsWith("CAPA") }

        val sampleDetails = samples.mapIndexed { idx, s ->
            "Puxada ${idx + 1}: dist=${s.distanceDp.roundToInt()}dp, tempo=${s.durationMs}ms, " +
                "velPico=${s.peakSpeedDpPerSec.roundToInt()}dp/s, angulo=${s.curveAngleDeg.roundToInt()}°, " +
                "suavidade=${s.smoothnessPercent}%, resultado=${s.outcome.label}"
        }.joinToString("\n")

        val prompt = """
            Gere a sensibilidade perfeita do Free Fire (nova atualização 2026, escala 0 a 200) para este jogador Android.

            DISPOSITIVO REAL:
            - Modelo: ${device.displayTitle} (Android ${device.androidVersion})
            - Tela: ${device.widthPx}x${device.heightPx}px (${device.aspectRatioLabel}, ~${device.screenInchesApprox}")
            - DPI nativa do sistema: ${device.densityDpi} dpi
            - Taxa de atualização: ${device.refreshRateHz} Hz
            - Touch slop: ${device.touchSlopPx} px

            CONFIGURAÇÃO DO JOGADOR:
            - Estilo de jogo: ${playStyle.label} (${playStyle.promptHint})
            - Tamanho atual do botão de atirar: $fireButtonSize%

            TELEMETRIA REAL DAS PUXADAS DE CAPA (${samples.size} testes, $capaCount capas simulados):
            - Média distância vertical: $avgDist dp
            - Média velocidade de pico: $avgSpeed dp/s
            - Média desvio/curva: $avgAngle°
            - Média suavidade do toque: $avgSmooth%
            Detalhes:
            $sampleDetails

            Calcule Geral, Ponto Vermelho, Mira 2X, Mira 4X, AWM e Olhadinha (todos de 0 a 200), DPI recomendada, tamanho ideal do botão, velocidade do ponteiro (1-10), análise personalizada da puxada e 3 dicas práticas.
        """.trimIndent()

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            onStreamingProgress("Calibrando Geral, 2X e 4X com IA...")
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    if (buffer.length > 180) {
                        onStreamingProgress("Otimizando DPI e curva de capa...")
                    } else if (buffer.length > 80) {
                        onStreamingProgress("Lendo telemetria da puxada...")
                    }
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("A IA retornou uma resposta vazia. Tente novamente.")
        }

        val json = try {
            JSONObject(jsonText)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse AI JSON response (${jsonText.length} chars)", e)
            throw IllegalStateException("Resposta incompleta da IA. Tente gerar novamente.")
        }
        val tipsArray = json.optJSONArray("tips")
        val tipsList = buildList {
            if (tipsArray != null) {
                for (i in 0 until tipsArray.length()) {
                    val tip = tipsArray.optString(i).trim()
                    if (tip.isNotEmpty()) add(tip)
                }
            }
        }

        return SensitivityProfile(
            codename = json.optString("codename", "CALIBRAÇÃO PRO 2026").ifBlank { "CALIBRAÇÃO PRO 2026" },
            deviceLabel = device.displayTitle,
            playStyle = playStyle.label,
            fireButtonSize = json.optInt("idealFireButtonSize", fireButtonSize).coerceIn(30, 100),
            geral = json.optInt("geral", 168).coerceIn(0, 200),
            redDot = json.optInt("redDot", 155).coerceIn(0, 200),
            mira2x = json.optInt("mira2x", 162).coerceIn(0, 200),
            mira4x = json.optInt("mira4x", 148).coerceIn(0, 200),
            awm = json.optInt("awm", 92).coerceIn(0, 200),
            olhadinha = json.optInt("olhadinha", 118).coerceIn(0, 200),
            recommendedDpi = json.optInt("recommendedDpi", 560).coerceIn(320, 1200),
            pointerSpeed = json.optInt("pointerSpeed", 7).coerceIn(1, 10),
            accuracyScore = json.optInt("accuracyScore", 94).coerceIn(60, 99),
            aiAnalysis = json.optString("analysis", "Calibração baseada na sua telemetria de toque."),
            tipsSerialized = tipsList.joinToString("||"),
            avgDragDistanceDp = avgDist,
            avgDragSpeedDpSec = avgSpeed,
            avgDragAngleDeg = avgAngle,
            refreshRateHz = device.refreshRateHz,
        )
    }
}
