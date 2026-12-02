package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.backup.BackupCryptoManager
import com.example.data.local.AppDatabase
import com.example.data.local.ConversationEntity
import com.example.data.local.NoteEntryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.media.ImportedMediaResult
import com.example.data.media.MediaStorageManager
import com.example.data.model.NoteType
import com.example.data.model.RichTextCodec
import com.example.data.model.RichTextSpan
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

class VaultRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val conversationDao = db.conversationDao()
    private val noteDao = db.noteEntryDao()

    val mediaStorage = MediaStorageManager(appContext)
    val backupCrypto = BackupCryptoManager(appContext, mediaStorage)
    val preferences = PreferencesRepository(appContext)

    fun observeConversations(archived: Boolean, query: String): Flow<List<ConversationEntity>> =
        conversationDao.observeConversations(archived, query.trim())

    fun observeConversation(id: String): Flow<ConversationEntity?> =
        conversationDao.observeConversation(id)

    fun observeArchivedCount(): Flow<Int> =
        conversationDao.observeArchivedCount()

    fun observeNotes(conversationId: String, query: String): Flow<List<NoteEntryEntity>> =
        noteDao.observeNotes(conversationId, query.trim())

    suspend fun createConversation(title: String, accentColorArgb: Long): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        conversationDao.upsert(
            ConversationEntity(
                id = id,
                title = title.trim().ifBlank { "مذكرة" },
                accentColorArgb = accentColorArgb,
                isPinned = false,
                isArchived = false,
                createdAt = now,
                updatedAt = now,
                lastPreview = "",
                lastMediaType = null
            )
        )
        return id
    }

    suspend fun renameConversation(id: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isNotEmpty()) {
            conversationDao.rename(id, clean, System.currentTimeMillis())
        }
    }

    suspend fun setPinned(id: String, pinned: Boolean) = conversationDao.setPinned(id, pinned)

    suspend fun setArchived(id: String, archived: Boolean) = conversationDao.setArchived(id, archived)

    suspend fun deleteConversation(id: String) {
        val notes = noteDao.getNotesForConversationOnce(id)
        for (note in notes) {
            mediaStorage.deleteMediaFile(note.mediaFileName)
            mediaStorage.deleteMediaFile(note.thumbnailFileName)
        }
        conversationDao.deleteById(id)
    }

    suspend fun addTextNote(
        conversationId: String,
        text: String,
        spans: List<RichTextSpan>
    ) {
        val now = System.currentTimeMillis()
        val cleanSpans = RichTextCodec.normalizeSpans(spans, text.length)
        val entry = NoteEntryEntity(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            type = NoteType.TEXT.name,
            text = text,
            spansJson = RichTextCodec.encodeSpans(cleanSpans),
            createdAt = now,
            updatedAt = now
        )
        noteDao.upsert(entry)
        updateConversationPreviewFromNote(conversationId, entry)
    }

    suspend fun updateTextNote(
        noteId: String,
        newText: String,
        newSpans: List<RichTextSpan>
    ) {
        val existing = noteDao.getById(noteId) ?: return
        val now = System.currentTimeMillis()
        val cleanSpans = RichTextCodec.normalizeSpans(newSpans, newText.length)
        val updated = existing.copy(
            text = newText,
            spansJson = RichTextCodec.encodeSpans(cleanSpans),
            updatedAt = now
        )
        noteDao.upsert(updated)
        refreshConversationPreview(existing.conversationId)
    }

    suspend fun addMediaNote(
        conversationId: String,
        media: ImportedMediaResult,
        caption: String = "",
        spans: List<RichTextSpan> = emptyList()
    ) {
        val now = System.currentTimeMillis()
        val cleanSpans = RichTextCodec.normalizeSpans(spans, caption.length)
        val entry = NoteEntryEntity(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            type = media.noteType.name,
            text = caption,
            spansJson = RichTextCodec.encodeSpans(cleanSpans),
            mediaFileName = media.mediaFileName,
            thumbnailFileName = media.thumbnailFileName,
            mimeType = media.mimeType,
            fileSizeBytes = media.fileSizeBytes,
            durationMs = media.durationMs,
            createdAt = now,
            updatedAt = now
        )
        noteDao.upsert(entry)
        updateConversationPreviewFromNote(conversationId, entry)
    }

    suspend fun deleteNote(note: NoteEntryEntity) {
        mediaStorage.deleteMediaFile(note.mediaFileName)
        mediaStorage.deleteMediaFile(note.thumbnailFileName)
        noteDao.deleteById(note.id)
        refreshConversationPreview(note.conversationId)
    }

    suspend fun exportAllBackup(
        destinationUri: Uri,
        password: String,
        onProgress: (Float) -> Unit
    ) {
        val conversations = conversationDao.getAllOnce()
        val notes = noteDao.getAllNotesOnce()
        backupCrypto.exportEncryptedBackup(destinationUri, password, conversations, notes, onProgress)
    }

    suspend fun exportSingleConversationBackup(
        conversationId: String,
        destinationUri: Uri,
        password: String,
        onProgress: (Float) -> Unit
    ) {
        val conversation = conversationDao.getById(conversationId)
            ?: throw IllegalStateException("المحادثة غير موجودة")
        val notes = noteDao.getNotesForConversationOnce(conversationId)
        backupCrypto.exportEncryptedBackup(destinationUri, password, listOf(conversation), notes, onProgress)
    }

    suspend fun restoreEncryptedBackup(sourceUri: Uri, password: String): Int {
        val payload = backupCrypto.importEncryptedBackup(sourceUri, password)
        conversationDao.upsertAll(payload.conversations)
        noteDao.upsertAll(payload.notes)
        return payload.conversations.size
    }

    private suspend fun updateConversationPreviewFromNote(conversationId: String, note: NoteEntryEntity) {
        val preview = when {
            note.text.isNotBlank() -> note.text.lineSequence().firstOrNull()?.take(120) ?: ""
            else -> NoteType.fromString(note.type).labelAr
        }
        val mediaType = if (note.type == NoteType.TEXT.name) null else note.type
        conversationDao.updatePreview(conversationId, preview, mediaType, note.createdAt)
    }

    private suspend fun refreshConversationPreview(conversationId: String) {
        val latest = noteDao.getLatestNote(conversationId)
        if (latest == null) {
            conversationDao.updatePreview(conversationId, "", null, System.currentTimeMillis())
        } else {
            updateConversationPreviewFromNote(conversationId, latest)
        }
    }

    suspend fun importUriMedia(uri: Uri, typeOverride: NoteType? = null): ImportedMediaResult =
        mediaStorage.importFromUri(uri, typeOverride)

    suspend fun commitCapturedMedia(tempFile: File, type: NoteType, mimeType: String): ImportedMediaResult =
        mediaStorage.commitCapturedFile(tempFile, type, mimeType)

    companion object {
        @Volatile
        private var INSTANCE: VaultRepository? = null

        fun getInstance(context: Context): VaultRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: VaultRepository(context).also { INSTANCE = it }
            }
        }
    }
}
