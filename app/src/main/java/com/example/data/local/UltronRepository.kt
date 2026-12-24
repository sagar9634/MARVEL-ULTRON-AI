package com.example.data.local

import kotlinx.coroutines.flow.Flow

object PrefKeys {
    const val MASTER_AUTOMATION = "setting_master_automation"
    const val MEMORY_CONSENT = "setting_memory_consent"
    const val TTS_ENABLED = "setting_tts_enabled"
    const val HANDS_FREE_ENABLED = "setting_hands_free_enabled"
    const val CUSTOM_BACKEND_URL = "setting_custom_backend_url"
    const val USER_NAME = "memory_user_name"
    const val STUDY_FOCUS = "memory_study_focus"
}

class UltronRepository(private val dao: UltronDao) {

    val messages: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val preferences: Flow<List<UserPreferenceEntity>> = dao.observePreferences()
    val favorites: Flow<List<FavoriteAppEntity>> = dao.observeFavorites()
    val shortcuts: Flow<List<QuickShortcutEntity>> = dao.observeShortcuts()
    val studyNotes: Flow<List<StudyNoteEntity>> = dao.observeStudyNotes()

    suspend fun getRecentMessages(limit: Int = 10): List<ChatMessageEntity> =
        dao.getRecentMessages(limit).reversed()

    suspend fun addMessage(
        role: String,
        content: String,
        source: String = "text",
        actionBadge: String? = null,
        isOfflineSample: Boolean = false
    ): Long = dao.insertMessage(
        ChatMessageEntity(
            role = role,
            content = content,
            source = source,
            actionBadge = actionBadge,
            isOfflineSample = isOfflineSample
        )
    )

    suspend fun deleteMessage(id: Long) = dao.deleteMessageById(id)

    suspend fun clearConversation() = dao.clearAllMessages()

    suspend fun setPreference(key: String, value: String, category: String = "setting") {
        dao.upsertPreference(
            UserPreferenceEntity(
                key = key,
                value = value,
                category = category,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getPreference(key: String): String? = dao.getPreference(key)?.value

    suspend fun deletePreference(key: String) = dao.deletePreference(key)

    suspend fun toggleFavorite(packageName: String, label: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavorite(packageName)
        } else {
            dao.insertFavorite(FavoriteAppEntity(packageName = packageName, label = label))
        }
    }

    suspend fun addShortcut(
        title: String,
        voiceTrigger: String,
        actionType: String,
        payload: String
    ): Long = dao.insertShortcut(
        QuickShortcutEntity(
            title = title.trim(),
            voiceTrigger = voiceTrigger.trim(),
            actionType = actionType,
            payload = payload.trim()
        )
    )

    suspend fun deleteShortcut(id: Long) = dao.deleteShortcut(id)

    suspend fun saveStudyNote(
        subject: String,
        mode: String,
        prompt: String,
        content: String
    ): Long = dao.insertStudyNote(
        StudyNoteEntity(
            subject = subject,
            mode = mode,
            prompt = prompt,
            content = content
        )
    )

    suspend fun deleteStudyNote(id: Long) = dao.deleteStudyNote(id)

    suspend fun clearStudyNotes() = dao.clearStudyNotes()
}
