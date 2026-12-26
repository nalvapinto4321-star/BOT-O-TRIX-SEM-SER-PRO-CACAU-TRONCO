package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SensitivityProfile
import com.example.ui.components.NeonCard
import com.example.ui.components.NeonStatusBadge
import com.example.ui.components.RadialSensiGauge
import com.example.ui.components.StatMiniChip
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.VoltLime
import kotlin.math.roundToInt

@Composable
fun ResultScreen(
    profile: SensitivityProfile?,
    isSaved: Boolean,
    onCopyClick: (SensitivityProfile) -> Unit,
    onSaveClick: () -> Unit,
    onGoCalibrate: () -> Unit,
    onTweakProfile: ((SensitivityProfile) -> SensitivityProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFineTune by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        if (profile == null) {
            EmptyResultState(
                onGoCalibrate = onGoCalibrate,
                modifier = Modifier.align(Alignment.Center),
            )
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header Profile Card
            item {
                NeonCard(glowColor = VoltLime, borderAlpha = 0.7f, cornerRadius = 24.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        CyberCyan.copy(alpha = 0.14f),
                                        Color.Transparent,
                                        PlasmaCrimson.copy(alpha = 0.12f),
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NeonStatusBadge(text = "CALIBRADO • 2026", accent = VoltLime, pulsing = true)
                                Text(
                                    text = "${profile.accuracyScore}% PREC.",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VoltLime,
                                )
                            }
                            Text(
                                text = profile.codename.uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${profile.deviceLabel} • ${profile.refreshRateHz}Hz • ${profile.playStyle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatMiniChip(
                                    label = "DPI ANDROID",
                                    value = "${profile.recommendedDpi}",
                                    accent = CyberCyan,
                                    modifier = Modifier.weight(1f),
                                )
                                StatMiniChip(
                                    label = "BOTÃO",
                                    value = "${profile.fireButtonSize}%",
                                    accent = PlasmaCrimson,
                                    modifier = Modifier.weight(1f),
                                )
                                StatMiniChip(
                                    label = "PONTEIRO",
                                    value = "${profile.pointerSpeed}/10",
                                    accent = SolarAmber,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Star Sensi Gauges (Geral, 2X, 4X, Ponto Vermelho, AWM, Olhadinha)
            item {
                NeonCard(glowColor = CyberCyan, borderAlpha = 0.65f) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "SENSIBILIDADE FREE FIRE (0–200)",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyberCyan,
                            )
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        // Highlighted primary row: Geral, 2X, 4X
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            RadialSensiGauge(
                                label = "GERAL",
                                value = profile.geral,
                                accentColor = CyberCyan,
                                size = 104.dp,
                            )
                            RadialSensiGauge(
                                label = "MIRA 2X",
                                value = profile.mira2x,
                                accentColor = PlasmaCrimson,
                                size = 104.dp,
                            )
                            RadialSensiGauge(
                                label = "MIRA 4X",
                                value = profile.mira4x,
                                accentColor = VoltLime,
                                size = 104.dp,
                            )
                        }

                        // Secondary row: Ponto Vermelho, AWM, Olhadinha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            RadialSensiGauge(
                                label = "PONTO VERM.",
                                value = profile.redDot,
                                accentColor = CyberViolet,
                                size = 94.dp,
                            )
                            RadialSensiGauge(
                                label = "MIRA AWM",
                                value = profile.awm,
                                accentColor = SolarAmber,
                                size = 94.dp,
                            )
                            RadialSensiGauge(
                                label = "OLHADINHA",
                                value = profile.olhadinha,
                                accentColor = CyberCyan.copy(alpha = 0.8f),
                                size = 94.dp,
                            )
                        }
                    }
                }
            }

            // Action Buttons (Copy + Save)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onCopyClick(profile) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("copy_sensi_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = VoidObsidian,
                        ),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("COPIAR", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onSaveClick,
                        enabled = !isSaved,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("save_sensi_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, if (isSaved) VoltLime else PlasmaCrimson),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isSaved) VoltLime else PlasmaCrimson,
                            disabledContentColor = VoltLime,
                        ),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSaved) "SALVO" else "SALVAR",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // AI Analysis Card
            item {
                NeonCard(glowColor = CyberViolet, borderAlpha = 0.55f) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = CyberViolet,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "ANÁLISE NEURAL DA SUA PUXADA",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyberViolet,
                            )
                        }
                        Text(
                            text = profile.aiAnalysis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatMiniChip("DIST. MÉDIA", "${profile.avgDragDistanceDp}dp", CyberCyan, Modifier.weight(1f))
                            StatMiniChip("VELOCIDADE", "${profile.avgDragSpeedDpSec}dp/s", VoltLime, Modifier.weight(1f))
                            StatMiniChip("ÂNGULO", "${profile.avgDragAngleDeg}°", PlasmaCrimson, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Pro Tips 2026 Card
            if (profile.tips.isNotEmpty()) {
                item {
                    NeonCard(glowColor = SolarAmber, borderAlpha = 0.45f) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = SolarAmber,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "DICAS DE CAPA 2026",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SolarAmber,
                                )
                            }
                            profile.tips.forEachIndexed { idx, tip ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(VoidObsidian.copy(alpha = 0.55f))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(SolarAmber.copy(alpha = 0.18f))
                                            .border(1.dp, SolarAmber.copy(alpha = 0.6f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = SolarAmber,
                                        )
                                    }
                                    Text(
                                        text = tip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Fine Tune Toggle
            item {
                NeonCard(glowColor = CyberCyan, borderAlpha = 0.4f) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        TextButton(
                            onClick = { showFineTune = !showFineTune },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyberCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (showFineTune) "OCULTAR AJUSTE FINO" else "AJUSTE FINO MANUAL",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyberCyan,
                            )
                        }
                        AnimatedVisibility(visible = showFineTune) {
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FineTuneRow("Geral", profile.geral, CyberCyan) { v ->
                                    onTweakProfile { it.copy(geral = v) }
                                }
                                FineTuneRow("Mira 2X", profile.mira2x, PlasmaCrimson) { v ->
                                    onTweakProfile { it.copy(mira2x = v) }
                                }
                                FineTuneRow("Mira 4X", profile.mira4x, VoltLime) { v ->
                                    onTweakProfile { it.copy(mira4x = v) }
                                }
                                FineTuneRow("Botão de Atirar (%)", profile.fireButtonSize, SolarAmber, range = 30f..100f) { v ->
                                    onTweakProfile { it.copy(fireButtonSize = v) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FineTuneRow(
    label: String,
    value: Int,
    accent: Color,
    range: ClosedFloatingPointRange<Float> = 0f..200f,
    onChange: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value.toString(), style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = accent)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = accent.copy(alpha = 0.2f),
            ),
        )
    }
}

@Composable
private fun EmptyResultState(
    onGoCalibrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = 360.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(CyberCyan.copy(alpha = 0.14f))
                .border(1.5.dp, CyberCyan.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.GpsFixed,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(36.dp),
            )
        }
        Text(
            text = "NENHUMA SENSI GERADA",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Ajuste o tamanho do botão de atirar, faça suas puxadas de capa na aba Trick IA e gere sua configuração perfeita 2026.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onGoCalibrate,
            modifier = Modifier
                .heightIn(min = 52.dp)
                .testTag("empty_go_calibrate_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CyberCyan,
                contentColor = VoidObsidian,
            ),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("IR PARA O TRICK IA", style = MaterialTheme.typography.labelLarge)
        }
    }
}
