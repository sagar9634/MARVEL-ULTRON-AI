package com.example.engine

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class McqQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class AiReply(
    val text: String,
    val isOfflineSample: Boolean,
    val sourceLabel: String,
    val mcqs: List<McqQuestion> = emptyList()
)

enum class StudySubject(val label: String) {
    JAVA("Java"),
    PYTHON("Python"),
    PHP_LARAVEL("PHP & Laravel"),
    DBMS("DBMS"),
    MATHEMATICS("Mathematics")
}

enum class StudyMode(val label: String) {
    TUTOR("Tutor"),
    MCQ("MCQ Quiz"),
    SHORT_ANSWER("Short Answer"),
    LONG_ANSWER("Long Answer"),
    EXAM_PREP("Exam Prep"),
    INTERVIEW_PREP("Interview Prep"),
    NOTES("Notes"),
    CODE_EXPLAIN("Code Explain"),
    STEP_BY_STEP("Step-by-Step")
}

interface AiRepository {
    suspend fun ask(
        prompt: String,
        history: List<ChatMessageEntity>,
        customBackendUrl: String?,
        userMemorySummary: String?,
        onStreamChunk: (String) -> Unit = {}
    ): AiReply

    suspend fun study(
        subject: StudySubject,
        mode: StudyMode,
        prompt: String,
        customBackendUrl: String?,
        onStreamChunk: (String) -> Unit = {}
    ): AiReply
}

object McqParser {
    fun parseJson(raw: String): List<McqQuestion> {
        val trimmed = raw.trim()
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("questions") ?: return emptyList()
            else -> return emptyList()
        }
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val q = obj.optString("question").ifBlank { continue }
                val optsJson = obj.optJSONArray("options") ?: continue
                val opts = (0 until optsJson.length()).map { optsJson.optString(it) }
                if (opts.size < 2) continue
                val ans = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex)
                val exp = obj.optString("explanation", "")
                add(McqQuestion(q, opts, ans, exp))
            }
        }
    }
}

