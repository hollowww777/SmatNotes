package com.example.smartnotes.data.repository

import com.example.smartnotes.data.local.dao.CategoryDao
import com.example.smartnotes.data.local.dao.NoteDao
import com.example.smartnotes.data.local.entity.CategoryEntity
import com.example.smartnotes.data.local.entity.ChecklistItemEntity
import com.example.smartnotes.data.local.entity.NoteEntity
import com.example.smartnotes.data.local.model.NoteWithDetails
import kotlinx.coroutines.flow.Flow

class NoteRepository(
    private val noteDao: NoteDao,
    private val categoryDao: CategoryDao
) {
    fun observeActiveNotes(): Flow<List<NoteWithDetails>> = noteDao.observeActiveNotes()

    fun observeArchivedNotes(): Flow<List<NoteWithDetails>> = noteDao.observeArchivedNotes()

    fun observeChecklistNotes(): Flow<List<NoteWithDetails>> = noteDao.observeChecklistNotes()

    fun searchActiveNotes(query: String): Flow<List<NoteWithDetails>> = noteDao.searchActiveNotes(query)

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeCategories()

    suspend fun getNoteById(noteId: Long): NoteWithDetails? = noteDao.getNoteWithDetails(noteId)

    suspend fun getAllNotesSnapshot(): List<NoteWithDetails> = noteDao.getAllNotesSnapshot()

    suspend fun saveNote(
        note: NoteEntity,
        checklistItems: List<ChecklistItemEntity>
    ): Long = noteDao.saveNoteWithChecklist(note, checklistItems)

    suspend fun deleteNoteById(noteId: Long) = noteDao.deleteNoteById(noteId)

    suspend fun togglePin(noteId: Long, currentlyPinned: Boolean) =
        noteDao.setPinned(noteId, !currentlyPinned)

    suspend fun setArchived(noteId: Long, archived: Boolean) =
        noteDao.setArchived(noteId, archived)

    suspend fun setReminderTime(noteId: Long, reminderTime: Long?) =
        noteDao.setReminderTime(noteId, reminderTime)

    suspend fun setChecklistItemChecked(itemId: Long, checked: Boolean) =
        noteDao.setChecklistItemChecked(itemId, checked)

    suspend fun addCategory(name: String, colorHex: Long): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return categoryDao.insertCategory(CategoryEntity(name = trimmed, colorHex = colorHex))
    }

    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.deleteCategory(category)

    suspend fun ensureDefaultCategories() {
        if (categoryDao.count() == 0) {
            categoryDao.insertCategories(
                listOf(
                    CategoryEntity(name = "Личное", colorHex = 0xFF3F88C5),
                    CategoryEntity(name = "Учёба", colorHex = 0xFF2E7D32),
                    CategoryEntity(name = "Работа", colorHex = 0xFFE67E22),
                    CategoryEntity(name = "Идеи", colorHex = 0xFF8E44AD)
                )
            )
        }
    }
}
