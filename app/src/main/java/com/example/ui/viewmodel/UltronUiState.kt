package com.example.ui.viewmodel

import com.example.data.local.ChatMessageEntity
import com.example.data.local.FavoriteAppEntity
import com.example.data.local.QuickShortcutEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.UserPreferenceEntity
import com.example.device.BatteryTelemetry
import com.example.device.DeviceTelemetry
import com.example.device.InstalledAppItem
import com.example.engine.McqQuestion
import com.example.engine.StudyMode
import com.example.engine.StudySubject

sealed interface CoreResponseState {
    data object Idle : CoreResponseState
    data object Thinking : CoreResponseState
    data class Streaming(val text: String) : CoreResponseState
    data class Error(val message: String) : CoreResponseState
}

data class StudyResultState(
    val isLoading: Boolean = false,
    val subject: StudySubject = StudySubject.JAVA,
    val mode: StudyMode = StudyMode.TUTOR,
    val prompt: String = "",
    val output: String = "",
    val sourceLabel: String = "",
    val isOfflineSample: Boolean = false,
    val mcqs: List<McqQuestion> = emptyList(),
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val savedConfirmation: Boolean = false,
    val errorMessage: String? = null
)

data class UltronSettingsState(
    val masterAutomationEnabled: Boolean = true,
    val memoryConsentEnabled: Boolean = true,
    val ttsEnabled: Boolean = true,
    val handsFreeEnabled: Boolean = false,
    val customBackendUrl: String = "",
    val userName: String = "",
    val studyFocus: String = ""
)

data class PermissionSnapshot(
    val micGranted: Boolean = false,
    val notificationsGranted: Boolean = true,
    val hasFlashHardware: Boolean = false,
    val speechServiceAvailable: Boolean = false
)

data class UltronMainState(
    val messages: List<ChatMessageEntity> = emptyList(),
    val preferences: List<UserPreferenceEntity> = emptyList(),
    val favorites: List<FavoriteAppEntity> = emptyList(),
    val shortcuts: List<QuickShortcutEntity> = emptyList(),
    val studyNotes: List<StudyNoteEntity> = emptyList(),
    val installedApps: List<InstalledAppItem> = emptyList(),
    val appsLoading: Boolean = true,
    val appSearchQuery: String = "",
    val coreState: CoreResponseState = CoreResponseState.Idle,
    val studyState: StudyResultState = StudyResultState(),
    val settings: UltronSettingsState = UltronSettingsState(),
    val battery: BatteryTelemetry = BatteryTelemetry(),
    val device: DeviceTelemetry = DeviceTelemetry(),
    val volumePercent: Int = 50,
    val torchOn: Boolean = false,
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val lastFeedback: String? = null
)