class FirebaseAiRepository : AiRepository {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val mcqSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief 1-sentence intro for the generated quiz"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear multiple choice question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index of the correct option (0-3)"),
                        "explanation" to Schema.string(description = "Short explanation why the answer is correct")
                    )
                ),
                description = "List of 4 to 5 MCQs on the requested topic"
            )
        )
    )

    private fun chatSystemInstruction(memorySummary: String?): Content = content("system") {
        text(
            buildString {
                append(
                    "You are ULTRON AI, a sharp, futuristic, helpful Android personal assistant. " +
                        "Respond clearly, accurately, and concisely. Use fenced code blocks for code. " +
                        "For math or programming questions, explain step by step."
                )
                if (!memorySummary.isNullOrBlank()) {
                    append(" User-approved local memory: ").append(memorySummary)
                }
            }
        )
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private fun createStudyTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content("system") {
                text(
                    "You are an expert computer science and mathematics tutor inside Ultron AI. " +
                        "Format code cleanly in fenced code blocks and keep explanations structured, accurate, and exam-ready."
                )
            }
        )

    private fun createMcqModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mcqSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content("system") {
                text("Generate accurate, university-level multiple choice questions with exactly 4 options each.")
            }
        )

    private val primaryStudyModel by lazy { createStudyTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackStudyModel by lazy { createStudyTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }
    private val primaryMcqModel by lazy { createMcqModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackMcqModel by lazy { createMcqModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun ask(
        prompt: String,
        history: List<ChatMessageEntity>,
        customBackendUrl: String?,
        userMemorySummary: String?,
        onStreamChunk: (String) -> Unit
    ): AiReply {
        val backend = customBackendUrl?.trim().orEmpty()
        if (backend.startsWith("http://") || backend.startsWith("https://")) {
            val remote = callCustomBackend(
                url = backend,
                prompt = prompt,
                system = "You are Ultron AI, a concise, intelligent Android personal assistant.",
                history = history
            )
            onStreamChunk(remote)
            return AiReply(text = remote, isOfflineSample = false, sourceLabel = "CUSTOM BACKEND")
        }

        val sys = chatSystemInstruction(userMemorySummary)
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)

        val chatHistory = history
            .filter { it.role == "user" || it.role == "assistant" }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.role == "user") "user" else "model") {
                    text(msg.content)
                }
            }

        val fullText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }

        return AiReply(
            text = fullText,
            isOfflineSample = false,
            sourceLabel = "ULTRON AI • LIVE"
        )
    }

    override suspend fun study(
        subject: StudySubject,
        mode: StudyMode,
        prompt: String,
        customBackendUrl: String?,
        onStreamChunk: (String) -> Unit
    ): AiReply {
        val backend = customBackendUrl?.trim().orEmpty()
        if (backend.startsWith("http://") || backend.startsWith("https://")) {
            val sys = "You are a ${subject.label} tutor. Mode: ${mode.label}."
            val remote = callCustomBackend(backend, prompt, sys, emptyList())
            val mcqs = if (mode == StudyMode.MCQ) runCatching { McqParser.parseJson(remote) }.getOrDefault(emptyList()) else emptyList()
            onStreamChunk(remote)
            return AiReply(
                text = remote,
                isOfflineSample = false,
                sourceLabel = "CUSTOM BACKEND",
                mcqs = mcqs
            )
        }

        if (mode == StudyMode.MCQ) {
            val mcqPrompt = "Create 5 multiple-choice questions for ${subject.label} on the topic: $prompt."
            val jsonString = runWithFallback(primaryMcqModel, fallbackMcqModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(mcqPrompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                throw IllegalStateException("AI returned empty quiz JSON.")
            }
            val parsedObj = JSONObject(jsonString)
            val summary = parsedObj.optString("summary", "Quiz ready. Select an answer on each card below.")
            val questions = McqParser.parseJson(jsonString)
            if (questions.isEmpty()) {
                throw IllegalStateException("Could not parse quiz questions from AI output.")
            }
            return AiReply(
                text = summary,
                isOfflineSample = false,
                sourceLabel = "LIVE AI QUIZ",
                mcqs = questions
            )
        }

        val studyPrompt = buildString {
            append("Subject: ").append(subject.label).append('\n')
            append("Mode: ").append(mode.label).append('\n')
            append("Request: ").append(prompt).append('\n')
            append(
                when (mode) {
                    StudyMode.SHORT_ANSWER -> "Provide a crisp exam-ready short answer (4-6 sentences) with key terms."
                    StudyMode.LONG_ANSWER -> "Provide a detailed, structured long answer with headings, bullet points, and an example."
                    StudyMode.EXAM_PREP -> "Provide high-yield exam points, common mistakes, and 3 quick revision questions."
                    StudyMode.INTERVIEW_PREP -> "Provide top interview Q&A with crisp explanations and trade-offs."
                    StudyMode.NOTES -> "Generate clean, structured revision notes with bullet points and code/formulas where relevant."
                    StudyMode.CODE_EXPLAIN -> "Explain the code or concept line-by-line with complexity/best practices and a clean example."
                    StudyMode.STEP_BY_STEP -> "Solve step-by-step showing every intermediate calculation or reasoning step and the final answer."
                    else -> "Explain clearly as an encouraging, expert tutor with a practical example."
                }
            )
        }

        val fullText = runWithFallback(primaryStudyModel, fallbackStudyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(studyPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI returned an empty study response.")
        }

        return AiReply(
            text = fullText,
            isOfflineSample = false,
            sourceLabel = "ULTRON AI • ${subject.label.uppercase()}"
        )
    }

    private suspend fun callCustomBackend(
        url: String,
        prompt: String,
        system: String,
        history: List<ChatMessageEntity>
    ): String = withContext(Dispatchers.IO) {
        val historyArray = JSONArray()
        history.takeLast(8).forEach { msg ->
            historyArray.put(JSONObject().put("role", msg.role).put("content", msg.content))
        }
        val bodyJson = JSONObject()
            .put("prompt", prompt)
            .put("system", system)
            .put("history", historyArray)
            .toString()

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Custom backend returned HTTP ${response.code}.")
            }
            val raw = response.body?.string().orEmpty().trim()
            if (raw.isBlank()) {
                throw IllegalStateException("Custom backend returned an empty response.")
            }
            if (raw.startsWith("{")) {
                val obj = JSONObject(raw)
                obj.optString("reply")
                    .ifBlank { obj.optString("response") }
                    .ifBlank { obj.optString("text") }
                    .ifBlank { raw }
            } else {
                raw
            }
        }
    }
}
