package com.biplab.stickpin.data

import com.biplab.stickpin.data.local.NoteDao
import com.biplab.stickpin.domain.Note
import com.biplab.stickpin.domain.NoteSortOrder
import com.biplab.stickpin.ui.theme.NoteColor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val TRASH_RETENTION_MILLIS = TimeUnit.DAYS.toMillis(30)

class NotesRepositoryImpl @Inject constructor(
    private val noteDao: NoteDao,
) : NotesRepository {

    override fun observeActiveNotes(sortOrder: NoteSortOrder, query: String): Flow<List<Note>> =
        noteDao.observeActiveNotes().map { entities ->
            entities.asSequence()
                .map { it.toDomain() }
                .filter { note ->
                    query.isBlank() ||
                        note.title.contains(query, ignoreCase = true) ||
                        note.content.contains(query, ignoreCase = true)
                }
                .sortedWith(comparatorFor(sortOrder))
                .toList()
        }

    override fun observeArchivedNotes(): Flow<List<Note>> =
        noteDao.observeArchivedNotes().map { entities -> entities.map { it.toDomain() } }

    override fun observeTrashedNotes(): Flow<List<Note>> =
        noteDao.observeTrashedNotes().map { entities -> entities.map { it.toDomain() } }

    override fun observeNote(id: Long): Flow<Note?> =
        noteDao.observeNoteById(id).map { it?.toDomain() }

    override suspend fun getNote(id: Long): Note? = noteDao.getNoteById(id)?.toDomain()

    override suspend fun createNote(color: NoteColor): Long {
        val now = System.currentTimeMillis()
        return noteDao.insert(Note(color = color, createdAt = now, modifiedAt = now).toEntity())
    }

    override suspend fun updateNote(note: Note) {
        noteDao.update(note.copy(modifiedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun setPinned(id: Long, pinned: Boolean) {
        noteDao.setPinned(id, pinned, System.currentTimeMillis())
    }

    override suspend fun setArchived(id: Long, archived: Boolean) {
        noteDao.setArchived(id, archived, System.currentTimeMillis())
    }

    override suspend fun moveToTrash(id: Long) {
        noteDao.setTrashedAt(id, System.currentTimeMillis())
    }

    override suspend fun restoreFromTrash(id: Long) {
        noteDao.setTrashedAt(id, null)
    }

    override suspend fun deletePermanently(id: Long) {
        noteDao.deleteById(id)
    }

    override suspend fun purgeExpiredTrash() {
        noteDao.purgeTrashedBefore(System.currentTimeMillis() - TRASH_RETENTION_MILLIS)
    }

    private fun comparatorFor(sortOrder: NoteSortOrder): Comparator<Note> {
        val pinnedFirst = compareByDescending<Note> { it.isPinned }
        return when (sortOrder) {
            NoteSortOrder.MODIFIED_DESC -> pinnedFirst.thenByDescending { it.modifiedAt }
            NoteSortOrder.CREATED_DESC -> pinnedFirst.thenByDescending { it.createdAt }
            NoteSortOrder.COLOR -> pinnedFirst.thenBy { it.color.ordinal }.thenByDescending { it.modifiedAt }
        }
    }
}
