package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DragOutcome
import com.example.data.DragSample
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.VoltLime
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

private data class TouchPoint(val pos: Offset, val timeMs: Long)

private data class HitEffect(
    val outcome: DragOutcome,
    val hitScore: Int,
    val speedDpSec: Int,
    val angleDeg: Int,
    val distanceDp: Int,
)

@Composable
fun TrickButtonArena(
    fireButtonSize: Int,
    onSampleRecorded: (DragSample) -> Unit,
    modifier: Modifier = Modifier,
    arenaHeight: Dp = 330.dp,
    sampleCount: Int = 0,
    targetCount: Int = 3,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentSampleCount by rememberUpdatedState(sampleCount)
    val currentOnSampleRecorded by rememberUpdatedState(onSampleRecorded)

    val activeTrail = remember { mutableStateListOf<TouchPoint>() }
    val lastTrail = remember { mutableStateListOf<Offset>() }
    var isDragging by remember { mutableStateOf(false) }
    var currentPos by remember { mutableStateOf(Offset.Zero) }
    var liveSpeedDpSec by remember { mutableFloatStateOf(0f) }
    var liveDistanceDp by remember { mutableFloatStateOf(0f) }
    var liveAngleDeg by remember { mutableFloatStateOf(0f) }
    var lastEffect by remember { mutableStateOf<HitEffect?>(null) }

    val burstAnim = remember { Animatable(0f) }
    val infiniteTransition = rememberInfiniteTransition(label = "arena_fx")
    val radarRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_rot"
    )
    val guidePulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "guide_pulse"
    )

    // Button radius proportional to Free Fire scale 30..100
    val buttonRadiusPx = remember(fireButtonSize, density) {
        val dpVal = 24f + ((fireButtonSize - 30f) / 70f) * 26f
        with(density) { dpVal.dp.toPx() }
    }

    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(arenaHeight)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A1224),
                        VoidObsidian,
                        Color(0xFF0D0F1E),
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (isDragging) PlasmaCrimson else CyberCyan.copy(alpha = 0.7f),
                        CyberCyan.copy(alpha = 0.25f),
                        PlasmaCrimson.copy(alpha = 0.6f),
                    )
                ),
                shape = shape
            )
            .testTag("trick_button_arena")
            .pointerInput(fireButtonSize, density.density) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val startOffset = down.position
                    val startTime = down.uptimeMillis
                    activeTrail.clear()
                    activeTrail.add(TouchPoint(startOffset, startTime))
                    isDragging = true
                    currentPos = startOffset
                    liveSpeedDpSec = 0f
                    liveDistanceDp = 0f
                    liveAngleDeg = 0f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                    var peakSpeedDp = 0f
                    var lastOffset = startOffset
                    var lastTime = startTime
                    var completed = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null) break

                            val now = change.uptimeMillis
                            val pos = change.position
                            change.consume()

                            if (pos != lastOffset) {
                                val dtMs = now - lastTime
                                val stepDistDp = hypot(pos.x - lastOffset.x, pos.y - lastOffset.y) / density.density
                                if (dtMs >= 4L) {
                                    val instantSpeed = stepDistDp / (dtMs / 1000f)
                                    if (instantSpeed < 8000f) {
                                        peakSpeedDp = maxOf(peakSpeedDp, instantSpeed)
                                        liveSpeedDpSec = instantSpeed
                                    }
                                    lastTime = now
                                    lastOffset = pos
                                }
                                activeTrail.add(TouchPoint(pos, now))
                                currentPos = pos

                                val dyDp = (startOffset.y - pos.y) / density.density
                                val dxDp = (pos.x - startOffset.x) / density.density
                                liveDistanceDp = dyDp.coerceAtLeast(0f)
                                liveAngleDeg = Math.toDegrees(atan2(dxDp.toDouble(), dyDp.coerceAtLeast(1f).toDouble())).toFloat()
                            }

                            if (!change.pressed) {
                                completed = true
                                break
                            }
                        }

                        if (completed) {
                            val points = activeTrail.toList()
                            val endPoint = points.lastOrNull()?.pos ?: startOffset
                            val endTime = points.lastOrNull()?.timeMs ?: startTime
                            val durationMs = (endTime - startTime).coerceAtLeast(16L)
                            val dyPx = (startOffset.y - endPoint.y)
                            val dxPx = (endPoint.x - startOffset.x)
                            val dyDp = dyPx / density.density
                            val dxDp = dxPx / density.density

                            // Require a meaningful upward pull (> 22dp) to count as a Free Fire headshot drag
                            if (dyDp >= 22f) {
                                val avgSpeedDp = dyDp / (durationMs / 1000f)
                                val curveAngle = Math.toDegrees(
                                    atan2(dxDp.toDouble(), dyDp.coerceAtLeast(1f).toDouble())
                                ).toFloat()

                                val smoothness = calculateSmoothness(points)
                                val outcome = evaluateDragOutcome(
                                    distanceDp = dyDp,
                                    peakSpeedDp = peakSpeedDp.coerceAtLeast(avgSpeedDp),
                                    angleDeg = abs(curveAngle),
                                    fireButtonSize = fireButtonSize,
                                )
                                val hitScore = calculateHitScore(outcome, smoothness, abs(curveAngle))

                                lastTrail.clear()
                                lastTrail.addAll(points.map { it.pos })

                                val sample = DragSample(
                                    id = currentSampleCount + 1,
                                    distanceDp = dyDp,
                                    distancePx = dyPx,
                                    durationMs = durationMs,
                                    peakSpeedDpPerSec = peakSpeedDp.coerceAtLeast(avgSpeedDp),
                                    avgSpeedDpPerSec = avgSpeedDp,
                                    curveAngleDeg = curveAngle,
                                    smoothnessPercent = smoothness,
                                    outcome = outcome,
                                    hitScore = hitScore,
                                    trail = points.map { it.pos },
                                )

                                lastEffect = HitEffect(
                                    outcome = outcome,
                                    hitScore = hitScore,
                                    speedDpSec = sample.peakSpeedDpPerSec.roundToInt(),
                                    angleDeg = curveAngle.roundToInt(),
                                    distanceDp = dyDp.roundToInt(),
                                )

                                if (outcome == DragOutcome.CAPA_PERFEITO || outcome == DragOutcome.CAPA) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }

                                scope.launch {
                                    burstAnim.snapTo(0f)
                                    burstAnim.animateTo(1f, animationSpec = tween(720))
                                }

                                currentOnSampleRecorded(sample)
                            }
                        }
                    } finally {
                        isDragging = false
                        activeTrail.clear()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val targetHead = Offset(w * 0.5f, h * 0.21f)
            val buttonCenter = Offset(w * 0.5f, h * 0.78f)
            val burst = burstAnim.value

            // Background precision grid inside arena
            val gridStep = 28.dp.toPx()
            var gx = 0f
            while (gx <= w) {
                drawLine(CyberCyan.copy(alpha = 0.055f), Offset(gx, 0f), Offset(gx, h), 1f)
                gx += gridStep
            }
            var gy = 0f
            while (gy <= h) {
                drawLine(CyberCyan.copy(alpha = 0.055f), Offset(0f, gy), Offset(w, gy), 1f)
                gy += gridStep
            }

            // Upward calibrated lane markers (dashed rail)
            drawLine(
                color = CyberCyan.copy(alpha = 0.24f),
                start = Offset(buttonCenter.x, buttonCenter.y - buttonRadiusPx - 6.dp.toPx()),
                end = Offset(targetHead.x, targetHead.y + 28.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), -guidePulse * 44f),
            )

            // Animated upward chevron pulses when idle
            if (!isDragging) {
                for (i in 0..2) {
                    val phase = (guidePulse + i * 0.33f) % 1f
                    val chevronY = buttonCenter.y - buttonRadiusPx - 14.dp.toPx() - phase * (h * 0.34f)
                    val alpha = (1f - phase) * 0.65f
                    val cw = 12.dp.toPx()
                    val ch = 7.dp.toPx()
                    val path = Path().apply {
                        moveTo(buttonCenter.x - cw, chevronY + ch)
                        lineTo(buttonCenter.x, chevronY)
                        lineTo(buttonCenter.x + cw, chevronY + ch)
                    }
                    drawPath(
                        path = path,
                        color = CyberCyan.copy(alpha = alpha),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Holographic Free Fire target silhouette at top
            val bodyColor = CyberCyan.copy(alpha = 0.25f)
            // Shoulders / torso
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(targetHead.x - 28.dp.toPx(), targetHead.y + 22.dp.toPx()),
                size = Size(56.dp.toPx(), 40.dp.toPx()),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            drawRoundRect(
                color = CyberCyan.copy(alpha = 0.5f),
                topLeft = Offset(targetHead.x - 28.dp.toPx(), targetHead.y + 22.dp.toPx()),
                size = Size(56.dp.toPx(), 40.dp.toPx()),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Headshot hitbox color reaction
            val effect = lastEffect
            val headHitColor = when {
                isDragging && liveDistanceDp > 75f -> PlasmaCrimson
                burst > 0f && burst < 1f && effect != null -> when (effect.outcome) {
                    DragOutcome.CAPA_PERFEITO -> VoltLime
                    DragOutcome.CAPA -> CyberCyan
                    DragOutcome.PASSOU -> PlasmaCrimson
                    else -> SolarAmber
                }
                else -> PlasmaCrimson
            }

            // Expanding burst shockwave on target hit
            if (burst > 0f && burst < 1f) {
                val ringRadius = 24.dp.toPx() + burst * 54.dp.toPx()
                drawCircle(
                    color = headHitColor.copy(alpha = (1f - burst) * 0.85f),
                    radius = ringRadius,
                    center = targetHead,
                    style = Stroke(width = 3.dp.toPx() * (1f - burst) + 1f)
                )
            }

            // Rotating lock-on reticle around head
            rotate(degrees = radarRotation, pivot = targetHead) {
                drawArc(
                    color = headHitColor.copy(alpha = 0.8f),
                    startAngle = 0f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(targetHead.x - 30.dp.toPx(), targetHead.y - 30.dp.toPx()),
                    size = Size(60.dp.toPx(), 60.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = headHitColor.copy(alpha = 0.8f),
                    startAngle = 120f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(targetHead.x - 30.dp.toPx(), targetHead.y - 30.dp.toPx()),
                    size = Size(60.dp.toPx(), 60.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = headHitColor.copy(alpha = 0.8f),
                    startAngle = 240f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(targetHead.x - 30.dp.toPx(), targetHead.y - 30.dp.toPx()),
                    size = Size(60.dp.toPx(), 60.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Head circle fill + inner dot
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(headHitColor.copy(alpha = 0.55f), headHitColor.copy(alpha = 0.14f)),
                    center = targetHead,
                    radius = 22.dp.toPx()
                ),
                radius = 20.dp.toPx(),
                center = targetHead,
            )
            drawCircle(
                color = headHitColor,
                radius = 20.dp.toPx(),
                center = targetHead,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(color = Color.White, radius = 3.dp.toPx(), center = targetHead)

            // Draw last completed trail faded out
            if (!isDragging && lastTrail.size >= 2) {
                val trailPath = Path().apply {
                    moveTo(lastTrail.first().x, lastTrail.first().y)
                    for (i in 1 until lastTrail.size) {
                        lineTo(lastTrail[i].x, lastTrail[i].y)
                    }
                }
                drawPath(
                    path = trailPath,
                    color = headHitColor.copy(alpha = 0.42f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Draw live blazing comet trail while dragging
            if (isDragging && activeTrail.size >= 2) {
                val trailPath = Path().apply {
                    moveTo(activeTrail.first().pos.x, activeTrail.first().pos.y)
                    for (i in 1 until activeTrail.size) {
                        lineTo(activeTrail[i].pos.x, activeTrail[i].pos.y)
                    }
                }
                // Glow outer trail
                drawPath(
                    path = trailPath,
                    brush = Brush.verticalGradient(listOf(PlasmaCrimson, CyberCyan)),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                    alpha = 0.28f
                )
                // Crisp inner beam
                drawPath(
                    path = trailPath,
                    brush = Brush.verticalGradient(listOf(Color.White, VoltLime, CyberCyan)),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
                // Finger reticle
                drawCircle(
                    color = VoltLime.copy(alpha = 0.35f),
                    radius = 20.dp.toPx(),
                    center = currentPos
                )
                drawCircle(
                    color = Color.White,
                    radius = 7.dp.toPx(),
                    center = currentPos
                )
            }

            // Draw scaled Botão de Atirar (Trick Button)
            val btnCenterDraw = if (isDragging) {
                val clampedX = buttonCenter.x + ((currentPos.x - buttonCenter.x) * 0.28f)
                val clampedY = (buttonCenter.y + ((currentPos.y - buttonCenter.y) * 0.32f))
                    .coerceIn(targetHead.y + 72.dp.toPx(), buttonCenter.y + 10.dp.toPx())
                Offset(clampedX, clampedY)
            } else {
                buttonCenter
            }
            val btnGlowColor = if (isDragging) PlasmaCrimson else CyberCyan
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(btnGlowColor.copy(alpha = 0.42f), Color.Transparent),
                    center = btnCenterDraw,
                    radius = buttonRadiusPx * 1.65f
                ),
                radius = buttonRadiusPx * 1.65f,
                center = btnCenterDraw,
            )
            // Rotating outer trick ring
            rotate(degrees = -radarRotation * 1.4f, pivot = btnCenterDraw) {
                drawArc(
                    color = btnGlowColor.copy(alpha = 0.85f),
                    startAngle = 0f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(
                        btnCenterDraw.x - (buttonRadiusPx + 6.dp.toPx()),
                        btnCenterDraw.y - (buttonRadiusPx + 6.dp.toPx())
                    ),
                    size = Size((buttonRadiusPx + 6.dp.toPx()) * 2f, (buttonRadiusPx + 6.dp.toPx()) * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = PlasmaCrimson.copy(alpha = 0.85f),
                    startAngle = 180f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(
                        btnCenterDraw.x - (buttonRadiusPx + 6.dp.toPx()),
                        btnCenterDraw.y - (buttonRadiusPx + 6.dp.toPx())
                    ),
                    size = Size((buttonRadiusPx + 6.dp.toPx()) * 2f, (buttonRadiusPx + 6.dp.toPx()) * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            // Button body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        btnGlowColor.copy(alpha = 0.45f),
                        Color(0xFF0A1426).copy(alpha = 0.92f)
                    ),
                    center = btnCenterDraw,
                    radius = buttonRadiusPx
                ),
                radius = buttonRadiusPx,
                center = btnCenterDraw,
            )
            drawCircle(
                color = if (isDragging) Color.White else btnGlowColor,
                radius = buttonRadiusPx,
                center = btnCenterDraw,
                style = Stroke(width = 2.4.dp.toPx())
            )
            // Inner crosshair emblem
            val crossSize = buttonRadiusPx * 0.42f
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(btnCenterDraw.x - crossSize, btnCenterDraw.y),
                end = Offset(btnCenterDraw.x + crossSize, btnCenterDraw.y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(btnCenterDraw.x, btnCenterDraw.y - crossSize),
                end = Offset(btnCenterDraw.x, btnCenterDraw.y + crossSize),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = PlasmaCrimson,
                radius = 4.dp.toPx(),
                center = btnCenterDraw,
            )
        }

        // Top HUD bar inside arena
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeonStatusBadge(
                text = if (isDragging) "LENDO TOQUE..." else "BOTÃO $fireButtonSize%",
                accent = if (isDragging) VoltLime else CyberCyan,
                pulsing = true,
            )
            NeonStatusBadge(
                text = "PUXADAS $sampleCount/$targetCount",
                accent = if (sampleCount >= targetCount) VoltLime else PlasmaCrimson,
            )
        }

        // Live floating hit outcome banner
        val effect = lastEffect
        if (isDragging) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VoidObsidian.copy(alpha = 0.78f))
                    .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${liveDistanceDp.roundToInt()}dp",
                    style = MaterialTheme.typography.labelLarge,
                    color = VoltLime,
                )
                Text(
                    text = "${liveSpeedDpSec.roundToInt()} dp/s",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberCyan,
                )
                Text(
                    text = "${liveAngleDeg.roundToInt()}°",
                    style = MaterialTheme.typography.labelMedium,
                    color = PlasmaCrimson,
                )
            }
        } else if (effect != null) {
            val accent = when (effect.outcome) {
                DragOutcome.CAPA_PERFEITO -> VoltLime
                DragOutcome.CAPA -> CyberCyan
                DragOutcome.PASSOU -> PlasmaCrimson
                else -> SolarAmber
            }
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(VoidObsidian.copy(alpha = 0.84f))
                    .border(1.2.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (effect.outcome.name.startsWith("CAPA")) Icons.Rounded.GpsFixed else Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${effect.outcome.label} • ${effect.hitScore}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = accent,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${effect.distanceDp}dp • ${effect.speedDpSec} dp/s • ${effect.angleDeg}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(VoidObsidian.copy(alpha = 0.7f))
                    .border(1.dp, CyberCyan.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Segure e puxe para cima dando capa",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun calculateSmoothness(points: List<TouchPoint>): Int {
    if (points.size < 4) return 85
    val xValues = points.map { it.pos.x }
    val meanX = xValues.average().toFloat()
    var variance = 0f
    var prevDx = 0f
    var reversals = 0
    for (i in 1 until points.size) {
        val dx = points[i].pos.x - points[i - 1].pos.x
        if (abs(dx) > 1.5f && abs(prevDx) > 1.5f && (dx > 0f) != (prevDx > 0f)) {
            reversals++
        }
        prevDx = dx
        variance += (xValues[i] - meanX) * (xValues[i] - meanX)
    }
    val stdDev = sqrt(variance / points.size)
    val penalty = (reversals * 4) + (stdDev * 0.45f).roundToInt()
    return (99 - penalty).coerceIn(58, 99)
}

private fun evaluateDragOutcome(
    distanceDp: Float,
    peakSpeedDp: Float,
    angleDeg: Float,
    fireButtonSize: Int,
): DragOutcome {
    // Smaller buttons need slightly higher speed/shorter drag; bigger buttons absorb more stroke
    val sizeFactor = 1f + ((55 - fireButtonSize) / 100f) * 0.35f
    val adjustedDist = distanceDp * sizeFactor

    return when {
        adjustedDist < 58f -> DragOutcome.CURTO
        adjustedDist > 210f && peakSpeedDp > 1450f -> DragOutcome.PASSOU
        peakSpeedDp < 240f -> DragOutcome.PEITO
        adjustedDist in 82f..178f && peakSpeedDp in 420f..1400f && angleDeg <= 24f -> DragOutcome.CAPA_PERFEITO
        angleDeg <= 38f && peakSpeedDp >= 260f -> DragOutcome.CAPA
        else -> DragOutcome.PEITO
    }
}

private fun calculateHitScore(outcome: DragOutcome, smoothness: Int, absAngle: Float): Int {
    val base = when (outcome) {
        DragOutcome.CAPA_PERFEITO -> 93
        DragOutcome.CAPA -> 84
        DragOutcome.PASSOU -> 69
        DragOutcome.CURTO -> 62
        DragOutcome.PEITO -> 58
    }
    val smoothBonus = ((smoothness - 75) * 0.22f).roundToInt()
    val angleBonus = if (absAngle <= 15f) 4 else if (absAngle <= 26f) 1 else -4
    return (base + smoothBonus + angleBonus).coerceIn(45, 99)
}
