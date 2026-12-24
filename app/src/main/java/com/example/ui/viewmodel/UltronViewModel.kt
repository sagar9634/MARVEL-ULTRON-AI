package com.example.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PrefKeys
import com.example.data.local.QuickShortcutEntity
import com.example.data.local.UltronDatabase
import com.example.data.local.UltronRepository
import com.example.device.AutomationResult
import com.example.device.DeviceAutomationController
import com.example.device.VoiceAssistantController
import com.example.device.VoiceStatus
import android.util.Log
import com.example.engine.AiRepository
import com.example.engine.CommandRouter
import com.example.engine.FirebaseAiRepository
import com.example.engine.StudyMode
import com.example.engine.StudySubject
import com.example.engine.UltronCommand
import com.example.engine.VolumeDirection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "UltronViewModel"

class UltronViewModel(application: Application) : AndroidViewModel(application) {

    private val database = UltronDatabase.getInstance(application)
    private val repository = UltronRepository(database.ultronDao())
    private val aiRepository: AiRepository = FirebaseAiRepository()
    val automation = DeviceAutomationController(application)

    private var activeVoiceRoute: VoiceTarget = VoiceTarget.CORE
    private var handsFreePendingRestart = false

    enum class VoiceTarget { CORE, STUDY }

    val voiceController: VoiceAssistantController = VoiceAssistantController(
        context = application,
        onFinalTranscript = { transcript ->
            when (activeVoiceRoute) {
                VoiceTarget.CORE -> handleUserInput(transcript, source = "voice")
                VoiceTarget.STUDY -> {
                    _uiState.update { it.copy(studyState = it.studyState.copy(prompt = transcript)) }
                    runStudyQuery(transcript)
                }
            }
        },
        onSpeechDone = {
            if (handsFreePendingRestart &&
                _uiState.value.settings.handsFreeEnabled &&
                _uiState.value.permissions.micGranted
            ) {
                handsFreePendingRestart = false
                viewModelScope.launch {
                    delay(450L)
                    if (_uiState.value.settings.handsFreeEnabled) {
                        voiceController.startListening()
                    }
                }
            }
        }
    )

    val voiceStatus: StateFlow<VoiceStatus> = voiceController.status

    private val _uiState = MutableStateFlow(UltronMainState())
    val uiState: StateFlow<UltronMainState> = _uiState.asStateFlow()

    init {
        observeLocalData()
        refreshTelemetryAndPermissions()
        refreshInstalledApps()
        seedWelcomeMessageIfEmpty()
    }

