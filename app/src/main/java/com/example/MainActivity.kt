package com.example

import android.Manifest
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.device.VoiceStatus
import com.example.ui.navigation.UltronTab
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.AutomateScreen
import com.example.ui.screens.CoreScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.StudyScreen
import com.example.ui.theme.CoolSteel
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.MoltenOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.TitaniumDark
import com.example.ui.theme.UltronCrimson
import com.example.ui.theme.UltronTheme
import com.example.ui.viewmodel.UltronViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before UI, ViewModels, or any Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            UltronTheme {
                UltronAppRoot()
            }
        }
    }
}

@Composable
private fun UltronAppRoot(viewModel: UltronViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: UltronTab.CORE.route
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingVoiceTarget by remember { mutableStateOf<UltronViewModel.VoiceTarget?>(null) }
    var showMicRationale by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshTelemetryAndPermissions()
        val target = pendingVoiceTarget
        pendingVoiceTarget = null
        if (granted && target != null) {
            viewModel.startVoice(target)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshTelemetryAndPermissions()
    }

    // Refresh permissions & battery telemetry whenever returning from system Settings/Apps
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTelemetryAndPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.lastFeedback) {
        state.lastFeedback?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearFeedback()
        }
    }

    fun triggerVoice(target: UltronViewModel.VoiceTarget) {
        if (voiceStatus is VoiceStatus.Listening || voiceStatus is VoiceStatus.Speaking) {
            viewModel.stopVoice()
            return
        }
        if (state.permissions.micGranted) {
            viewModel.startVoice(target)
        } else {
            pendingVoiceTarget = target
            showMicRationale = true
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // Subtle metallic hexagonal HUD backdrop texture
        Image(
            painter = painterResource(id = R.drawable.img_hud_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.28f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.65f),
                            ObsidianVoid.copy(alpha = 0.42f),
                            ObsidianVoid.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = GunmetalSurface,
                            contentColor = PlatinumWhite,
                            actionColor = MoltenOrange
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = TitaniumDark.copy(alpha = 0.96f),
                            tonalElevation = 0.dp,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            UltronTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(UltronTab.CORE.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MoltenOrange,
                                        selectedTextColor = PlatinumWhite,
                                        indicatorColor = CrimsonContainer,
                                        unselectedIconColor = CoolSteel,
                                        unselectedTextColor = CoolSteel
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = TitaniumDark.copy(alpha = 0.96f),
                            modifier = Modifier.statusBarsPadding()
                        ) {
                            UltronTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(UltronTab.CORE.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MoltenOrange,
                                        selectedTextColor = PlatinumWhite,
                                        indicatorColor = CrimsonContainer,
                                        unselectedIconColor = CoolSteel,
                                        unselectedTextColor = CoolSteel
                                    )
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = UltronTab.CORE.route,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .imePadding()
                    ) {
                        composable(UltronTab.CORE.route) {
                            CoreScreen(
                                state = state,
                                voiceStatus = voiceStatus,
                                onMicClick = { triggerVoice(UltronViewModel.VoiceTarget.CORE) },
                                onSendText = { viewModel.handleUserInput(it, source = "text") },
                                onToggleTts = { viewModel.setSetting(com.example.data.local.PrefKeys.TTS_ENABLED, it) },
                                onToggleHandsFree = { viewModel.setSetting(com.example.data.local.PrefKeys.HANDS_FREE_ENABLED, it) },
                                onReplaySpeech = { viewModel.replaySpeech(it) }
                            )
                        }
                        composable(UltronTab.AUTOMATE.route) {
                            AutomateScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenSecurity = {
                                    navController.navigate(UltronTab.SECURITY.route) {
                                        popUpTo(UltronTab.CORE.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable(UltronTab.STUDY.route) {
                            StudyScreen(
                                state = state,
                                viewModel = viewModel,
                                onVoiceAsk = { triggerVoice(UltronViewModel.VoiceTarget.STUDY) }
                            )
                        }
                        composable(UltronTab.APPS.route) {
                            AppsScreen(state = state, viewModel = viewModel)
                        }
                        composable(UltronTab.SECURITY.route) {
                            SecurityScreen(
                                state = state,
                                viewModel = viewModel,
                                onRequestMicPermission = {
                                    pendingVoiceTarget = null
                                    showMicRationale = true
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMicRationale) {
        AlertDialog(
            onDismissRequest = {
                showMicRationale = false
                pendingVoiceTarget = null
            },
            containerColor = GunmetalSurface,
            title = { Text("Microphone Permission", color = PlatinumWhite) },
            text = {
                Text(
                    "Ultron AI uses Android's SpeechRecognizer to listen only when you tap the microphone button or enable optional hands-free mode. No audio is recorded in the background.",
                    color = CoolSteel
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMicRationale = false
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UltronCrimson)
                ) {
                    Text("Allow Mic")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMicRationale = false
                        pendingVoiceTarget = null
                    }
                ) {
                    Text("Not Now", color = CoolSteel)
                }
            }
        )
    }
}
