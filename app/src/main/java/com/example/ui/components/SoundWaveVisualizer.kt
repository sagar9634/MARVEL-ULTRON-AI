package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.device.VoiceStatus
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.ReactorAmber
import com.example.ui.theme.UltronCrimson
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun SoundWaveVisualizer(
    voiceStatus: VoiceStatus,
    isThinking: Boolean,
    modifier: Modifier = Modifier
) {
    val active = voiceStatus is VoiceStatus.Listening || voiceStatus is VoiceStatus.Speaking || isThinking
    val rms = when (voiceStatus) {
        is VoiceStatus.Listening -> voiceStatus.rmsLevel.coerceIn(0.18f, 1f)
        is VoiceStatus.Speaking -> 0.72f
        else -> if (isThinking) 0.48f else 0.14f
    }

    val transition = rememberInfiniteTransition(label = "sound_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 950 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val barCount = 28
        val totalWidth = size.width
        val maxHeight = size.height
        val slotWidth = totalWidth / barCount
        val barWidth = (slotWidth * 0.56f).coerceAtLeast(3.dp.toPx())
        val mid = barCount / 2f
        val gradient = Brush.horizontalGradient(
            colors = listOf(MoltenOrange, UltronCrimson, ReactorAmber, UltronCrimson, MoltenOrange)
        )

        for (i in 0 until barCount) {
            val distanceFactor = 1f - (abs(i - mid) / mid).coerceIn(0f, 1f) * 0.65f
            val wave = abs(sin(phase + i * 0.45f))
            val heightFraction = (0.15f + wave * rms * 0.85f) * distanceFactor
            val barHeight = (maxHeight * heightFraction).coerceAtLeast(4.dp.toPx())
            val x = i * slotWidth + (slotWidth - barWidth) / 2f
            val y = (maxHeight - barHeight) / 2f

            drawRoundRect(
                brush = gradient,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                alpha = if (active) 0.92f else 0.42f
            )
        }
    }
}
