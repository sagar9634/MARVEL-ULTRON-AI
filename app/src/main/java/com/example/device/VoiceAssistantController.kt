package com.example.device

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

sealed interface VoiceStatus {
    data object Ready : VoiceStatus
    data class Listening(val rmsLevel: Float = 0f, val partialText: String = "") : VoiceStatus
    data object Speaking : VoiceStatus
    data class Unavailable(val reason: String) : VoiceStatus
    data class Error(val message: String) : VoiceStatus
}

class VoiceAssistantController(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onSpeechDone: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false

    private val _status = MutableStateFlow<VoiceStatus>(VoiceStatus.Ready)
    val status: StateFlow<VoiceStatus> = _status.asStateFlow()

    val isRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context) { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale.US)
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setSpeechRate(0.98f)
                    tts?.setPitch(0.88f)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _status.value = VoiceStatus.Speaking
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                if (_status.value is VoiceStatus.Speaking) {
                                    _status.value = VoiceStatus.Ready
                                }
                                onSpeechDone()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                if (_status.value is VoiceStatus.Speaking) {
                                    _status.value = VoiceStatus.Ready
                                }
                                onSpeechDone()
                            }
                        }
                    })
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    fun startListening() {
        mainHandler.post {
            if (!isRecognitionAvailable) {
                _status.value = VoiceStatus.Unavailable("Speech recognition service unavailable on this device.")
                return@post
            }
            stopSpeaking()
            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                        setRecognitionListener(listener)
                    }
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _status.value = VoiceStatus.Listening(0f, "")
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                _status.value = VoiceStatus.Error(e.localizedMessage ?: "Failed to start microphone.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            if (_status.value is VoiceStatus.Listening) {
                _status.value = VoiceStatus.Ready
            }
        }
    }

    fun speak(text: String) {
        val clean = sanitizeForSpeech(text)
        if (!ttsReady || clean.isBlank()) {
            onSpeechDone()
            return
        }
        mainHandler.post {
            try {
                val utteranceId = UUID.randomUUID().toString()
                tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            } catch (_: Exception) {
                onSpeechDone()
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            runCatching { tts?.stop() }
            if (_status.value is VoiceStatus.Speaking) {
                _status.value = VoiceStatus.Ready
            }
        }
    }

    fun release() {
        mainHandler.post {
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
                speechRecognizer = null
            }
            runCatching {
                tts?.stop()
                tts?.shutdown()
                tts = null
            }
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), "Code block displayed on screen.")
            .replace(Regex("\\[Sample / Offline Response.*?\\]"), "")
            .replace("**", "")
            .replace("`", "")
            .replace("•", "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(550)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _status.value = VoiceStatus.Listening(0.08f, "")
        }

        override fun onBeginningOfSpeech() {
            _status.value = VoiceStatus.Listening(0.25f, "")
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
            val current = _status.value
            if (current is VoiceStatus.Listening) {
                _status.value = current.copy(rmsLevel = normalized)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            val current = _status.value
            if (current is VoiceStatus.Listening) {
                _status.value = current.copy(rmsLevel = 0.05f)
            }
        }

        override fun onError(error: Int) {
            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Speech service network error."
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Tap the mic to retry."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice engine busy. Try again."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                else -> "Voice recognition interrupted."
            }
            _status.value = VoiceStatus.Error(message)
        }

        override fun onResults(results: Bundle?) {
            val best = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
            _status.value = VoiceStatus.Ready
            if (!best.isNullOrEmpty()) {
                onFinalTranscript(best)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            val current = _status.value
            if (current is VoiceStatus.Listening && partial.isNotEmpty()) {
                _status.value = current.copy(partialText = partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
