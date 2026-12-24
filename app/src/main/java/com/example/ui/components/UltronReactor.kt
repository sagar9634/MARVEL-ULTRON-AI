package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.device.VoiceStatus
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ReactorAmber
import com.example.ui.theme.UltronCrimson
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun UltronReactor(
    voiceStatus: VoiceStatus,
    isThinking: Boolean,
    handsFreeActive: Boolean,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 210.dp
) {
    val isListening = voiceStatus is VoiceStatus.Listening
    val isSpeaking = voiceStatus is VoiceStatus.Speaking
    val rmsTarget = when (voiceStatus) {
        is VoiceStatus.Listening -> voiceStatus.rmsLevel
        is VoiceStatus.Speaking -> 0.65f
        else -> if (isThinking) 0.45f else 0.12f
    }
    val smoothRms by animateFloatAsState(
        targetValue = rmsTarget,
        animationSpec = spring(stiffness = 260f, dampingRatio = 0.7f),
        label = "reactor_rms"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "ultron_reactor")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening || isThinking) 4200 else 12000, easing = LinearEasing)
        ),
        label = "outer_angle"
    )
    val midAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening || isThinking) 3100 else 8800, easing = LinearEasing)
        ),
        label = "mid_angle"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening || isSpeaking) 680 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_pulse"
    )

    val primaryGlow by animateColorAsState(
        targetValue = when {
            isListening -> UltronCrimson
            isSpeaking -> MoltenOrange
            isThinking -> ReactorAmber
            else -> UltronCrimson
        },
        animationSpec = tween(250),
        label = "primary_glow"
    )

    val secondaryRing by animateColorAsState(
        targetValue = when {
            isListening -> ReactorAmber
            handsFreeActive -> MoltenOrange
            else -> MoltenOrange.copy(alpha = 0.82f)
        },
        animationSpec = tween(250),
        label = "secondary_ring"
    )

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)
            val maxR = size.minDimension / 2f

            // Ambient radial reactor aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = (0.34f + smoothRms * 0.25f) * pulse.coerceAtMost(1.1f)),
                        secondaryRing.copy(alpha = 0.14f + smoothRms * 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Outer recessed metallic ring
            drawCircle(
                color = primaryGlow.copy(alpha = 0.25f),
                radius = maxR * 0.92f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Counter-rotating molten orange segmented HUD arcs
            val outerArcR = maxR * 0.86f
            val outerRectSize = Size(outerArcR * 2f, outerArcR * 2f)
            val outerTopLeft = Offset(center.x - outerArcR, center.y - outerArcR)
            rotate(degrees = outerAngle, pivot = center) {
                for (i in 0 until 4) {
                    drawArc(
                        color = secondaryRing,
                        startAngle = i * 90f + 12f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerRectSize,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Crimson calibration tick ring
            val tickInner = maxR * 0.72f
            val tickOuter = maxR * 0.79f
            for (i in 0 until 36) {
                val angleRad = (i * 10.0) * PI / 180.0
                val major = i % 3 == 0
                val r1 = if (major) tickInner - 3.dp.toPx() else tickInner
                val r2 = if (major) tickOuter + 2.dp.toPx() else tickOuter
                val start = Offset(
                    center.x + (r1 * cos(angleRad)).toFloat(),
                    center.y + (r1 * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (r2 * cos(angleRad)).toFloat(),
                    center.y + (r2 * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = if (major) primaryGlow.copy(alpha = 0.92f) else secondaryRing.copy(alpha = 0.4f),
                    start = start,
                    end = end,
                    strokeWidth = if (major) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner rotating crimson energy segments
            val innerArcR = maxR * 0.63f * (0.96f + smoothRms * 0.08f)
            val innerRectSize = Size(innerArcR * 2f, innerArcR * 2f)
            val innerTopLeft = Offset(center.x - innerArcR, center.y - innerArcR)
            rotate(degrees = midAngle, pivot = center) {
                for (i in 0 until 3) {
                    drawArc(
                        color = primaryGlow,
                        startAngle = i * 120f + 8f,
                        sweepAngle = 78f,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerRectSize,
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Glowing aperture ring just outside mic button
            val coreRingR = maxR * 0.49f * (0.98f + (pulse - 0.9f) * 0.15f)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(primaryGlow, secondaryRing, primaryGlow)
                ),
                radius = coreRingR,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Large central tactile microphone core button
        val micSize = 84.dp
        val icon = when {
            isListening -> Icons.Filled.Stop
            isSpeaking -> Icons.Filled.GraphicEq
            else -> Icons.Filled.Mic
        }
        val desc = when {
            isListening -> "Stop listening"
            isSpeaking -> "Stop speaking"
            else -> "Activate Ultron voice recognition"
        }
        Box(
            modifier = Modifier
                .size(micSize)
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (isListening) 0.95f else 0.72f),
                            ObsidianVoid.copy(alpha = 0.96f)
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(primaryGlow, secondaryRing)),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = ReactorAmber),
                    onClick = onMicClick
                )
                .testTag("central_mic_button")
                .semantics { contentDescription = desc },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PlatinumWhite,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}
