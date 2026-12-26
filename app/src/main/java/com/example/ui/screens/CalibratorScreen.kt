package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AiGenerationState
import com.example.data.DragOutcome
import com.example.data.DragSample
import com.example.data.PlayStyle
import com.example.ui.CalibratorUiState
import com.example.ui.TARGET_DRAG_SAMPLES
import com.example.ui.components.CyberBackground
import com.example.ui.components.NeonCard
import com.example.ui.components.NeonStatusBadge
import com.example.ui.components.TrickButtonArena
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.VoltLime
import kotlin.math.roundToInt

@Composable
fun CalibratorScreen(
    uiState: CalibratorUiState,
    onFireButtonSizeChange: (Int) -> Unit,
    onPlayStyleSelect: (PlayStyle) -> Unit,
    onSampleRecorded: (DragSample) -> Unit,
    onClearSamples: () -> Unit,
    onOpenFullScreen: () -> Unit,
    onCloseFullScreen: () -> Unit,
    onGenerateClick: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLoading = uiState.aiState is AiGenerationState.Loading

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Futuristic Hero Banner with generated cyber HUD image
            item {
                HeroBannerCard(
                    deviceName = uiState.device.displayTitle,
                    refreshRateHz = uiState.device.refreshRateHz,
                    densityDpi = uiState.device.densityDpi,
                )
            }

            // Fire Button Size Calibration Card
            item {
                FireButtonSizeCard(
                    fireButtonSize = uiState.fireButtonSize,
                    onFireButtonSizeChange = onFireButtonSizeChange,
                )
            }

            // Play Style selector
            item {
                PlayStyleSelector(
                    selected = uiState.playStyle,
                    onSelect = onPlayStyleSelect,
                )
            }

            // Star Feature: Super-Calibrated Trick Button Arena
            item {
                NeonCard(glowColor = CyberCyan, borderAlpha = 0.65f) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = "ARENA BOTÃO TRICK",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Faça 3 puxadas para cima simulando capa",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row {
                                if (uiState.dragSamples.isNotEmpty()) {
                                    IconButton(
                                        onClick = onClearSamples,
                                        modifier = Modifier.testTag("clear_samples_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Limpar puxadas",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onOpenFullScreen,
                                    modifier = Modifier.testTag("fullscreen_arena_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInFull,
                                        contentDescription = stringResource(R.string.cd_open_fullscreen),
                                        tint = CyberCyan,
                                    )
                                }
                            }
                        }

                        TrickButtonArena(
                            fireButtonSize = uiState.fireButtonSize,
                            onSampleRecorded = onSampleRecorded,
                            arenaHeight = 320.dp,
                            sampleCount = uiState.dragSamples.size,
                            targetCount = TARGET_DRAG_SAMPLES,
                        )

                        // Recorded drag telemetry chips
                        if (uiState.dragSamples.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NeonStatusBadge(
                                    text = "${uiState.capaHits} CAPA(S)",
                                    accent = VoltLime,
                                )
                                NeonStatusBadge(
                                    text = "MÉDIA ${uiState.averageHitScore}%",
                                    accent = CyberCyan,
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(uiState.dragSamples, key = { it.id }) { sample ->
                                    DragSampleChip(sample = sample)
                                }
                            }
                        }
                    }
                }
            }

            // Real AI Error Banner (transparent error propagation, zero mock data)
            if (uiState.aiState is AiGenerationState.Error) {
                item {
                    NeonCard(glowColor = PlasmaCrimson, borderAlpha = 0.85f) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = PlasmaCrimson,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Erro na calibração com IA",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PlasmaCrimson,
                                )
                                Text(
                                    text = uiState.aiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = onGenerateClick,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("Tentar novamente", color = VoltLime)
                                    }
                                    TextButton(
                                        onClick = onDismissError,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("Dispensar", color = CyberCyan)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Primary Generate with AI Button
            item {
                val buttonEnabled = uiState.canGenerateWithAi
                val loadingText = (uiState.aiState as? AiGenerationState.Loading)?.statusMessage
                Button(
                    onClick = onGenerateClick,
                    enabled = buttonEnabled && !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("generate_ai_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = VoidObsidian,
                        disabledContainerColor = CyberCyan.copy(alpha = 0.25f),
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = VoidObsidian,
                            strokeWidth = 2.4.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = loadingText ?: "Calibrando com IA...",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (uiState.dragSamples.isEmpty()) {
                                "PUXE O BOTÃO ACIMA PARA CALIBRAR"
                            } else {
                                "GERAR SENSI 2026 COM IA (${uiState.dragSamples.size}x)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Full-Screen Trick Calibration Overlay
        AnimatedVisibility(
            visible = uiState.isFullScreenArenaOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            FullScreenTrickArenaOverlay(
                fireButtonSize = uiState.fireButtonSize,
                sampleCount = uiState.dragSamples.size,
                onSampleRecorded = onSampleRecorded,
                onGenerateClick = onGenerateClick,
                onClose = onCloseFullScreen,
            )
        }
    }
}

@Composable
private fun HeroBannerCard(
    deviceName: String,
    refreshRateHz: Int,
    densityDpi: Int,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_cyber_aim_1798294566050)
    } else {
        null
    }

    NeonCard(
        glowColor = CyberCyan,
        borderAlpha = 0.72f,
        cornerRadius = 24.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            AsyncImage(
                model = R.drawable.img_hero_cyber_aim_1798294566050,
                contentDescription = stringResource(R.string.cd_hero_banner),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                VoidObsidian.copy(alpha = 0.35f),
                                VoidObsidian.copy(alpha = 0.58f),
                                VoidObsidian.copy(alpha = 0.94f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeonStatusBadge(
                        text = stringResource(R.string.hero_badge_update),
                        accent = PlasmaCrimson,
                    )
                    NeonStatusBadge(
                        text = stringResource(R.string.hero_badge_ai),
                        accent = VoltLime,
                        pulsing = true,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "TRICKSENSI AI",
                        style = MaterialTheme.typography.displayMedium.copy(
                            color = Color.White,
                            letterSpacing = 1.6.sp,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(VoidObsidian.copy(alpha = 0.72f))
                            .border(1.dp, CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "$deviceName • ${refreshRateHz}Hz • ${densityDpi}dpi",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FireButtonSizeCard(
    fireButtonSize: Int,
    onFireButtonSizeChange: (Int) -> Unit,
) {
    val presets = listOf(38, 48, 56, 66)

    NeonCard(glowColor = PlasmaCrimson, borderAlpha = 0.48f) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "BOTÃO DE ATIRAR",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Ajuste igual ao seu HUD no Free Fire",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(PlasmaCrimson.copy(alpha = 0.16f))
                        .border(1.dp, PlasmaCrimson.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "$fireButtonSize%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PlasmaCrimson,
                    )
                }
            }

            Slider(
                value = fireButtonSize.toFloat(),
                onValueChange = { onFireButtonSizeChange(it.roundToInt()) },
                valueRange = 30f..100f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fire_button_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = PlasmaCrimson,
                    activeTrackColor = PlasmaCrimson,
                    inactiveTrackColor = PlasmaCrimson.copy(alpha = 0.18f),
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    val selected = fireButtonSize == preset
                    Surface(
                        onClick = { onFireButtonSizeChange(preset) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("preset_button_$preset"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PlasmaCrimson.copy(alpha = 0.22f) else VoidObsidian.copy(alpha = 0.6f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selected) PlasmaCrimson else MaterialTheme.colorScheme.outline
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$preset%",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = if (selected) PlasmaCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayStyleSelector(
    selected: PlayStyle,
    onSelect: (PlayStyle) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "ESTILO DE CAPA",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(PlayStyle.entries) { style ->
                val isSelected = style == selected
                Surface(
                    onClick = { onSelect(style) },
                    modifier = Modifier
                        .heightIn(min = 58.dp)
                        .testTag("playstyle_${style.name.lowercase()}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) CyberCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) CyberCyan else MaterialTheme.colorScheme.outline,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) CyberCyan else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = style.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DragSampleChip(sample: DragSample) {
    val accent = when (sample.outcome) {
        DragOutcome.CAPA_PERFEITO -> VoltLime
        DragOutcome.CAPA -> CyberCyan
        DragOutcome.PASSOU -> PlasmaCrimson
        else -> SolarAmber
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(VoidObsidian.copy(alpha = 0.8f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(
            text = "#${sample.id} ${sample.outcome.label}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
        )
        Text(
            text = "${sample.distanceDp.roundToInt()}dp • ${sample.peakSpeedDpPerSec.roundToInt()}dp/s • ${sample.curveAngleDeg.roundToInt()}°",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun FullScreenTrickArenaOverlay(
    fireButtonSize: Int,
    sampleCount: Int,
    onSampleRecorded: (DragSample) -> Unit,
    onGenerateClick: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "CALIBRAÇÃO FULL-SCREEN",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CyberCyan,
                    )
                    Text(
                        text = "Espaço total para puxar capa longo ou rápido",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .testTag("close_fullscreen_arena"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_fullscreen),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                TrickButtonArena(
                    fireButtonSize = fireButtonSize,
                    onSampleRecorded = onSampleRecorded,
                    arenaHeight = 620.dp,
                    sampleCount = sampleCount,
                    targetCount = TARGET_DRAG_SAMPLES,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Button(
                onClick = onGenerateClick,
                enabled = sampleCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberCyan,
                    contentColor = VoidObsidian,
                ),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (sampleCount == 0) "FAÇA UMA PUXADA" else "CONCLUIR E GERAR COM IA ($sampleCount)",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
