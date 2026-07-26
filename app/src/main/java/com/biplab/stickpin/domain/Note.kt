package com.biplab.stickpin.domain

import com.biplab.stickpin.ui.theme.NoteColor

data class Note(
    val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val color: NoteColor = NoteColor.Default,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val trashedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
) {
    val isTrashed: Boolean get() = trashedAt != null

    /** Card preview label: falls back to the leading line of content when there is no title. */
    val displayTitle: String
        get() = title.ifBlank { content.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() }
}

/** How the active notes list is ordered. Manual drag-reorder is not yet implemented. */
enum class NoteSortOrder {
    MODIFIED_DESC,
    CREATED_DESC,
    COLOR,
}