    private fun observeLocalData() {
        viewModelScope.launch {
            repository.messages.collect { list ->
                _uiState.update { it.copy(messages = list) }
            }
        }
        viewModelScope.launch {
            repository.preferences.collect { prefs ->
                val map = prefs.associate { it.key to it.value }
                _uiState.update { state ->
                    state.copy(
                        preferences = prefs,
                        settings = UltronSettingsState(
                            masterAutomationEnabled = map[PrefKeys.MASTER_AUTOMATION]?.toBooleanStrictOrNull() ?: true,
                            memoryConsentEnabled = map[PrefKeys.MEMORY_CONSENT]?.toBooleanStrictOrNull() ?: true,
                            ttsEnabled = map[PrefKeys.TTS_ENABLED]?.toBooleanStrictOrNull() ?: true,
                            handsFreeEnabled = map[PrefKeys.HANDS_FREE_ENABLED]?.toBooleanStrictOrNull() ?: false,
                            customBackendUrl = map[PrefKeys.CUSTOM_BACKEND_URL].orEmpty(),
                            userName = map[PrefKeys.USER_NAME].orEmpty(),
                            studyFocus = map[PrefKeys.STUDY_FOCUS].orEmpty()
                        )
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.favorites.collect { favs ->
                _uiState.update { it.copy(favorites = favs) }
            }
        }
        viewModelScope.launch {
            repository.shortcuts.collect { items ->
                _uiState.update { it.copy(shortcuts = items) }
            }
        }
        viewModelScope.launch {
            repository.studyNotes.collect { notes ->
                _uiState.update { it.copy(studyNotes = notes) }
            }
        }
    }

    private fun seedWelcomeMessageIfEmpty() {
        viewModelScope.launch {
            val existing = repository.getRecentMessages(1)
            if (existing.isEmpty()) {
                repository.addMessage(
                    role = "assistant",
                    content = "System online. Live AI core, voice recognition, device automation, and local memory are active. Try saying \"Turn on flashlight\", \"Open YouTube\", \"Tell me today's date\", \"Calculate 25 multiplied by 45\", or ask any question.",
                    source = "text",
                    actionBadge = "AI CORE ONLINE",
                    isOfflineSample = false
                )
            }
        }
    }

    fun refreshTelemetryAndPermissions() {
        val ctx = getApplication<Application>()
        val micGranted = ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        _uiState.update {
            it.copy(
                battery = automation.readBatteryTelemetry(),
                device = automation.readDeviceTelemetry(),
                volumePercent = automation.getMediaVolumePercent(),
                torchOn = automation.isTorchOn,
                permissions = PermissionSnapshot(
                    micGranted = micGranted,
                    notificationsGranted = notificationsGranted,
                    hasFlashHardware = automation.hasFlashlight(),
                    speechServiceAvailable = voiceController.isRecognitionAvailable
                )
            )
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(appsLoading = true) }
            val apps = automation.loadInstalledApps()
            _uiState.update { it.copy(installedApps = apps, appsLoading = false) }
        }
    }

    fun startVoice(target: VoiceTarget = VoiceTarget.CORE) {
        activeVoiceRoute = target
        handsFreePendingRestart = target == VoiceTarget.CORE && _uiState.value.settings.handsFreeEnabled
        voiceController.startListening()
    }

    fun stopVoice() {
        handsFreePendingRestart = false
        voiceController.stopListening()
        voiceController.stopSpeaking()
    }

    fun replaySpeech(text: String) {
        voiceController.speak(text)
    }

    fun clearFeedback() {
        _uiState.update { it.copy(lastFeedback = null) }
    }

    private fun postFeedback(msg: String) {
        _uiState.update { it.copy(lastFeedback = msg) }
    }

    fun handleUserInput(rawText: String, source: String = "text") {
        val clean = rawText.trim()
        if (clean.isEmpty()) return

        viewModelScope.launch {
            val settings = _uiState.value.settings
            if (settings.memoryConsentEnabled) {
                repository.addMessage(role = "user", content = clean, source = source)
            }
            _uiState.update { it.copy(coreState = CoreResponseState.Thinking) }

            val command = CommandRouter.parse(clean, _uiState.value.shortcuts)
            val replyText: String
            var actionBadge: String? = null
            var isOfflineSample = false

            when (command) {
                UltronCommand.WakeAck -> {
                    replyText = "Online and listening. Give me a command, a calculation, or a question."
                    actionBadge = "ACTIVE"
                }
                UltronCommand.TellDate -> {
                    replyText = "Today is ${automation.formattedDate()}."
                    actionBadge = "DATE"
                }
                UltronCommand.TellTime -> {
                    replyText = "The current time is ${automation.formattedTime()}."
                    actionBadge = "TIME"
                }
                is UltronCommand.Calculate -> {
                    replyText = "${command.result.expression} = ${command.result.formattedValue}"
                    actionBadge = "CALC"
                }
                UltronCommand.BatteryInfo -> {
                    val b = automation.readBatteryTelemetry()
                    _uiState.update { it.copy(battery = b) }
                    val chargeText = if (b.isCharging) "charging" else "discharging"
                    replyText = "Battery is at ${b.levelPercent}% ($chargeText), health: ${b.healthLabel}, temperature: ${b.temperatureC}°C."
                    actionBadge = "BATTERY ${b.levelPercent}%"
                }
                UltronCommand.DeviceInfo -> {
                    val d = automation.readDeviceTelemetry()
                    _uiState.update { it.copy(device = d) }
                    replyText = "${d.manufacturer} ${d.model} running Android ${d.androidVersion} (API ${d.sdkInt}). Available RAM: ${d.availableRamMb} MB / ${d.totalRamMb} MB."
                    actionBadge = "DEVICE INFO"
                }
                is UltronCommand.Flashlight -> {
                    val res = executeGated { automation.setTorch(command.enable) }
                    _uiState.update { it.copy(torchOn = automation.isTorchOn) }
                    replyText = res.message
                    actionBadge = res.badge
                }
                is UltronCommand.AdjustVolume -> {
                    val res = executeGated {
                        when (command.direction) {
                            VolumeDirection.UP -> automation.adjustMediaVolume(true)
                            VolumeDirection.DOWN -> automation.adjustMediaVolume(false)
                            VolumeDirection.MUTE -> automation.setMediaVolumePercent(0)
                            VolumeDirection.MAX -> automation.setMediaVolumePercent(100)
                        }
                    }
                    _uiState.update { it.copy(volumePercent = automation.getMediaVolumePercent()) }
                    replyText = res.message
                    actionBadge = res.badge
                }
                is UltronCommand.SetAlarm -> {
                    val res = executeGated { automation.setAlarm(command.hour, command.minute, command.label) }
                    replyText = res.message
                    actionBadge = res.badge
                }
                is UltronCommand.CreateReminder -> {
                    val res = executeGated { automation.createReminder(command.title) }
                    replyText = res.message
                    actionBadge = res.badge
                }
                UltronCommand.OpenCamera -> {
                    val res = executeGated { automation.openCamera() }
                    replyText = res.message; actionBadge = res.badge
                }
                UltronCommand.OpenDialer -> {
                    val res = executeGated { automation.openDialer() }
                    replyText = res.message; actionBadge = res.badge
                }
                UltronCommand.OpenMessages -> {
                    val res = executeGated { automation.openMessages() }
                    replyText = res.message; actionBadge = res.badge
                }
                UltronCommand.OpenSettings -> {
                    val res = executeGated { automation.openSettings() }
                    replyText = res.message; actionBadge = res.badge
                }
                UltronCommand.OpenWifiSettings -> {
                    val res = executeGated { automation.openWifiSettings() }
                    replyText = res.message; actionBadge = res.badge
                }
                UltronCommand.OpenBluetoothSettings -> {
                    val res = executeGated { automation.openBluetoothSettings() }
                    replyText = res.message; actionBadge = res.badge
                }
                is UltronCommand.OpenApp -> {
                    val res = executeGated {
                        automation.findAndLaunchApp(command.appQuery, _uiState.value.installedApps)
                    }
                    replyText = res.message; actionBadge = res.badge
                }
                is UltronCommand.RunShortcut -> {
                    val res = executeShortcutInternal(command.shortcut)
                    replyText = res.message; actionBadge = res.badge
                }
                is UltronCommand.AskAi -> {
                    try {
                        val history = if (settings.memoryConsentEnabled) {
                            repository.getRecentMessages(8)
                        } else emptyList()
                        val memorySummary = if (settings.memoryConsentEnabled) {
                            buildList {
                                if (settings.userName.isNotBlank()) add("Name: ${settings.userName}")
                                if (settings.studyFocus.isNotBlank()) add("Study focus: ${settings.studyFocus}")
                            }.joinToString(", ").ifBlank { null }
                        } else null

                        val aiReply = aiRepository.ask(
                            prompt = command.prompt,
                            history = history,
                            customBackendUrl = settings.customBackendUrl,
                            userMemorySummary = memorySummary,
                            onStreamChunk = { partial ->
                                _uiState.update { it.copy(coreState = CoreResponseState.Streaming(partial)) }
                            }
                        )
                        replyText = aiReply.text
                        actionBadge = aiReply.sourceLabel
                        isOfflineSample = aiReply.isOfflineSample
                    } catch (e: TimeoutCancellationException) {
                        Log.e(TAG, "AI chat request timed out", e)
                        val err = "AI request timed out. Please try again."
                        _uiState.update { it.copy(coreState = CoreResponseState.Error(err)) }
                        postFeedback(err)
                        return@launch
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        Log.e(TAG, "AI chat request failed", e)
                        val err = e.localizedMessage ?: "Failed to generate response."
                        _uiState.update { it.copy(coreState = CoreResponseState.Error(err)) }
                        postFeedback(err)
                        return@launch
                    }
                }
            }

            if (settings.memoryConsentEnabled) {
                repository.addMessage(
                    role = "assistant",
                    content = replyText,
                    source = source,
                    actionBadge = actionBadge,
                    isOfflineSample = isOfflineSample
                )
            }
            _uiState.update { it.copy(coreState = CoreResponseState.Idle) }

            if (settings.ttsEnabled) {
                handsFreePendingRestart = settings.handsFreeEnabled && source == "voice"
                voiceController.speak(replyText)
            }
        }
    }

    private fun executeGated(action: () -> AutomationResult): AutomationResult {
        if (!_uiState.value.settings.masterAutomationEnabled) {
            return AutomationResult(
                success = false,
                message = "Automation is paused by the Master Kill-Switch in Security.",
                badge = "LOCKED"
            )
        }
        return action()
    }

    // Direct Automation Actions for Automate Screen
    fun toggleTorch() {
        val res = executeGated { automation.setTorch(!automation.isTorchOn) }
        _uiState.update { it.copy(torchOn = automation.isTorchOn) }
        postFeedback(res.message)
    }

    fun setVolume(percent: Int) {
        val res = executeGated { automation.setMediaVolumePercent(percent) }
        _uiState.update { it.copy(volumePercent = automation.getMediaVolumePercent()) }
        if (!res.success) postFeedback(res.message)
    }

    fun stepVolume(increase: Boolean) {
        val res = executeGated { automation.adjustMediaVolume(increase) }
        _uiState.update { it.copy(volumePercent = automation.getMediaVolumePercent()) }
        postFeedback(res.message)
    }

    fun runDirectAutomation(label: String, block: () -> AutomationResult) {
        val res = executeGated(block)
        postFeedback(res.message)
        viewModelScope.launch {
            if (_uiState.value.settings.memoryConsentEnabled) {
                repository.addMessage(
                    role = "system",
                    content = res.message,
                    source = "text",
                    actionBadge = label
                )
            }
        }
    }

    // Study Mode Actions
    fun selectStudySubject(subject: StudySubject) {
        _uiState.update {
            it.copy(studyState = it.studyState.copy(subject = subject, savedConfirmation = false))
        }
    }

    fun selectStudyMode(mode: StudyMode) {
        _uiState.update {
            it.copy(studyState = it.studyState.copy(mode = mode, savedConfirmation = false))
        }
    }

    fun updateStudyPrompt(prompt: String) {
        _uiState.update { it.copy(studyState = it.studyState.copy(prompt = prompt)) }
    }

    fun runStudyQuery(overridePrompt: String? = null) {
        val current = _uiState.value.studyState
        val finalPrompt = (overridePrompt ?: current.prompt).trim()
            .ifBlank { "${current.subject.label} ${current.mode.label} core concepts" }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    studyState = it.studyState.copy(
                        isLoading = true,
                        prompt = finalPrompt,
                        errorMessage = null,
                        savedConfirmation = false,
                        selectedAnswers = emptyMap()
                    )
                )
            }
            try {
                val reply = aiRepository.study(
                    subject = current.subject,
                    mode = current.mode,
                    prompt = finalPrompt,
                    customBackendUrl = _uiState.value.settings.customBackendUrl,
                    onStreamChunk = { partial ->
                        _uiState.update {
                            it.copy(
                                studyState = it.studyState.copy(
                                    output = partial,
                                    sourceLabel = "STREAMING • ${current.subject.label.uppercase()}"
                                )
                            )
                        }
                    }
                )
                _uiState.update {
                    it.copy(
                        studyState = it.studyState.copy(
                            isLoading = false,
                            output = reply.text,
                            sourceLabel = reply.sourceLabel,
                            isOfflineSample = reply.isOfflineSample,
                            mcqs = reply.mcqs,
                            errorMessage = null
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Study request timed out", e)
                _uiState.update {
                    it.copy(
                        studyState = it.studyState.copy(
                            isLoading = false,
                            errorMessage = "Generation timed out. Please try again."
                        )
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e(TAG, "Study request failed", e)
                _uiState.update {
                    it.copy(
                        studyState = it.studyState.copy(
                            isLoading = false,
                            errorMessage = e.localizedMessage ?: "Study request failed."
                        )
                    )
                }
            }
        }
    }

    fun selectMcqOption(questionIndex: Int, optionIndex: Int) {
        _uiState.update { state ->
            val updated = state.studyState.selectedAnswers.toMutableMap().apply {
                put(questionIndex, optionIndex)
            }
            state.copy(studyState = state.studyState.copy(selectedAnswers = updated))
        }
    }

    fun saveCurrentStudyOutput() {
        val st = _uiState.value.studyState
        if (st.output.isBlank()) return
        viewModelScope.launch {
            repository.saveStudyNote(
                subject = st.subject.label,
                mode = st.mode.label,
                prompt = st.prompt,
                content = buildString {
                    append(st.output)
                    if (st.mcqs.isNotEmpty()) {
                        append("\n\nQuestions:\n")
                        st.mcqs.forEachIndexed { i, q ->
                            append("${i + 1}. ${q.question}\nAnswer: ${q.options.getOrNull(q.correctIndex)}\n")
                        }
                    }
                }
            )
            _uiState.update { it.copy(studyState = it.studyState.copy(savedConfirmation = true)) }
            postFeedback("Saved to local Study Notes.")
        }
    }

    fun deleteStudyNote(id: Long) {
        viewModelScope.launch {
            repository.deleteStudyNote(id)
            postFeedback("Study note deleted.")
        }
    }

    // Apps & Shortcuts
    fun updateAppSearch(query: String) {
        _uiState.update { it.copy(appSearchQuery = query) }
    }

    fun toggleFavoriteApp(packageName: String, label: String) {
        val already = _uiState.value.favorites.any { it.packageName == packageName }
        viewModelScope.launch {
            repository.toggleFavorite(packageName, label, already)
            postFeedback(if (already) "Removed $label from favorites." else "Pinned $label to favorites.")
        }
    }

    fun launchApp(packageName: String, label: String) {
        val res = executeGated { automation.launchPackage(packageName, label) }
        postFeedback(res.message)
    }

    fun addShortcut(title: String, voiceTrigger: String, actionType: String, payload: String) {
        if (title.isBlank() || voiceTrigger.isBlank() || payload.isBlank()) {
            postFeedback("Complete all shortcut fields first.")
            return
        }
        viewModelScope.launch {
            repository.addShortcut(title, voiceTrigger, actionType, payload)
            postFeedback("Shortcut \"$title\" saved.")
        }
    }

    fun deleteShortcut(id: Long) {
        viewModelScope.launch {
            repository.deleteShortcut(id)
            postFeedback("Shortcut removed.")
        }
    }

    fun executeShortcut(shortcut: QuickShortcutEntity) {
        if (shortcut.actionType == "PROMPT") {
            handleUserInput(shortcut.payload, source = "text")
            postFeedback("Executed prompt shortcut: ${shortcut.title}")
        } else {
            val res = executeShortcutInternal(shortcut)
            postFeedback(res.message)
        }
    }

    private fun executeShortcutInternal(shortcut: QuickShortcutEntity): AutomationResult {
        return when (shortcut.actionType) {
            "APP" -> executeGated {
                automation.findAndLaunchApp(shortcut.payload, _uiState.value.installedApps)
            }
            "SETTING" -> executeGated {
                when (shortcut.payload.lowercase()) {
                    "wifi" -> automation.openWifiSettings()
                    "bluetooth" -> automation.openBluetoothSettings()
                    else -> automation.openSettings()
                }
            }
            "AUTOMATION" -> executeGated {
                when (shortcut.payload.lowercase()) {
                    "torch_on" -> automation.setTorch(true)
                    "torch_off" -> automation.setTorch(false)
                    "camera" -> automation.openCamera()
                    "dialer" -> automation.openDialer()
                    "messages" -> automation.openMessages()
                    else -> automation.openSettings()
                }
            }
            else -> AutomationResult(true, "Triggered: ${shortcut.payload}", "SHORTCUT")
        }
    }

    // Security & Memory Preferences
    fun setSetting(key: String, value: Boolean) {
        viewModelScope.launch {
            repository.setPreference(key, value.toString(), category = "setting")
            if (key == PrefKeys.TTS_ENABLED && !value) {
                voiceController.stopSpeaking()
            }
            if (key == PrefKeys.HANDS_FREE_ENABLED && !value) {
                handsFreePendingRestart = false
            }
        }
    }

    fun saveTextPreference(key: String, value: String, category: String = "memory") {
        viewModelScope.launch {
            if (value.isBlank()) {
                repository.deletePreference(key)
            } else {
                repository.setPreference(key, value.trim(), category = category)
            }
            postFeedback("Saved locally.")
        }
    }

    fun clearConversationHistory() {
        viewModelScope.launch {
            repository.clearConversation()
            postFeedback("Local conversation history cleared.")
        }
    }

    fun deletePreferenceKey(key: String) {
        viewModelScope.launch {
            repository.deletePreference(key)
            postFeedback("Memory entry removed.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
