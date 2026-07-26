package com.biplab.stickpin.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes WHERE trashedAt IS NULL AND isArchived = 0")
    fun observeActiveNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashedAt IS NULL AND isArchived = 1 ORDER BY modifiedAt DESC")
    fun observeArchivedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashedAt IS NOT NULL ORDER BY trashedAt DESC")
    fun observeTrashedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeNoteById(id: Long): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteById(id: Long): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("UPDATE notes SET isPinned = :pinned, modifiedAt = :modifiedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, modifiedAt: Long)

    @Query("UPDATE notes SET isArchived = :archived, modifiedAt = :modifiedAt WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean, modifiedAt: Long)

    @Query("UPDATE notes SET trashedAt = :trashedAt WHERE id = :id")
    suspend fun setTrashedAt(id: Long, trashedAt: Long?)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notes WHERE trashedAt IS NOT NULL AND trashedAt < :thresholdMillis")
    suspend fun purgeTrashedBefore(thresholdMillis: Long)
}
