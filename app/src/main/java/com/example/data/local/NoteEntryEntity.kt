package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "note_entries",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId"), Index("createdAt")]
)
data class NoteEntryEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val type: String, // TEXT, IMAGE, VIDEO, AUDIO
    val text: String = "",
    val spansJson: String = "[]",
    val mediaFileName: String? = null,
    val thumbnailFileName: String? = null,
    val mimeType: String? = null,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
