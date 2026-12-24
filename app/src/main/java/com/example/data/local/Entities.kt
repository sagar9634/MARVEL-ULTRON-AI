package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val source: String = "text", // "voice", "text", "study"
    val actionBadge: String? = null,
    val isOfflineSample: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_preferences")
data class UserPreferenceEntity(
    @PrimaryKey val key: String,
    val value: String,
    val category: String = "setting", // "setting" or "memory"
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_apps")
data class FavoriteAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val pinnedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quick_shortcuts")
data class QuickShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val voiceTrigger: String,
    val actionType: String, // "APP", "SETTING", "PROMPT", "AUTOMATION"
    val payload: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val mode: String,
    val prompt: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)
