package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.HearingDisabled
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.device.VoiceStatus
import com.example.ui.components.FormattedAiText
import com.example.ui.components.SoundWaveVisualizer
import com.example.ui.components.StatusPill
import com.example.ui.components.UltronReactor
import com.example.ui.theme.AlloySurfaceHigh
import com.example.ui.theme.CoolSteel
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HudHairline
import com.example.ui.theme.HudHairlineGlow
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ReactorAmber
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.UltronCrimson
import com.example.ui.viewmodel.CoreResponseState
import com.example.ui.viewmodel.UltronMainState

private val QUICK_PROMPTS = listOf(
    "Open YouTube",
    "Today's date",
    "Turn on flashlight",
    "Calculate 25 multiplied by 45",
    "Explain Java inheritance",
    "Battery status"
)

@Composable
fun CoreScreen(
    state: UltronMainState,
    voiceStatus: VoiceStatus,
    onMicClick: () -> Unit,
    onSendText: (String) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onReplaySpeech: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isThinking = state.coreState is CoreResponseState.Thinking ||
        state.coreState is CoreResponseState.Streaming

    LaunchedEffect(state.messages.size, state.coreState) {
        if (state.messages.isNotEmpty() || state.coreState is CoreResponseState.Streaming) {
            val target = (state.messages.size).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    val voiceLabel = when (voiceStatus) {
        is VoiceStatus.Listening -> "LISTENING ACTIVE"
        VoiceStatus.Speaking -> "SPEAKING OUTPUT"
        is VoiceStatus.Unavailable -> "VOICE UNAVAILABLE"
        is VoiceStatus.Error -> "VOICE STANDBY"
        VoiceStatus.Ready -> if (isThinking) "PROCESSING QUERY" else "VOICE RECOGNITION READY"
    }

    val voiceDotColor = when (voiceStatus) {
        is VoiceStatus.Listening -> UltronCrimson
        VoiceStatus.Speaking -> MoltenOrange
        is VoiceStatus.Error, is VoiceStatus.Unavailable -> ReactorAmber
        VoiceStatus.Ready -> TelemetryGreen
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Futuristic HUD Telemetry Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ULTRON AI",
                    style = MaterialTheme.typography.displayMedium,
                    color = PlatinumWhite
                )
                Text(
                    text = "SYSTEM ONLINE • AI CORE ACTIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoltenOrange
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onToggleTts(!state.settings.ttsEnabled) },
                    modifier = Modifier.testTag("toggle_tts_button")
                ) {
                    Icon(
                        imageVector = if (state.settings.ttsEnabled) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Filled.VolumeOff
                        },
                        contentDescription = if (state.settings.ttsEnabled) "Mute voice replies" else "Enable voice replies",
                        tint = if (state.settings.ttsEnabled) MoltenOrange else CoolSteel
                    )
                }
            }
        }

        // Scrollable core dashboard + chat timeline
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            item(key = "reactor_hud") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(label = voiceLabel, dotColor = voiceDotColor)
                        FilterChip(
                            selected = state.settings.handsFreeEnabled,
                            onClick = { onToggleHandsFree(!state.settings.handsFreeEnabled) },
                            label = {
                                Text(
                                    text = if (state.settings.handsFreeEnabled) "HANDS-FREE ON" else "HANDS-FREE",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (state.settings.handsFreeEnabled) {
                                        Icons.Filled.Hearing
                                    } else {
                                        Icons.Outlined.HearingDisabled
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonContainer,
                                selectedLabelColor = PlatinumWhite,
                                selectedLeadingIconColor = MoltenOrange,
                                containerColor = AlloySurfaceHigh,
                                labelColor = CoolSteel
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = state.settings.handsFreeEnabled,
                                borderColor = HudHairline,
                                selectedBorderColor = UltronCrimson
                            ),
                            modifier = Modifier.testTag("hands_free_chip")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    UltronReactor(
                        voiceStatus = voiceStatus,
                        isThinking = isThinking,
                        handsFreeActive = state.settings.handsFreeEnabled,
                        onMicClick = onMicClick,
                        diameter = 196.dp
                    )

                    SoundWaveVisualizer(
                        voiceStatus = voiceStatus,
                        isThinking = isThinking,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    AnimatedVisibility(visible = voiceStatus is VoiceStatus.Listening && voiceStatus.partialText.isNotBlank()) {
                        if (voiceStatus is VoiceStatus.Listening) {
                            Text(
                                text = "\"${voiceStatus.partialText}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ReactorAmber,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = voiceStatus is VoiceStatus.Error || voiceStatus is VoiceStatus.Unavailable) {
                        val msg = when (voiceStatus) {
                            is VoiceStatus.Error -> voiceStatus.message
                            is VoiceStatus.Unavailable -> voiceStatus.reason
                            else -> ""
                        }
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = ReactorAmber,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Quick Action Command Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(QUICK_PROMPTS) { prompt ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GunmetalSurface,
                                border = BorderStroke(1.dp, HudHairlineGlow),
                                modifier = Modifier
                                    .clickable { onSendText(prompt) }
                                    .testTag("quick_prompt_${prompt.lowercase().replace(" ", "_")}")
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PlatinumWhite,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (state.messages.isEmpty()) {
                item(key = "empty_chat") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Conversation log is empty. Tap the reactor mic or send a command.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolSteel
                        )
                    }
                }
            } else {
                items(state.messages, key = { it.id }) { message ->
                    ChatMessageBubble(
                        message = message,
                        onReplay = { onReplaySpeech(message.content) }
                    )
                }
            }

            when (val cs = state.coreState) {
                is CoreResponseState.Streaming -> {
                    item(key = "streaming_bubble") {
                        ChatMessageBubble(
                            message = ChatMessageEntity(
                                id = -1L,
                                role = "assistant",
                                content = cs.text,
                                actionBadge = "STREAMING"
                            ),
                            onReplay = { onReplaySpeech(cs.text) }
                        )
                    }
                }
                is CoreResponseState.Error -> {
                    item(key = "error_bubble") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, UltronCrimson),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = cs.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PlatinumWhite,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                else -> Unit
            }
        }

        // Bottom Text Command Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(
                        text = "Ask Ultron or issue a command...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolSteel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (draft.isNotBlank()) {
                            onSendText(draft)
                            draft = ""
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = UltronCrimson,
                    unfocusedBorderColor = HudHairline,
                    focusedContainerColor = GunmetalSurface,
                    unfocusedContainerColor = GunmetalSurface,
                    focusedTextColor = PlatinumWhite,
                    unfocusedTextColor = PlatinumWhite,
                    cursorColor = MoltenOrange
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_input")
            )

            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(UltronCrimson, MoltenOrange)
                        )
                    )
                    .clickable {
                        if (draft.isNotBlank()) {
                            onSendText(draft)
                            draft = ""
                        } else {
                            onMicClick()
                        }
                    }
                    .testTag("send_or_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (draft.isNotBlank()) Icons.AutoMirrored.Filled.Send else Icons.Filled.Mic,
                    contentDescription = if (draft.isNotBlank()) "Send command" else "Speak command",
                    tint = PlatinumWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    onReplay: () -> Unit
) {
    val isUser = message.role == "user"
    val isSystem = message.role == "system"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(if (isUser) 0.84f else 0.94f),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = when {
                isUser -> CrimsonContainer.copy(alpha = 0.88f)
                isSystem -> OrangeContainer.copy(alpha = 0.5f)
                else -> GunmetalSurface.copy(alpha = 0.95f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    isUser -> UltronCrimson.copy(alpha = 0.6f)
                    message.isOfflineSample -> MoltenOrange.copy(alpha = 0.55f)
                    else -> HudHairline
                }
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isUser) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = if (message.isOfflineSample) ReactorAmber else MoltenOrange,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = when {
                                isUser -> if (message.source == "voice") "YOU • VOICE" else "YOU"
                                isSystem -> "AUTOMATION LOG"
                                else -> "ULTRON"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) PlatinumWhite.copy(alpha = 0.85f) else MoltenOrange
                        )
                    }
                    if (!message.actionBadge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ObsidianVoid.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, HudHairlineGlow)
                        ) {
                            Text(
                                text = message.actionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ReactorAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (isUser) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PlatinumWhite
                    )
                } else {
                    FormattedAiText(rawText = message.content)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onReplay,
                            modifier = Modifier.testTag("replay_tts_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Replay,
                                contentDescription = "Speak response aloud",
                                tint = CoolSteel,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
