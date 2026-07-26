package com.biplab.stickpin.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.biplab.stickpin.ui.theme.NoteColor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteDaoTest {

    private lateinit var database: StickPinDatabase
    private lateinit var dao: NoteDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(context, StickPinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.noteDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun newNote(title: String = "Title", content: String = "Content") = NoteEntity(
        title = title,
        content = content,
        color = NoteColor.YELLOW,
        createdAt = System.currentTimeMillis(),
        modifiedAt = System.currentTimeMillis(),
    )

    @Test
    fun insertAndGetById_returnsTheSameNote() = runTest {
        val id = dao.insert(newNote(title = "Groceries"))

        val loaded = dao.getNoteById(id)

        assertEquals("Groceries", loaded?.title)
    }

    @Test
    fun observeActiveNotes_excludesArchivedAndTrashedNotes() = runTest {
        val activeId = dao.insert(newNote(title = "Active"))
        val archivedId = dao.insert(newNote(title = "Archived"))
        val trashedId = dao.insert(newNote(title = "Trashed"))

        dao.setArchived(archivedId, true, System.currentTimeMillis())
        dao.setTrashedAt(trashedId, System.currentTimeMillis())

        val active = dao.observeActiveNotes().first()

        assertEquals(1, active.size)
        assertEquals(activeId, active.first().id)
    }

    @Test
    fun setPinned_updatesPinnedFlag() = runTest {
        val id = dao.insert(newNote())

        dao.setPinned(id, true, System.currentTimeMillis())

        assertTrue(dao.getNoteById(id)!!.isPinned)
    }

    @Test
    fun trashAndRestore_roundTrips() = runTest {
        val id = dao.insert(newNote())

        dao.setTrashedAt(id, System.currentTimeMillis())
        assertTrue(dao.observeTrashedNotes().first().any { it.id == id })

        dao.setTrashedAt(id, null)
        assertNull(dao.getNoteById(id)!!.trashedAt)
    }

    @Test
    fun purgeTrashedBefore_deletesOnlyExpiredNotes() = runTest {
        val now = System.currentTimeMillis()
        val oldId = dao.insert(newNote(title = "Old"))
        val recentId = dao.insert(newNote(title = "Recent"))

        dao.setTrashedAt(oldId, now - 40 * 24 * 60 * 60 * 1000L)
        dao.setTrashedAt(recentId, now - 1 * 24 * 60 * 60 * 1000L)

        dao.purgeTrashedBefore(now - 30 * 24 * 60 * 60 * 1000L)

        assertNull(dao.getNoteById(oldId))
        assertEquals("Recent", dao.getNoteById(recentId)?.title)
    }

    @Test
    fun deleteById_removesNotePermanently() = runTest {
        val id = dao.insert(newNote())

        dao.deleteById(id)

        assertNull(dao.getNoteById(id))
    }
}
