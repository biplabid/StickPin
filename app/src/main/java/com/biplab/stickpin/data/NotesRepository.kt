package com.biplab.stickpin.data

import com.biplab.stickpin.domain.Note
import com.biplab.stickpin.domain.NoteSortOrder
import com.biplab.stickpin.ui.theme.NoteColor
import kotlinx.coroutines.flow.Flow

interface NotesRepository {
    /** Non-archived, non-trashed notes, filtered by [query] (title or content) and ordered by [sortOrder]. */
    fun observeActiveNotes(sortOrder: NoteSortOrder, query: String): Flow<List<Note>>
    fun observeArchivedNotes(): Flow<List<Note>>
    fun observeTrashedNotes(): Flow<List<Note>>
    fun observeNote(id: Long): Flow<Note?>
    suspend fun getNote(id: Long): Note?

    /** Creates a blank note and returns its id. */
    suspend fun createNote(color: NoteColor = NoteColor.Default): Long
    suspend fun updateNote(note: Note)
    suspend fun setPinned(id: Long, pinned: Boolean)
    suspend fun setArchived(id: Long, archived: Boolean)
    suspend fun moveToTrash(id: Long)
    suspend fun restoreFromTrash(id: Long)
    suspend fun deletePermanently(id: Long)

    /** Deletes trashed notes older than the 30-day retention window. */
    suspend fun purgeExpiredTrash()
}
