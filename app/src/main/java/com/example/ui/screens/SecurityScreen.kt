package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PrefKeys
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoolSteel
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HudHairline
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ReactorAmber
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.UltronCrimson
import com.example.ui.viewmodel.UltronMainState
import com.example.ui.viewmodel.UltronViewModel

@Composable
fun SecurityScreen(
    state: UltronMainState,
    viewModel: UltronViewModel,
    onRequestMicPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearDialog by remember { mutableStateOf(false) }
    var backendDraft by remember(state.settings.customBackendUrl) {
        mutableStateOf(state.settings.customBackendUrl)
    }
    var nameDraft by remember(state.settings.userName) {
        mutableStateOf(state.settings.userName)
    }
    var focusDraft by remember(state.settings.studyFocus) {
        mutableStateOf(state.settings.studyFocus)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Column {
                Text(
                    text = "SECURITY & MEMORY",
                    style = MaterialTheme.typography.headlineLarge,
                    color = PlatinumWhite
                )
                Text(
                    text = "PERMISSIONS • PRIVACY • LOCAL ROOM VAULT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoltenOrange
                )
            }
        }

        // Master Controls
        item {
            HudCard(accentBorder = true) {
                SectionHeader(title = "Control Switches", icon = Icons.Filled.Security)
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    title = "Master Automation Switch",
                    subtitle = "Disable to lock flashlight, volume, alarms, and app launches.",
                    checked = state.settings.masterAutomationEnabled,
                    onCheckedChange = { viewModel.setSetting(PrefKeys.MASTER_AUTOMATION, it) },
                    testTag = "switch_master_automation"
                )
                HorizontalDivider(color = HudHairline, modifier = Modifier.padding(vertical = 8.dp))
                ToggleRow(
                    title = "Local Memory Consent",
                    subtitle = "Save conversation history & preferences in Room on this device.",
                    checked = state.settings.memoryConsentEnabled,
                    onCheckedChange = { viewModel.setSetting(PrefKeys.MEMORY_CONSENT, it) },
                    testTag = "switch_memory_consent"
                )
                HorizontalDivider(color = HudHairline, modifier = Modifier.padding(vertical = 8.dp))
                ToggleRow(
                    title = "Spoken TTS Replies",
                    subtitle = "Read Ultron responses aloud via Android Text-to-Speech.",
                    checked = state.settings.ttsEnabled,
                    onCheckedChange = { viewModel.setSetting(PrefKeys.TTS_ENABLED, it) },
                    testTag = "switch_tts"
                )
                HorizontalDivider(color = HudHairline, modifier = Modifier.padding(vertical = 8.dp))
                ToggleRow(
                    title = "Continuous Hands-Free Loop",
                    subtitle = "Re-arm microphone after voice replies (uses more battery).",
                    checked = state.settings.handsFreeEnabled,
                    onCheckedChange = { viewModel.setSetting(PrefKeys.HANDS_FREE_ENABLED, it) },
                    testTag = "switch_hands_free"
                )
            }
        }

        // Permissions Center
        item {
            HudCard {
                SectionHeader(title = "Permissions Manager", icon = Icons.Filled.Mic)
                Spacer(modifier = Modifier.height(8.dp))
                PermissionRow(
                    icon = Icons.Filled.Mic,
                    title = "Microphone (RECORD_AUDIO)",
                    rationale = "Used only when you tap the mic or enable hands-free mode for speech commands.",
                    granted = state.permissions.micGranted,
                    onAction = onRequestMicPermission,
                    actionLabel = "Grant"
                )
                HorizontalDivider(color = HudHairline, modifier = Modifier.padding(vertical = 8.dp))
                PermissionRow(
                    icon = Icons.Filled.Notifications,
                    title = "Notifications (POST_NOTIFICATIONS)",
                    rationale = "Optional for assistant status alerts on Android 13+.",
                    granted = state.permissions.notificationsGranted,
                    onAction = onRequestNotificationPermission,
                    actionLabel = "Grant"
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { viewModel.runDirectAutomation("APP INFO") { viewModel.automation.openAppSettings() } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Android App Permission Settings", color = ReactorAmber)
                }
            }
        }

        // Optional Custom Backend Endpoint (Zero hardcoded secrets)
        item {
            HudCard {
                SectionHeader(title = "Optional AI Backend", icon = Icons.Filled.CloudQueue)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Leave blank to use local offline fallback. To connect a self-hosted Python/FastAPI backend, enter its HTTP(S) POST endpoint returning {\"reply\": \"...\"}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolSteel
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = backendDraft,
                    onValueChange = { backendDraft = it },
                    label = { Text("Custom Endpoint URL (Optional)") },
                    placeholder = { Text("https://your-server.example/chat") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UltronCrimson,
                        unfocusedBorderColor = HudHairline,
                        focusedTextColor = PlatinumWhite,
                        unfocusedTextColor = PlatinumWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.saveTextPreference(
                                PrefKeys.CUSTOM_BACKEND_URL,
                                backendDraft,
                                category = "setting"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save URL")
                    }
                    if (state.settings.customBackendUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                backendDraft = ""
                                viewModel.saveTextPreference(PrefKeys.CUSTOM_BACKEND_URL, "", category = "setting")
                            }
                        ) {
                            Text("Clear", color = CoolSteel)
                        }
                    }
                }
            }
        }

        // Local Memory Vault
        item {
            HudCard {
                SectionHeader(
                    title = "Memory Vault",
                    icon = Icons.Filled.Storage,
                    trailingText = "${state.messages.size} MSGS"
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Preferred Name (stored locally)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = focusDraft,
                    onValueChange = { focusDraft = it },
                    label = { Text("Study Focus (e.g. Java, DBMS, Laravel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.saveTextPreference(PrefKeys.USER_NAME, nameDraft, "memory")
                            viewModel.saveTextPreference(PrefKeys.STUDY_FOCUS, focusDraft, "memory")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoltenOrange),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Memory", color = PlatinumWhite)
                    }
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Icon(
                            Icons.Filled.DeleteForever,
                            contentDescription = null,
                            tint = UltronCrimson
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear Chat", color = UltronCrimson)
                    }
                }
            }
        }

        // Saved Study Notes
        if (state.studyNotes.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Saved Study Notes",
                    icon = Icons.Filled.Bookmark,
                    trailingText = "${state.studyNotes.size}"
                )
            }
            items(state.studyNotes, key = { "note_${it.id}" }) { note ->
                HudCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${note.subject} • ${note.mode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ReactorAmber
                            )
                            Text(
                                text = note.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                color = PlatinumWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { viewModel.deleteStudyNote(note.id) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete study note",
                                tint = CoolSteel
                            )
                        }
                    }
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolSteel,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = GunmetalSurface,
            title = { Text("Clear Conversation History?", color = PlatinumWhite) },
            text = {
                Text(
                    "All locally saved messages in Room Database will be permanently removed.",
                    color = CoolSteel
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearConversationHistory()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = CoolSteel)
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CoolSteel)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PlatinumWhite,
                checkedTrackColor = UltronCrimson,
                uncheckedThumbColor = CoolSteel,
                uncheckedTrackColor = HudHairline
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    rationale: String,
    granted: Boolean,
    onAction: () -> Unit,
    actionLabel: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = MoltenOrange)
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = PlatinumWhite)
            }
            StatusPill(
                label = if (granted) "GRANTED" else "REQUIRED",
                dotColor = if (granted) TelemetryGreen else UltronCrimson
            )
        }
        Text(rationale, style = MaterialTheme.typography.bodySmall, color = CoolSteel)
        if (!granted) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson)
            ) {
                Text(actionLabel)
            }
        }
    }
}
