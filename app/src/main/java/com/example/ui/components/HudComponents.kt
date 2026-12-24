package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlloySurfaceHigh
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HudHairline
import com.example.ui.theme.HudHairlineGlow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ReactorAmber
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.UltronCrimson

@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (accentBorder) {
        Brush.linearGradient(
            colors = listOf(UltronCrimson.copy(alpha = 0.7f), MoltenOrange.copy(alpha = 0.45f))
        )
    } else {
        Brush.linearGradient(
            colors = listOf(HudHairline, HudHairlineGlow.copy(alpha = 0.55f))
        )
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(width = 1.dp, brush = borderBrush, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface.copy(alpha = 0.92f),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    dotColor: Color = TelemetryGreen,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = AlloySurfaceHigh.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PlatinumWhite
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailingText: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MoltenOrange,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = PlatinumWhite
            )
        }
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = ReactorAmber
            )
        }
    }
}

@Composable
fun FirebaseAiNoticeBanner(
    modifier: Modifier = Modifier,
    text: String = "Live Gemini AI requires Firebase. Showing offline sample responses unless a custom backend URL is set in Security."
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = OrangeContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MoltenOrange.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "AI status notice",
                tint = ReactorAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = PlatinumWhite.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
fun FormattedAiText(
    rawText: String,
    modifier: Modifier = Modifier
) {
    val segments = splitCodeBlocks(rawText)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        segments.forEach { (isCode, content) ->
            if (isCode) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(1.dp, HudHairlineGlow)
                ) {
                    Text(
                        text = content,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = ReactorAmber,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (content.isNotBlank()) {
                Text(
                    text = content.replace("**", ""),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
                    color = PlatinumWhite
                )
            }
        }
    }
}

private fun splitCodeBlocks(raw: String): List<Pair<Boolean, String>> {
    val regex = Regex("```[a-zA-Z0-9]*\\n?([\\s\\S]*?)```")
    val result = mutableListOf<Pair<Boolean, String>>()
    var lastEnd = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastEnd) {
            val textPart = raw.substring(lastEnd, match.range.first).trim()
            if (textPart.isNotEmpty()) result.add(false to textPart)
        }
        val codePart = match.groupValues[1].trim()
        if (codePart.isNotEmpty()) result.add(true to codePart)
        lastEnd = match.range.last + 1
    }
    if (lastEnd < raw.length) {
        val tail = raw.substring(lastEnd).trim()
        if (tail.isNotEmpty()) result.add(false to tail)
    }
    if (result.isEmpty()) result.add(false to raw)
    return result
}
