package com.biplab.stickpin.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.biplab.stickpin.ui.theme.NoteColor

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val color: NoteColor = NoteColor.Default,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    /** Epoch millis the note was moved to trash, or null if it is not trashed. */
    val trashedAt: Long? = null,
    val createdAt: Long,
    val modifiedAt: Long,
)
