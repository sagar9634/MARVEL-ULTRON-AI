package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UltronDao {

    // Conversation Memory
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()

    // User Preferences & Consent-based Memories
    @Query("SELECT * FROM user_preferences ORDER BY category ASC, key ASC")
    fun observePreferences(): Flow<List<UserPreferenceEntity>>

    @Query("SELECT * FROM user_preferences WHERE key = :key LIMIT 1")
    suspend fun getPreference(key: String): UserPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreference(preference: UserPreferenceEntity)

    @Query("DELETE FROM user_preferences WHERE key = :key")
    suspend fun deletePreference(key: String)

    // Favorite Apps
    @Query("SELECT * FROM favorite_apps ORDER BY pinnedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(app: FavoriteAppEntity)

    @Query("DELETE FROM favorite_apps WHERE packageName = :packageName")
    suspend fun deleteFavorite(packageName: String)

    // Quick Shortcuts
    @Query("SELECT * FROM quick_shortcuts ORDER BY createdAt DESC")
    fun observeShortcuts(): Flow<List<QuickShortcutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(shortcut: QuickShortcutEntity): Long

    @Query("DELETE FROM quick_shortcuts WHERE id = :id")
    suspend fun deleteShortcut(id: Long)

    // Study Notes
    @Query("SELECT * FROM study_notes ORDER BY createdAt DESC")
    fun observeStudyNotes(): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyNote(note: StudyNoteEntity): Long

    @Query("DELETE FROM study_notes WHERE id = :id")
    suspend fun deleteStudyNote(id: Long)

    @Query("DELETE FROM study_notes")
    suspend fun clearStudyNotes()
}
