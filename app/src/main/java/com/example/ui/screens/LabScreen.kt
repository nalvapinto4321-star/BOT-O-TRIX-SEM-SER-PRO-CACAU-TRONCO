package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DeviceTelemetry
import com.example.data.PreGameChecklistItem
import com.example.ui.components.NeonCard
import com.example.ui.components.NeonStatusBadge
import com.example.ui.components.StatMiniChip
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.VoltLime
import kotlin.math.roundToInt

@Composable
fun LabScreen(
    device: DeviceTelemetry,
    checklistItems: List<PreGameChecklistItem>,
    onToggleChecklist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val completedCount = checklistItems.count { it.checked }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 620.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Real Hardware Diagnostics
        item {
            NeonCard(glowColor = CyberCyan, borderAlpha = 0.62f) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            Icon(Icons.Rounded.Memory, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                            Text(
                                text = "SENSORES DA SUA TELA",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyberCyan,
                            )
                        }
                        NeonStatusBadge(text = "REAL", accent = VoltLime)
                    }

                    Text(
                        text = "${device.displayTitle} • Android ${device.androidVersion}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatMiniChip("TAXA TELA", "${device.refreshRateHz} Hz", VoltLime, Modifier.weight(1f))
                        StatMiniChip("DPI NATIVA", "${device.densityDpi}", CyberCyan, Modifier.weight(1f))
                        StatMiniChip("SLOP TOQUE", "${device.touchSlopPx} px", PlasmaCrimson, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatMiniChip("RESOLUÇÃO", "${device.widthPx}×${device.heightPx}", CyberCyan, Modifier.weight(1f))
                        StatMiniChip("PROPORÇÃO", device.aspectRatioLabel, SolarAmber, Modifier.weight(1f))
                    }
                }
            }
        }

        // Interactive Touch Response Rate Radar
        item {
            TouchSamplingRadarCard()
        }

        // Pre-Game Optimization Checklist
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CHECKLIST PRÉ-JOGO 2026",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NeonStatusBadge(
                    text = "$completedCount/${checklistItems.size}",
                    accent = if (completedCount == checklistItems.size) VoltLime else SolarAmber,
                )
            }
        }

        items(checklistItems, key = { it.id }) { item ->
            NeonCard(
                glowColor = if (item.checked) VoltLime else MaterialTheme.colorScheme.outline,
                borderAlpha = if (item.checked) 0.7f else 0.45f,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable { onToggleChecklist(item.id) }
                    .testTag("checklist_item_${item.id}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (item.checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (item.checked) VoltLime else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (item.checked) VoltLime else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TouchSamplingRadarCard() {
    val touchDots = remember { mutableStateListOf<Offset>() }
    var measuredHz by remember { mutableIntStateOf(0) }
    var peakHz by remember { mutableIntStateOf(0) }
    var isTouching by remember { mutableStateOf(false) }

    NeonCard(glowColor = PlasmaCrimson, borderAlpha = 0.55f) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = PlasmaCrimson, modifier = Modifier.size(20.dp))
                    Text(
                        text = "RADAR DE TOQUE (HZ)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonStatusBadge(text = "${measuredHz}Hz", accent = if (isTouching) VoltLime else CyberCyan)
                    NeonStatusBadge(text = "PICO ${peakHz}Hz", accent = PlasmaCrimson)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(VoidObsidian)
                    .border(1.dp, CyberCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .testTag("touch_radar_canvas")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            isTouching = true
                            touchDots.clear()
                            touchDots.add(down.position)
                            var sampleEvents = 0
                            val startMs = down.uptimeMillis

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change == null) break
                                    change.consume()

                                    sampleEvents += change.historical.size + 1
                                    val elapsedSec = ((change.uptimeMillis - startMs).coerceAtLeast(16L)) / 1000f
                                    val currentRate = (sampleEvents / elapsedSec).roundToInt().coerceIn(0, 480)
                                    measuredHz = currentRate
                                    if (currentRate > peakHz) peakHz = currentRate

                                    touchDots.add(change.position)
                                    if (touchDots.size > 48) touchDots.removeAt(0)

                                    if (!change.pressed) break
                                }
                            } finally {
                                isTouching = false
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 26.dp.toPx()
                    var x = 0f
                    while (x <= size.width) {
                        drawLine(CyberCyan.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = 0f
                    while (y <= size.height) {
                        drawLine(CyberCyan.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }

                    touchDots.forEachIndexed { idx, pt ->
                        val frac = (idx + 1f) / touchDots.size.coerceAtLeast(1)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(CyberCyan.copy(alpha = frac * 0.85f), Color.Transparent),
                                center = pt,
                                radius = (8f + frac * 14f).dp.toPx()
                            ),
                            radius = (8f + frac * 14f).dp.toPx(),
                            center = pt
                        )
                        if (idx == touchDots.lastIndex) {
                            drawCircle(
                                color = PlasmaCrimson,
                                radius = 14.dp.toPx(),
                                center = pt,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }
                if (touchDots.isEmpty()) {
                    Text(
                        text = "Deslize rápido aqui para testar a resposta real da tela",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}
