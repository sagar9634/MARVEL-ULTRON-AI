package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.QuickShortcutEntity
import com.example.device.InstalledAppItem
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlloySurfaceHigh
import com.example.ui.theme.CoolSteel
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HudHairline
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ReactorAmber
import com.example.ui.theme.UltronCrimson
import com.example.ui.viewmodel.UltronMainState
import com.example.ui.viewmodel.UltronViewModel

@Composable
fun AppsScreen(
    state: UltronMainState,
    viewModel: UltronViewModel,
    modifier: Modifier = Modifier
) {
    var showShortcutDialog by remember { mutableStateOf(false) }

    val favoriteSet = remember(state.favorites) {
        state.favorites.map { it.packageName }.toSet()
    }
    val filteredApps = remember(state.installedApps, state.appSearchQuery) {
        val q = state.appSearchQuery.trim()
        if (q.isEmpty()) state.installedApps
        else state.installedApps.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }
    val favoriteItems = remember(state.installedApps, favoriteSet) {
        state.installedApps.filter { it.packageName in favoriteSet }
    }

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
                        text = "APP LAUNCHER",
                        style = MaterialTheme.typography.headlineLarge,
                        color = PlatinumWhite
                    )
                    Text(
                        text = "${state.installedApps.size} DISCOVERED • VOICE READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MoltenOrange
                    )
                }
                Row {
                    IconButton(
                        onClick = { showShortcutDialog = true },
                        modifier = Modifier.testTag("add_shortcut_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Create custom shortcut",
                            tint = ReactorAmber
                        )
                    }
                    IconButton(
                        onClick = { viewModel.refreshInstalledApps() },
                        modifier = Modifier.testTag("refresh_apps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh installed applications",
                            tint = MoltenOrange
                        )
                    }
                }
            }
        }

        // Search field
        item {
            OutlinedTextField(
                value = state.appSearchQuery,
                onValueChange = { viewModel.updateAppSearch(it) },
                placeholder = { Text("Search installed apps...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = MoltenOrange)
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = UltronCrimson,
                    unfocusedBorderColor = HudHairline,
                    focusedContainerColor = GunmetalSurface,
                    unfocusedContainerColor = GunmetalSurface,
                    focusedTextColor = PlatinumWhite,
                    unfocusedTextColor = PlatinumWhite
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_search_input")
            )
        }

        // Pinned Favorites
        if (favoriteItems.isNotEmpty()) {
            item {
                SectionHeader(title = "Favorites", icon = Icons.Filled.Star, trailingText = "${favoriteItems.size} PINNED")
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favoriteItems, key = { "fav_${it.packageName}" }) { app ->
                        Surface(
                            modifier = Modifier
                                .width(88.dp)
                                .clickable { viewModel.launchApp(app.packageName, app.label) },
                            shape = RoundedCornerShape(14.dp),
                            color = GunmetalSurface,
                            border = BorderStroke(1.dp, MoltenOrange.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AppIconImage(drawable = app.icon, label = app.label, sizeDp = 40)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PlatinumWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Voice Shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Voice Shortcuts",
                    icon = Icons.Filled.Bolt,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { showShortcutDialog = true },
                    border = BorderStroke(1.dp, HudHairline)
                ) {
                    Text("New", color = ReactorAmber)
                }
            }
        }

        if (state.shortcuts.isEmpty()) {
            item {
                HudCard {
                    Text(
                        text = "No custom shortcuts yet. Add a voice phrase like \"study mode\" or \"launch browser\" to trigger apps, settings, or prompts instantly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolSteel
                    )
                }
            }
        } else {
            items(state.shortcuts, key = { "sc_${it.id}" }) { shortcut ->
                ShortcutRow(
                    shortcut = shortcut,
                    onRun = { viewModel.executeShortcut(shortcut) },
                    onDelete = { viewModel.deleteShortcut(shortcut.id) }
                )
            }
        }

        // All Discovered Applications
        item {
            SectionHeader(
                title = "All Applications",
                icon = Icons.Filled.Apps,
                trailingText = "${filteredApps.size}"
            )
        }

        if (state.appsLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = UltronCrimson)
                }
            }
        } else if (filteredApps.isEmpty()) {
            item {
                HudCard {
                    Text(
                        text = "No matching apps found. Try clearing your search or say \"Open Settings\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolSteel
                    )
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val isFav = app.packageName in favoriteSet
                InstalledAppRow(
                    app = app,
                    isFavorite = isFav,
                    onLaunch = { viewModel.launchApp(app.packageName, app.label) },
                    onToggleFav = { viewModel.toggleFavoriteApp(app.packageName, app.label) }
                )
            }
        }
    }

    if (showShortcutDialog) {
        var title by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf("") }
        var actionType by remember { mutableStateOf("PROMPT") }
        var payload by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showShortcutDialog = false },
            containerColor = GunmetalSurface,
            title = { Text("Create Shortcut", color = PlatinumWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Shortcut Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = trigger,
                        onValueChange = { trigger = it },
                        label = { Text("Voice Trigger Phrase") },
                        placeholder = { Text("e.g. night mode") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PROMPT", "APP", "AUTOMATION").forEach { type ->
                            FilterChip(
                                selected = actionType == type,
                                onClick = { actionType = type },
                                label = { Text(type, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OrangeContainer,
                                    selectedLabelColor = ReactorAmber
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = payload,
                        onValueChange = { payload = it },
                        label = {
                            Text(
                                when (actionType) {
                                    "APP" -> "App Name (e.g. YouTube)"
                                    "AUTOMATION" -> "torch_on / torch_off / camera / dialer"
                                    else -> "Command or Question"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addShortcut(title, trigger, actionType, payload)
                        showShortcutDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showShortcutDialog = false }) {
                    Text("Cancel", color = CoolSteel)
                }
            }
        )
    }
}

@Composable
private fun ShortcutRow(
    shortcut: QuickShortcutEntity,
    onRun: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRun),
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, HudHairline)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = ReactorAmber, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(shortcut.title, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                Text(
                    "Say \"${shortcut.voiceTrigger}\" • ${shortcut.actionType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolSteel
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete shortcut", tint = CoolSteel)
            }
        }
    }
}

@Composable
private fun InstalledAppRow(
    app: InstalledAppItem,
    isFavorite: Boolean,
    onLaunch: () -> Unit,
    onToggleFav: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onLaunch),
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, HudHairline)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(drawable = app.icon, label = app.label, sizeDp = 42)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = PlatinumWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolSteel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleFav,
                modifier = Modifier.testTag("fav_${app.packageName}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Unpin ${app.label}" else "Pin ${app.label} to favorites",
                    tint = if (isFavorite) ReactorAmber else CoolSteel
                )
            }
        }
    }
}

@Composable
private fun AppIconImage(drawable: Drawable?, label: String, sizeDp: Int) {
    val bitmap = remember(drawable) {
        drawable?.let { d ->
            runCatching {
                val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                d.setBounds(0, 0, canvas.width, canvas.height)
                d.draw(canvas)
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "$label icon",
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AlloySurfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MoltenOrange
            )
        }
    }
}
