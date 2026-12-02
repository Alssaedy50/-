package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query(
        "SELECT * FROM conversations WHERE isArchived = :archived " +
            "AND (:query = '' OR title LIKE '%' || :query || '%' OR lastPreview LIKE '%' || :query || '%') " +
            "ORDER BY isPinned DESC, updatedAt DESC"
    )
    fun observeConversations(archived: Boolean, query: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    fun observeConversation(id: String): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ConversationEntity?

    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<ConversationEntity>

    @Query("SELECT COUNT(*) FROM conversations WHERE isArchived = 1")
    fun observeArchivedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(conversations: List<ConversationEntity>)

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Query("UPDATE conversations SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE conversations SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAt: Long)

    @Query("UPDATE conversations SET lastPreview = :preview, lastMediaType = :mediaType, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePreview(id: String, preview: String, mediaType: String?, updatedAt: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NoteEntryDao {
    @Query(
        "SELECT * FROM note_entries WHERE conversationId = :conversationId " +
            "AND (:query = '' OR text LIKE '%' || :query || '%') " +
            "ORDER BY createdAt ASC"
    )
    fun observeNotes(conversationId: String, query: String): Flow<List<NoteEntryEntity>>

    @Query("SELECT * FROM note_entries WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getNotesForConversationOnce(conversationId: String): List<NoteEntryEntity>

    @Query("SELECT * FROM note_entries ORDER BY createdAt ASC")
    suspend fun getAllNotesOnce(): List<NoteEntryEntity>

    @Query("SELECT * FROM note_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NoteEntryEntity?

    @Query("SELECT * FROM note_entries WHERE conversationId = :conversationId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestNote(conversationId: String): NoteEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<NoteEntryEntity>)

    @Query("DELETE FROM note_entries WHERE id = :id")
    suspend fun deleteById(id: String)
}
