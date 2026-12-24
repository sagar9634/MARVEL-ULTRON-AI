package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoolSteel
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HudHairline
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ReactorAmber
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.UltronCrimson
import com.example.ui.viewmodel.UltronMainState
import com.example.ui.viewmodel.UltronViewModel

@Composable
fun AutomateScreen(
    state: UltronMainState,
    viewModel: UltronViewModel,
    onOpenSecurity: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAlarmDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    val enabled = state.settings.masterAutomationEnabled

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AUTOMATION HUD",
                        style = MaterialTheme.typography.headlineLarge,
                        color = PlatinumWhite
                    )
                    Text(
                        text = "ONE-TOUCH DEVICE CONTROLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MoltenOrange
                    )
                }
                IconButton(
                    onClick = { viewModel.refreshTelemetryAndPermissions() },
                    modifier = Modifier.testTag("refresh_telemetry_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh battery and device telemetry",
                        tint = MoltenOrange
                    )
                }
            }
        }

        if (!enabled) {
            item {
                HudCard(accentBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = UltronCrimson,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Automation Locked",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PlatinumWhite
                                )
                                Text(
                                    text = "Master Kill-Switch is active in Security.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoolSteel
                                )
                            }
                        }
                        TextButton(onClick = onOpenSecurity) {
                            Text("Enable", color = ReactorAmber)
                        }
                    }
                }
            }
        }

        // Live Battery & Device Telemetry Card
        item {
            HudCard(accentBorder = true) {
                SectionHeader(
                    title = "System Telemetry",
                    icon = Icons.Filled.Memory,
                    trailingText = if (state.battery.isCharging) "CHARGING" else "DISCHARGING"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (state.battery.isCharging) {
                                    Icons.Filled.BatteryChargingFull
                                } else {
                                    Icons.Filled.BatteryStd
                                },
                                contentDescription = null,
                                tint = if (state.battery.levelPercent > 20) TelemetryGreen else UltronCrimson,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${state.battery.levelPercent}%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PlatinumWhite
                            )
                        }
                        Text(
                            text = "Temp ${state.battery.temperatureC}°C • ${state.battery.healthLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolSteel
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${state.device.manufacturer} ${state.device.model}",
                            style = MaterialTheme.typography.titleSmall,
                            color = PlatinumWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Android ${state.device.androidVersion} (API ${state.device.sdkInt})",
                            style = MaterialTheme.typography.bodySmall,
                            color = ReactorAmber
                        )
                        Text(
                            text = "RAM ${state.device.availableRamMb}/${state.device.totalRamMb} MB",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolSteel
                        )
                    }
                }
            }
        }

        // Volume Control Card
        item {
            HudCard {
                SectionHeader(
                    title = "Media Volume",
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    trailingText = "${state.volumePercent}%"
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.stepVolume(false) },
                        enabled = enabled,
                        modifier = Modifier.testTag("volume_down_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                            contentDescription = "Decrease volume",
                            tint = if (enabled) MoltenOrange else CoolSteel
                        )
                    }
                    Slider(
                        value = state.volumePercent.toFloat(),
                        onValueChange = { viewModel.setVolume(it.toInt()) },
                        valueRange = 0f..100f,
                        enabled = enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = UltronCrimson,
                            activeTrackColor = MoltenOrange,
                            inactiveTrackColor = HudHairline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.stepVolume(true) },
                        enabled = enabled,
                        modifier = Modifier.testTag("volume_up_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Increase volume",
                            tint = if (enabled) MoltenOrange else CoolSteel
                        )
                    }
                }
            }
        }

        // One-Touch Action Tiles
        item {
            SectionHeader(
                title = "Quick Actions",
                icon = Icons.Filled.Settings,
                trailingText = if (enabled) "ARMED" else "PAUSED"
            )
        }

        item {
            val tiles = listOf(
                AutomationTileData(
                    title = if (state.torchOn) "Torch ON" else "Flashlight",
                    subtitle = if (state.permissions.hasFlashHardware) "Toggle rear LED" else "No flash unit",
                    icon = if (state.torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    active = state.torchOn,
                    tag = "tile_flashlight",
                    onClick = { viewModel.toggleTorch() }
                ),
                AutomationTileData(
                    title = "Camera",
                    subtitle = "Launch capture",
                    icon = Icons.Filled.CameraAlt,
                    tag = "tile_camera",
                    onClick = { viewModel.runDirectAutomation("CAMERA") { viewModel.automation.openCamera() } }
                ),
                AutomationTileData(
                    title = "Dialer",
                    subtitle = "Open phone pad",
                    icon = Icons.Filled.Phone,
                    tag = "tile_dialer",
                    onClick = { viewModel.runDirectAutomation("DIALER") { viewModel.automation.openDialer() } }
                ),
                AutomationTileData(
                    title = "Messages",
                    subtitle = "Open SMS app",
                    icon = Icons.AutoMirrored.Filled.Message,
                    tag = "tile_messages",
                    onClick = { viewModel.runDirectAutomation("MESSAGES") { viewModel.automation.openMessages() } }
                ),
                AutomationTileData(
                    title = "Set Alarm",
                    subtitle = "Schedule clock",
                    icon = Icons.Filled.Alarm,
                    tag = "tile_alarm",
                    onClick = { showAlarmDialog = true }
                ),
                AutomationTileData(
                    title = "Reminder",
                    subtitle = "Calendar event",
                    icon = Icons.Filled.EventNote,
                    tag = "tile_reminder",
                    onClick = { showReminderDialog = true }
                ),
                AutomationTileData(
                    title = "Wi-Fi",
                    subtitle = "Network panel",
                    icon = Icons.Filled.Wifi,
                    tag = "tile_wifi",
                    onClick = { viewModel.runDirectAutomation("WI-FI") { viewModel.automation.openWifiSettings() } }
                ),
                AutomationTileData(
                    title = "Bluetooth",
                    subtitle = "Paired devices",
                    icon = Icons.Filled.Bluetooth,
                    tag = "tile_bluetooth",
                    onClick = { viewModel.runDirectAutomation("BLUETOOTH") { viewModel.automation.openBluetoothSettings() } }
                ),
                AutomationTileData(
                    title = "Settings",
                    subtitle = "Android system",
                    icon = Icons.Filled.Settings,
                    tag = "tile_settings",
                    onClick = { viewModel.runDirectAutomation("SETTINGS") { viewModel.automation.openSettings() } }
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tiles.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            AutomationTile(
                                data = item,
                                enabled = enabled,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showAlarmDialog) {
        var hourText by remember { mutableStateOf("07") }
        var minText by remember { mutableStateOf("30") }
        var labelText by remember { mutableStateOf("Ultron Wake-Up") }
        AlertDialog(
            onDismissRequest = { showAlarmDialog = false },
            containerColor = GunmetalSurface,
            title = { Text("Set Alarm", color = PlatinumWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Hour (0-23)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { minText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Min (0-59)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Label") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = hourText.toIntOrNull() ?: 7
                        val m = minText.toIntOrNull() ?: 0
                        viewModel.runDirectAutomation("ALARM") {
                            viewModel.automation.setAlarm(h, m, labelText.ifBlank { "Ultron Alarm" })
                        }
                        showAlarmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAlarmDialog = false }) {
                    Text("Cancel", color = CoolSteel)
                }
            }
        )
    }

    if (showReminderDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            containerColor = GunmetalSurface,
            title = { Text("Create Reminder", color = PlatinumWhite) },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder title") },
                    placeholder = { Text("e.g. Revise DBMS normalization") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = title.trim().ifBlank { "Ultron Reminder" }
                        viewModel.runDirectAutomation("REMINDER") {
                            viewModel.automation.createReminder(clean)
                        }
                        showReminderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) {
                    Text("Cancel", color = CoolSteel)
                }
            }
        )
    }
}

private data class AutomationTileData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val active: Boolean = false,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun AutomationTile(
    data: AutomationTileData,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(enabled = enabled, onClick = data.onClick)
            .testTag(data.tag),
        shape = RoundedCornerShape(16.dp),
        color = when {
            !enabled -> GunmetalSurface.copy(alpha = 0.45f)
            data.active -> CrimsonContainer
            else -> GunmetalSurface.copy(alpha = 0.94f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                !enabled -> HudHairline.copy(alpha = 0.4f)
                data.active -> UltronCrimson
                else -> HudHairline
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (data.active) UltronCrimson else OrangeContainer.copy(alpha = 0.7f)
                ) {
                    Icon(
                        imageVector = data.icon,
                        contentDescription = null,
                        tint = if (data.active) PlatinumWhite else MoltenOrange,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                if (data.active) {
                    StatusPill(label = "ON", dotColor = TelemetryGreen)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = data.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) PlatinumWhite else CoolSteel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CoolSteel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
