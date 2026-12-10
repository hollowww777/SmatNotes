package com.example.smartnotes

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.smartnotes.data.local.AppDatabase
import com.example.smartnotes.data.local.dao.CategoryDao
import com.example.smartnotes.data.local.dao.NoteDao
import com.example.smartnotes.data.local.entity.CategoryEntity
import com.example.smartnotes.data.local.entity.ChecklistItemEntity
import com.example.smartnotes.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteDaoInstrumentedTest {

    private lateinit var db: AppDatabase
    private lateinit var noteDao: NoteDao
    private lateinit var categoryDao: CategoryDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        noteDao = db.noteDao()
        categoryDao = db.categoryDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertSearchPinArchiveAndDeleteNote() = runBlocking {
        val catId = categoryDao.insertCategory(CategoryEntity(name = "Учёба"))
        val noteId = noteDao.saveNoteWithChecklist(
            note = NoteEntity(
                title = "Курсовая работа",
                content = "Реализация базы данных SQLite через Room",
                categoryId = catId,
                isChecklist = true
            ),
            checklistItems = listOf(
                ChecklistItemEntity(noteId = 0, text = "Создать Entity", isChecked = true, position = 0),
                ChecklistItemEntity(noteId = 0, text = "Написать DAO", isChecked = false, position = 1)
            )
        )

        val searchResults = noteDao.searchActiveNotes("SQLite").first()
        assertEquals(1, searchResults.size)
        assertEquals(2, searchResults.first().checklistItems.size)
        assertEquals("Учёба", searchResults.first().category?.name)

        noteDao.setPinned(noteId, true)
        assertTrue(noteDao.getNoteWithDetails(noteId)?.note?.isPinned == true)

        noteDao.setArchived(noteId, true)
        assertEquals(0, noteDao.observeActiveNotes().first().size)
        assertEquals(1, noteDao.observeArchivedNotes().first().size)

        noteDao.deleteNoteById(noteId)
        assertEquals(0, noteDao.observeArchivedNotes().first().size)
    }
}
